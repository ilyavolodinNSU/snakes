package ru.snake.controller.server;

import me.ippolitov.fit.snakes.SnakesProto;
import ru.snake.controller.MainController;
import ru.snake.model.generator.IdGenerator;
import ru.snake.model.Player;
import ru.snake.model.entities.Food;

import java.io.IOException;
import java.net.*;
import java.util.*;

import static ru.snake.controller.parsers.ProtocolParser.buildStateMsg;


public class ServerManager implements Runnable {

    private DatagramSocket serverSocket;
    private volatile boolean running = true;

    private List<Client> clientList = new ArrayList<>();

    long serverId=-1;

    // потокобезопасная очередь сообщений, ожидающих ACK
    private final List<PendingStateMessage> messagesOnAck =
            Collections.synchronizedList(new ArrayList<>());

    private Thread listenerThread;
    private Thread resendThread;
    private Thread pingThread;


    private int timeout;
    long last;

    public ServerManager(DatagramSocket serverSocket, int timeout) {
        this.serverSocket = serverSocket;
        this.timeout = timeout;
        // поток приема UDP
        listenerThread = new Thread(this, "ServerListener");
        listenerThread.setDaemon(true);
        listenerThread.start();

        // поток переотправки сообщений
        resendThread = new Thread(this::resendLoop, "ServerResender");
        resendThread.setDaemon(true);
        resendThread.start();

        // поток периодической рассылки состояния игры
        Thread stateSenderThread = new Thread(this::stateSenderLoop, "StateSender");
        stateSenderThread.setDaemon(true);
        stateSenderThread.start();

        // пинг
        pingThread = new Thread(this::pingLoop, "ServerPinger");
        pingThread.setDaemon(true);
        pingThread.start();
    }

    public List<Client> getClientList() {
        return clientList;
    }

    public void exitGame() {
        for (Client client : clientList) {
            changeRole(client, SnakesProto.NodeRole.VIEWER, null);
        }
        clientList.clear();
        messagesOnAck.clear();
        MainController.getInstance().stopGame();
    }

    public void setTimeout(int timeout) {
        System.out.println(timeout + "timeout");
        this.timeout = timeout;
    }

    private static class PendingStateMessage {
        final SnakesProto.GameMessage msg;
        final Client client;

        PendingStateMessage(SnakesProto.GameMessage msg, Client client) {
            this.msg = msg;
            this.client = client;
        }
    }

    @Override
    public void run() {
        byte[] buf = new byte[2048];
        while (running && !serverSocket.isClosed()) {
            DatagramPacket packet = new DatagramPacket(buf, buf.length);
            try {
                serverSocket.receive(packet);
                byte[] data = new byte[packet.getLength()];
                System.arraycopy(packet.getData(), 0, data, 0, packet.getLength());

                SnakesProto.GameMessage message = SnakesProto.GameMessage.parseFrom(data);
                handleIncomingMessage(message, packet.getAddress(), packet.getPort());

            } catch (SocketException se) {
                if (!running) break;
            } catch (IOException e) {
                System.out.println("WARN: " + e.getMessage());
            }
        }
    }

    // Переотправка сообщений из очереди
    private void resendLoop() {
        while (running) {
            try {
                Thread.sleep(MainController.getInstance().getServerModel().getStateDelay()/10);
                synchronized (messagesOnAck) {
                    Iterator<PendingStateMessage> it = messagesOnAck.iterator();
                    while (it.hasNext()) {
                        PendingStateMessage pm = it.next();
                        boolean is = false;
                        for (Client client : clientList) {
                            if (client == pm.client) {
                                is = true;
                                break;
                            }
                        }
                        if (!is) {
                            it.remove();
                            continue;
                        }
                        DatagramPacket packet = new DatagramPacket(
                                pm.msg.toByteArray(),
                                pm.msg.toByteArray().length,
                                pm.client.getAddress(),
                                pm.client.getPort()
                        );

                        try {
                            System.out.println("resend from server, msgSeq: " + pm.msg.getMsgSeq() + " port: " + pm.client.getPort());
                            serverSocket.send(packet);
                        } catch (Exception ignored) {}
                    }
                }
            } catch (InterruptedException ignored) {
                break;
            }
        }
    }

    // Поток рассылки состояния игры
    private void stateSenderLoop() {
        while (running) {
            if (MainController.getInstance().getServerModel().getGame()!=null) {
                synchronized (MainController.getInstance().getServerModel()) {
                    MainController.getInstance().getServerModel().newState();
                    System.out.println("server port: " + serverSocket.getLocalPort());
                    makeNewDeputy();
                    broadcastState();
                }
            }
            try {
                Thread.sleep(MainController.getInstance().getServerModel().getStateDelay());
            } catch (InterruptedException ignored) {

            }
        }
    }

