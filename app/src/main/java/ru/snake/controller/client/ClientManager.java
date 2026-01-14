package ru.snake.controller.client;

import com.sun.tools.javac.Main;
import me.ippolitov.fit.snakes.SnakesProto;
import ru.snake.controller.MainController;
import ru.snake.controller.parsers.ProtocolParser;
import ru.snake.controller.parsers.UnpackedMessage;
import ru.snake.controller.server.Client;
import ru.snake.model.generator.IdGenerator;

import java.io.IOException;
import java.net.*;
import java.util.*;

import static java.lang.System.exit;

public class ClientManager implements Runnable {

    private DatagramSocket clientSocket;


    private final List<PendingMessage> messagesOnAck =
            java.util.Collections.synchronizedList(new ArrayList<>());

    private volatile boolean running = true;

    private InetAddress masterAddress=null;
    private int masterPort=-1;

    private int clientId;

    private int stateOrder=-1;

    private int timeout;
    private int leftTime;
    long last = 0;
    boolean isExit=false;
    boolean masterOff=false;

    List<Client> clientList = new ArrayList<>();
    public ClientManager(DatagramSocket clientSocket, int timeout) {
        this.clientSocket = clientSocket;
        this.timeout = timeout;
        this.leftTime = timeout;

        // поток приёма
        Thread listenerThread = new Thread(this, "ClientListener");
        listenerThread.setDaemon(true);
        listenerThread.start();

        // поток переотправки
        Thread resendThread = new Thread(this::resendLoop, "ClientResender");
        resendThread.setDaemon(true);
        resendThread.start();

        // поток пинга
        Thread pingThread = new Thread(this::pingLoop, "ClientPing");
        pingThread.setDaemon(true);
        pingThread.start();
    }

    public List<Client> getClientList() {
        return clientList;
    }

    public int getStateOrder() {
        return stateOrder;
    }

    public void setTimeout(int timeout) {
        this.timeout = timeout;
    }


    private static class PendingMessage {
        final SnakesProto.GameMessage msg;
        final InetAddress address;
        final int port;

        PendingMessage(SnakesProto.GameMessage msg, InetAddress address, int port) {
            this.msg = msg;
            this.address = address;
            this.port = port;
        }
    }


