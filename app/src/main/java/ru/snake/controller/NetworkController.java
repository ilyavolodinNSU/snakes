package ru.snake.controller;

import me.ippolitov.fit.snakes.SnakesProto;
import ru.snake.controller.client.ClientManager;
import ru.snake.controller.multicast.MulticastReceiver;
import ru.snake.controller.multicast.MulticastSender;
import ru.snake.controller.server.Client;
import ru.snake.controller.server.ServerManager;
import ru.snake.model.JoinableGame;

import java.net.*;
import java.util.List;

public class NetworkController {
    private DatagramSocket serverSocket;

    private DatagramSocket clientSocket;
    private MulticastSocket multicastClientSocket;

    private MulticastSender multicastSender;
    private MulticastReceiver multicastReceiver;


    private int TIMEOUT=10;

    String MULTICAST_ADDRESS = "239.192.0.4";
    int MULTICAST_PORT = 9192;

    ClientManager clientManager;
    ServerManager serverManager;

    Thread multicastReceiverThread;
    Thread multicastSenderThread;

    public void createServerSocket() {
        try {
            serverSocket = new DatagramSocket();
            serverManager = new ServerManager(serverSocket, TIMEOUT);
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    public int getLocalPortServerSocket() {
        return serverSocket.getLocalPort();
    }

    public void createClientSocket() {
        try {
            clientSocket = new DatagramSocket();
            clientManager = new ClientManager(clientSocket, TIMEOUT);
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void announceMulticast(int width, int height, int foodStatic, long stateDelay, String gameName) {
        multicastSender = new MulticastSender(width, height, foodStatic, stateDelay, gameName, serverSocket, MULTICAST_ADDRESS, MULTICAST_PORT);
        multicastSenderThread = new Thread(multicastSender);
        multicastSenderThread.setDaemon(true);
        multicastSenderThread.start();
    }

    public void listenAnnouncementsMulticast() {
        try {
            multicastClientSocket = new MulticastSocket(MULTICAST_PORT);
            multicastReceiver = new MulticastReceiver(MULTICAST_ADDRESS, MULTICAST_PORT, multicastClientSocket);
            multicastReceiverThread = new Thread(multicastReceiver);
            multicastReceiverThread.setDaemon(true);
            multicastReceiverThread.start();
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void stopListenAnnouncementsMulticast() {
        try {
            multicastClientSocket.close();
            multicastReceiverThread.join();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void joinGame(JoinableGame game, String playerName, SnakesProto.NodeRole role) {
        try {
            clientManager.joinToGame(game.getSenderIp(), game.getSenderPort(), game.getName(), playerName, role);
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void moveUp() {
        clientManager.moveUp();
    }

    public void moveDown() {
        clientManager.moveDown();
    }

    public void moveLeft() {
        clientManager.moveLeft();
    }

    public void moveRight() {
        clientManager.moveRight();
    }

    public void stopAnnounceMulticast() {
        multicastSenderThread.interrupt();
    }

    public void exitGame() {
        clientManager.exitGame();
        serverManager.exitGame();
    }

    public List<Client> getClientListFromServerManager() {
        return serverManager.getClientList();
    }

    public List<Client> getClientListFromClientManager() {
        return clientManager.getClientList();
    }

    public void takeOverControl(List<Client> clientList, DatagramSocket socket) {
        if (multicastSender!=null) {
            multicastSender.takeOverControl(socket);
            this.serverSocket=socket;
        }
        serverManager.takeOverControl(clientList, socket);
    }

    public int getStateOrder() {
        return clientManager.getStateOrder();
    }

    public void reloadServerSocket(DatagramSocket serverSocket) {
        this.serverSocket=serverSocket;
    }

    public void setTimeout(int timeout) {
        this.TIMEOUT = timeout;
        serverManager.setTimeout(timeout);
        clientManager.setTimeout(timeout);
    }
}