    public void makeNewDeputy() {
        Client newDeputy = makeDeputy();
        if (newDeputy != null) {
            changeRole(newDeputy, SnakesProto.NodeRole.MASTER, SnakesProto.NodeRole.DEPUTY);
        }
    }

    private void broadcastState() {
        List<Player> playerList = MainController.getInstance().getPlayers();
        List<Food> foodList = MainController.getInstance().getFoodList();
        SnakesProto.GameMessage stateMsg = buildStateMsg(playerList, serverId, foodList, clientList);
        synchronized (this) {
            for (Client client : clientList) {
                messagesOnAck.add(new PendingStateMessage(stateMsg, client));
                DatagramPacket packet = new DatagramPacket(
                        stateMsg.toByteArray(),
                        stateMsg.toByteArray().length,
                        client.getAddress(),
                        client.getPort()
                );
                try {
                    System.out.println("send state from server");
                    serverSocket.send(packet);
                } catch (IOException ignored) {}
            }
        }
    }

    private void handleIncomingMessage(SnakesProto.GameMessage message, InetAddress address, int port) {
        // Обработка ACK

        Client client = clientList.stream().filter(client_ -> client_.getAddress().equals(address)&&client_.getPort()==port).findFirst().orElse(null);

        if (client!=null) {
            client.resetTimer();
        }

        if (client!=null&&client.findMsgSeq(message.getMsgSeq())) {
            sendAck(address, port, message.getMsgSeq(), (int) client.getId());
        }

        if (message.hasAck()) {
            long ackSeq = message.getMsgSeq();
            synchronized (messagesOnAck) {
                messagesOnAck.removeIf(pm -> pm.msg.getMsgSeq() == ackSeq &&
                        pm.client.getAddress().equals(address) &&
                        pm.client.getPort() == port);
            }
        }

        else if (message.hasSteer()) {
            if (client==null) {
                sendError(address, port, message.getMsgSeq(), "Вы не подключились к игре");
                return;
            }
            client.addMsgSeq(message.getMsgSeq());
            MainController.getInstance().getServerModel().setDirection(client.getId(), message.getSteer().getDirection());
            sendAck(address, port, message.getMsgSeq(), (int) client.getId());
        }

        // Обработка JOIN
        else if (message.hasJoin()) {
            if (client==null) {
                client = new Client(address, port, timeout, message.getJoin().getRequestedRole());
                if (message.getJoin().getRequestedRole()==SnakesProto.NodeRole.MASTER) {
                    serverId = client.getId();
                }
                client.addMsgSeq(message.getMsgSeq());
                if (MainController.getInstance().createPlayer(client.getId(), message.getJoin().getPlayerName(), address, port, message.getJoin().getRequestedRole())) {
                    synchronized (this) {
                        clientList.add(client);
                    }
                    makeNewDeputy();
                    sendAck(address, port, message.getMsgSeq(), (int) client.getId());
                } else {
                    sendError(address, port, message.getMsgSeq(), "Не удалось найти место для спавна");
                }
            }
            else {
                sendAck(address, port, message.getMsgSeq(), (int) client.getId());
            }
    }   else {
            for (Client client_ : clientList) {
                if (client_.getAddress().equals(address) && client_.getPort() == port) {
                    sendAck(address, port, message.getMsgSeq(), (int) client_.getId());
                }
            }
        }
    }