    public void joinToGame(InetAddress ip, int port, String gameName, String playerName, SnakesProto.NodeRole role) {
        try {
            SnakesProto.GameMessage message = SnakesProto.GameMessage.newBuilder()
                    .setMsgSeq(IdGenerator.newSec())
                    .setJoin(SnakesProto.GameMessage.JoinMsg.newBuilder()
                            .setPlayerName(playerName)
                            .setGameName(gameName)
                            .setRequestedRole(role)
                            .build())
                    .build();
            System.out.println("ask to join to " + ip + ":" + port);

            // добавляем в очередь на ожидание ACK
            messagesOnAck.add(new PendingMessage(message, ip, port));

            DatagramPacket packet =
                    new DatagramPacket(message.toByteArray(), message.toByteArray().length, ip, port);
            clientSocket.send(packet);
            isExit = false;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void pingLoop() {
        while (running) {
            if (masterAddress == null || masterPort == -1) {
                try {
                    Thread.sleep(timeout/10);
                } catch (InterruptedException e) {
                    break;
                }
                continue;
            }

            try {
                Thread.sleep(timeout/10);
            } catch (InterruptedException e) {
                break;
            }

            synchronized (this) {
                if (isExit) {
                    continue;
                }
                if (last == 0) {
                    last = System.currentTimeMillis();
                    leftTime = timeout;
                }


                long now = System.currentTimeMillis();
                long dt = now - last;
                last = now;

                leftTime -= dt;
                System.out.println(leftTime);
                synchronized (this) {
                    if (leftTime <= 0 || masterOff) {
                        if (MainController.getInstance().getClientModel().getRole() == SnakesProto.NodeRole.DEPUTY) {
                            try {
                                DatagramSocket socket = new DatagramSocket();
                                for (Client client : clientList) {
                                    if (client.getRole() == SnakesProto.NodeRole.DEPUTY) {
                                        client.setPort(socket.getLocalPort());
                                        client.setAddress(InetAddress.getLoopbackAddress());
                                        client.setRole(SnakesProto.NodeRole.MASTER);
                                        masterAddress = InetAddress.getLoopbackAddress();
                                        masterPort = clientSocket.getLocalPort();
                                    }
                                    else if (client.getRole() == SnakesProto.NodeRole.MASTER) {
                                        client.setRole(SnakesProto.NodeRole.VIEWER);
                                    }
                                }
                                MainController.getInstance().getClientModel().setRole(SnakesProto.NodeRole.MASTER);
                                MainController.getInstance().takeOverControl(clientSocket);
                                DatagramSocket tempSocket = clientSocket;
                                this.clientSocket = socket;

                                byte[] buffer = new byte[1];
                                buffer[0] = (byte) (Math.random() * 256);
                                DatagramPacket packet = new DatagramPacket(buffer, buffer.length, InetAddress.getLoopbackAddress(), tempSocket.getLocalPort());
                                tempSocket.send(packet);

                                masterOff=false;
                            } catch (SocketException e) {
                                throw new RuntimeException(e);
                            } catch (IOException e) {
                                throw new RuntimeException(e);
                            }
                            last = 0;
                        } else {
                            System.out.println("find deputy");
                            boolean flag = false;
                            for (Client client : clientList) {
                                System.out.println(client.getRole());
                                if (client.getRole() == SnakesProto.NodeRole.DEPUTY) {
                                    client.setRole(SnakesProto.NodeRole.MASTER);
                                    masterAddress = client.getAddress();
                                    masterPort = client.getPort();
                                    System.out.println("master address: " + masterAddress + " port: " + masterPort);
                                    last = 0;
                                    flag = true;
                                    break;
                                }
                            }
                            masterOff=false;
                            if (!flag) {
                                closeConnection();
                            }
                        }
                        masterOff=false;
                        continue;
                    }
                }
            }
            if (leftTime < timeout / 3) {
                ping();
            }

        }
        System.out.println("end of pingloop");
    }


    private void closeConnection() {
        synchronized (this) {
            System.out.println("TIMEOUT");
            masterAddress = null;
            masterPort = -1;
            messagesOnAck.clear();
            stateOrder = -1;
            last=0;
            MainController.getInstance().exitGameOnTimeout();
            isExit=true;
        }
    }

    public void exitGame() {
        synchronized (this) {
            System.out.println("exit");
            masterAddress = null;
            masterPort = -1;
            messagesOnAck.clear();
            stateOrder = -1;
            last=0;
            isExit=true;
        }
    }


    public void ping() {
        System.out.println("PING");
        try {
            SnakesProto.GameMessage message = SnakesProto.GameMessage.newBuilder()
                    .setMsgSeq(IdGenerator.newSec())
                    .setPing(SnakesProto.GameMessage.PingMsg.newBuilder().build())
                    .build();


            messagesOnAck.add(new PendingMessage(message, masterAddress, masterPort));

            DatagramPacket packet =
                    new DatagramPacket(message.toByteArray(), message.toByteArray().length, masterAddress, masterPort);

            clientSocket.send(packet);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // остановка
    public void stop() {
        running = false;
        clientSocket.close();
    }


    // поток приёма UDP
    @Override
    public void run() {
        byte[] buf = new byte[100000];

        while (running && !clientSocket.isClosed()) {
            DatagramPacket packet = new DatagramPacket(buf, buf.length);

            try {
                clientSocket.receive(packet);
                if (masterAddress!=null&&masterAddress.equals(packet.getAddress())&&masterPort==packet.getPort()) {
                    leftTime = timeout;
                    System.out.println("command from server");
                }
                byte[] data = new byte[packet.getLength()];
                System.arraycopy(packet.getData(), 0, data, 0, packet.getLength());

                try {
                    SnakesProto.GameMessage message = SnakesProto.GameMessage.parseFrom(data);
                    handleIncomingMessage(message, packet.getAddress(), packet.getPort());
                }
                catch (IOException e) {
                    System.out.println("WARN: " + e.getMessage());
                }

            } catch (SocketException se) {
                if (!running) break;
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }


    private void resendLoop() {
        while (running && !clientSocket.isClosed()) {
            try {
                Thread.sleep(MainController.getInstance().getClientModel().getStateDelay()/10);

                synchronized (messagesOnAck) {
                    Iterator<PendingMessage> it = messagesOnAck.iterator();

                    while (it.hasNext()) {
                        PendingMessage pm = it.next();

                        if (masterAddress == null || masterPort == -1) {
                            if (!pm.msg.hasJoin()) {
                                it.remove();
                                continue;
                            }
                        }

                        DatagramPacket packet = new DatagramPacket(
                                pm.msg.toByteArray(),
                                pm.msg.toByteArray().length,
                                masterAddress,
                                masterPort
                        );

                        clientSocket.send(packet);
                    }
                }

            } catch (InterruptedException e) {
                break;
            } catch (Exception ignored) {}
        }
    }


    private void handleIncomingMessage(SnakesProto.GameMessage message, InetAddress address, int port) {
        System.out.println(masterAddress + ":" + masterPort);
        long seq = message.getMsgSeq();
        if (message.hasAck()) {
            synchronized (messagesOnAck) {
                var iterator = messagesOnAck.iterator();
                while (iterator.hasNext()) {
                    PendingMessage pm = iterator.next();
                    if (seq == pm.msg.getMsgSeq()) {
                        if (pm.msg.hasJoin()) {
                            masterAddress = pm.address;
                            masterPort = pm.port;
                            clientId = message.getReceiverId(); // <-- Вот это ID, который присваивается на сервере
                            MainController.getInstance().setId(clientId); // <-- Передаем его в клиентскую модель
                        }
                        iterator.remove();
                    }
                }
            }
        }

        else if (message.hasError()) {
            if (masterAddress==null||masterPort==-1) {
                return;
            }
            if (!masterAddress.equals(address)||masterPort!=port) {
                return;
            }
            synchronized (messagesOnAck) {
                var iterator = messagesOnAck.iterator();
                while (iterator.hasNext()) {
                    PendingMessage pm = iterator.next();
                    if (seq == pm.msg.getMsgSeq()) {
                        if (pm.msg.hasJoin()) {
                            MainController.getInstance().setId(message.getReceiverId());
                        }
                        iterator.remove();
                    }
                }
            }
            synchronized (this) {
                closeConnection();
            }
        }
        else if (message.hasState()) {

            System.out.println("seq: " + seq);
            if (masterAddress==null||masterPort==-1) {
                return;
            }
            if (!masterAddress.equals(address)||masterPort!=port) {
                return;
            }
            if (stateOrder<message.getState().getState().getStateOrder()) {
                stateOrder=message.getState().getState().getStateOrder();
                SnakesProto.GameMessage.StateMsg state = message.getState();
                UnpackedMessage unpackedMessage = ProtocolParser.unpackStateMessage(state, timeout);
                clientList = unpackedMessage.getClients();
                MainController.getInstance().setState(unpackedMessage);

            }
            sendAck(masterAddress, masterPort, message.getMsgSeq(), clientId);
        }
        else if (message.hasRoleChange()) {
            System.out.println("seq: " + seq);
            System.out.println("role change from server :" + message.getRoleChange().getReceiverRole() + " " + message.getRoleChange().getSenderRole());
            if (masterAddress==null||masterPort==-1) {
                return;
            }
            if (!masterAddress.equals(address)||masterPort!=port) {
                return;
            }
            if (message.getRoleChange().getSenderRole()==SnakesProto.NodeRole.MASTER&&message.getRoleChange().getReceiverRole()==SnakesProto.NodeRole.DEPUTY) {
                synchronized (this) {
                    MainController.getInstance().getClientModel().setRole(SnakesProto.NodeRole.DEPUTY);
                    System.out.println("SET DEPUTY");
                }
            }
            else if (message.getRoleChange().getSenderRole()==SnakesProto.NodeRole.MASTER) {
                synchronized (this) {
                    masterAddress = address;
                    masterPort = port;
                    System.out.println("SET MASTER: " + address + ":" + port);
                }
            }
            else if (message.getRoleChange().getSenderRole()==SnakesProto.NodeRole.VIEWER) {
                synchronized (this) {
                    if (masterAddress!=null&&masterAddress.equals(address)&&masterPort==port) {
                        masterOff=true;
                    }
                    System.out.println("MASTER LEAVE: " + address + ":" + port);
                    sendAck(address, port, message.getMsgSeq(), clientId);
                    return;
                }
            }
            sendAck(masterAddress, masterPort, message.getMsgSeq(), clientId);
        }
        else {
            if (masterAddress==null||masterPort==-1) {
                return;
            }
            sendAck(masterAddress, masterPort, message.getMsgSeq(), clientId);
        }
    }

    public void moveUp() {
        try {
            SnakesProto.GameMessage message = SnakesProto.GameMessage.newBuilder()
                    .setMsgSeq(IdGenerator.newSec())
                    .setSteer(SnakesProto.GameMessage.SteerMsg.newBuilder()
                            .setDirection(SnakesProto.Direction.UP)
                            .build())
                    .build();


            // добавляем в очередь на ожидание ACK
            messagesOnAck.add(new PendingMessage(message, masterAddress, masterPort));

            DatagramPacket packet =
                    new DatagramPacket(message.toByteArray(), message.toByteArray().length, masterAddress, masterPort);

            clientSocket.send(packet);
            System.out.println("Steer");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void moveDown() {
        try {
            SnakesProto.GameMessage message = SnakesProto.GameMessage.newBuilder()
                    .setMsgSeq(IdGenerator.newSec())
                    .setSteer(SnakesProto.GameMessage.SteerMsg.newBuilder()
                            .setDirection(SnakesProto.Direction.DOWN)
                            .build())
                    .build();


            // добавляем в очередь на ожидание ACK
            messagesOnAck.add(new PendingMessage(message, masterAddress, masterPort));

            DatagramPacket packet =
                    new DatagramPacket(message.toByteArray(), message.toByteArray().length, masterAddress, masterPort);

            clientSocket.send(packet);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void moveLeft() {
        try {
            SnakesProto.GameMessage message = SnakesProto.GameMessage.newBuilder()
                    .setMsgSeq(IdGenerator.newSec())
                    .setSteer(SnakesProto.GameMessage.SteerMsg.newBuilder()
                            .setDirection(SnakesProto.Direction.LEFT)
                            .build())
                    .build();


            // добавляем в очередь на ожидание ACK
            messagesOnAck.add(new PendingMessage(message, masterAddress, masterPort));

            DatagramPacket packet =
                    new DatagramPacket(message.toByteArray(), message.toByteArray().length, masterAddress, masterPort);

            clientSocket.send(packet);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void moveRight() {
        try {
            SnakesProto.GameMessage message = SnakesProto.GameMessage.newBuilder()
                    .setMsgSeq(IdGenerator.newSec())
                    .setSteer(SnakesProto.GameMessage.SteerMsg.newBuilder()
                            .setDirection(SnakesProto.Direction.RIGHT)
                            .build())
                    .build();


            // добавляем в очередь на ожидание ACK
            messagesOnAck.add(new PendingMessage(message, masterAddress, masterPort));

            DatagramPacket packet =
                    new DatagramPacket(message.toByteArray(), message.toByteArray().length, masterAddress, masterPort);

            clientSocket.send(packet);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void sendAck(InetAddress address, int port, long msgSeq, int id) {
        System.out.println("address: " + address + "port: "+port);
        SnakesProto.GameMessage ackMessage = SnakesProto.GameMessage.newBuilder()
                .setMsgSeq(msgSeq)
                .setAck(SnakesProto.GameMessage.AckMsg.newBuilder().build())
                .setReceiverId(id)
                .setSenderId(clientId)
                .build();

        DatagramPacket ackPacket = new DatagramPacket(
                ackMessage.toByteArray(),
                ackMessage.toByteArray().length,
                address,
                port);

        try {
            System.out.println("ACK Sending msgSeq=" + msgSeq);
            System.out.println("Master: " + address + ":" + port);
            clientSocket.send(ackPacket);
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }



}