    private synchronized void sendError(InetAddress address, int port, long msgSeq, String msg) {
        SnakesProto.GameMessage errorMessage = SnakesProto.GameMessage.newBuilder()
                .setMsgSeq(msgSeq)
                .setError(SnakesProto.GameMessage.ErrorMsg.newBuilder()
                        .setErrorMessage(msg)
                        .build())
                .build();

        DatagramPacket errorPacket = new DatagramPacket(
                errorMessage.toByteArray(),
                errorMessage.toByteArray().length,
                address,
                port);

        try {
            serverSocket.send(errorPacket);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private synchronized void sendAck(InetAddress address, int port, long msgSeq, int id) {

        SnakesProto.GameMessage ackMessage = SnakesProto.GameMessage.newBuilder()
                .setMsgSeq(msgSeq)
                .setAck(SnakesProto.GameMessage.AckMsg.newBuilder().build())
                .setReceiverId(id)
                .setSenderId((int) this.serverId)
                .build();

        DatagramPacket ackPacket = new DatagramPacket(
                ackMessage.toByteArray(),
                ackMessage.toByteArray().length,
                address,
                port);

        try {
            serverSocket.send(ackPacket);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void stop() {
        running = false;
        serverSocket.close();
    }

    public void pingLoop() {
        last = 0;

        while (running && !serverSocket.isClosed()) {
            if (last==0) {
                last = System.currentTimeMillis();
            }


            long now = System.currentTimeMillis();
            long dt = now - last;
            last = now;

            synchronized (this) {
                for (Iterator<Client> it = clientList.iterator(); it.hasNext();) {
                    Client client = it.next();

                    client.setLeftTime((int)(client.getLeftTime() - dt));

                    if (client.getLeftTime() <= 0) {
                        MainController.getInstance().makePlayerZombie(client.getId());
                        it.remove();
                        System.out.println("REMOVED CLIENT");
                        if (clientList.isEmpty()) {
                            exitGame();
                        }
                        continue;
                    }

                    if (client.getLeftTime() < timeout/3) {
                        pingClient(client);
                    }
                }
            }

            try {
                Thread.sleep(timeout/10);
            } catch (InterruptedException e) {
                break;
            }
        }
    }



    private synchronized void pingClient(Client client) {
        try {
            var msg = SnakesProto.GameMessage.newBuilder()
                    .setMsgSeq(IdGenerator.newSec())
                    .setPing(SnakesProto.GameMessage.PingMsg.newBuilder().build())
                    .build();

            messagesOnAck.add(new PendingStateMessage(msg, client));

            DatagramPacket packet = new DatagramPacket(
                    msg.toByteArray(),
                    msg.toByteArray().length,
                    client.getAddress(),
                    client.getPort()
            );
            System.out.println("ping from server: " + client.getPort());
            System.out.println("client port and address to ping: " + client.getAddress() + ":" + client.getPort());
            serverSocket.send(packet);

        } catch (Exception ignored) {}
    }

    private void changeRole(Client client, SnakesProto.NodeRole senderRole, SnakesProto.NodeRole receiverRole) {
        SnakesProto.GameMessage msg;

        try {
            if (receiverRole==null) {
                msg = SnakesProto.GameMessage.newBuilder()
                        .setMsgSeq(IdGenerator.newSec())
                        .setRoleChange(SnakesProto.GameMessage.RoleChangeMsg.newBuilder()
                                .setSenderRole(senderRole)
                                .build())
                        .setSenderId((int)serverId)
                        .build();
            }
            else {
                msg = SnakesProto.GameMessage.newBuilder()
                        .setMsgSeq(IdGenerator.newSec())
                        .setRoleChange(SnakesProto.GameMessage.RoleChangeMsg.newBuilder()
                                .setSenderRole(senderRole)
                                .setReceiverRole(receiverRole)
                                .build())
                        .setSenderId((int)serverId)
                        .build();
            }
            System.out.println("change role from server, port: " + serverSocket.getLocalPort() + " msgSeq: " + msg.getMsgSeq());
            messagesOnAck.add(new PendingStateMessage(msg, client));

            DatagramPacket packet = new DatagramPacket(
                    msg.toByteArray(),
                    msg.toByteArray().length,
                    client.getAddress(),
                    client.getPort()
            );
            serverSocket.send(packet);

        } catch (Exception ignored) {}
    }


    public Client makeDeputy() {
        if (!clientList.isEmpty()) {
            boolean isAlreadyDeputy = false;
            for (Client client : clientList) {
                if (client.getRole() == SnakesProto.NodeRole.DEPUTY) {
                    isAlreadyDeputy = true;
                    break;
                }
            }
            if (!isAlreadyDeputy) {
                for (Client client : clientList) {
                    if (client.getRole() == SnakesProto.NodeRole.NORMAL) {
                        client.setRole(SnakesProto.NodeRole.DEPUTY);
                        return client;
                    }
                }
            }
        }
        return null;
    }


    public void takeOverControl(List<Client> clientList, DatagramSocket socket) {
        last = 0;
        for (Client client : clientList) {
            client.setLeftTime(timeout);
            if (client.getRole() == SnakesProto.NodeRole.MASTER) {
                serverId = client.getId();
            }
        }


        DatagramSocket tempSocket = serverSocket;



        System.out.println("old socket port: " + tempSocket.getLocalPort());

        synchronized (this) {
            this.serverSocket = socket;
            this.clientList = clientList;
        }
        System.out.println("new socket port: " + this.serverSocket.getLocalPort());

        byte[] buffer = new byte[1];
        buffer[0] = (byte)(Math.random() * 256);
        DatagramPacket packet = new DatagramPacket(buffer, buffer.length, InetAddress.getLoopbackAddress(), tempSocket.getLocalPort());
        try {
            tempSocket.send(packet);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        try {

            for (Client client : clientList) {
                System.out.println("client port: " + client.getPort() + "address: " + client.getAddress());
                changeRole(client, SnakesProto.NodeRole.MASTER, null);
            }

        tempSocket.close();

        } catch (Exception ignored) {}
    }
}
