package ru.snake.controller;

import me.ippolitov.fit.snakes.SnakesProto;
import ru.snake.controller.parsers.UnpackedMessage;
import ru.snake.controller.server.Client;
import ru.snake.model.generator.IdGenerator;
import ru.snake.model.models.ClientModel;
import ru.snake.model.JoinableGame;
import ru.snake.model.models.ServerModel;
import ru.snake.model.Player;
import ru.snake.model.entities.Food;

import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.List;

public class MainController {
    private static MainController instance;

    private final NetworkController networkController;
    private ServerModel serverModel = new ServerModel();
    private ClientModel clientModel;

    private MainController() {
        networkController = new NetworkController();
        networkController.createClientSocket();
        networkController.createServerSocket();
    }

    public static synchronized MainController getInstance() {
        if (instance == null) {
            instance = new MainController();
        }
        return instance;
    }

    public synchronized void createGame(String gameName, int width, int height, int foodCount, int stateDelay) {
        serverModel.createGame(width, height, foodCount, stateDelay, gameName);
        System.out.println("state delay: " + stateDelay);
        networkController.setTimeout(stateDelay*4/5);
        networkController.announceMulticast(width, height, serverModel.getFoodStatic(), serverModel.getStateDelay(), gameName);
    }

    public synchronized void stopGame() {
        if (serverModel.getGame() != null) {
            serverModel.stopGame();
            networkController.stopAnnounceMulticast();
        }
    }

    public synchronized void searchGames() {
        networkController.listenAnnouncementsMulticast();
    }

    public synchronized void addJoinableGame(String gameName, int countPlayers, InetAddress senderIp, int senderPort, int width, int height, int stateDelay, int foodCount) {
        clientModel.addJoinableGame(gameName, countPlayers, senderIp, senderPort, width, height, stateDelay, foodCount);
    }

    public synchronized void stopSearchGames() {
        networkController.stopListenAnnouncementsMulticast();
    }

    public synchronized void joinGame(long id, String playerName, boolean isViewer) {
        JoinableGame game = clientModel.getJoinableGame(id);
        networkController.setTimeout(game.getStateDelay()*4/5);
        clientModel.loadGame(game.getWidth(), game.getHeight(), game.getName(), game.getStateDelay(), game.getFoodStatic());
        SnakesProto.NodeRole role = isViewer ? SnakesProto.NodeRole.VIEWER : SnakesProto.NodeRole.NORMAL;
        clientModel.setRole(role);
        networkController.joinGame(game, playerName, role);
    }

    public synchronized void selfJoinGame(String gameName, String playerName, int width, int height, int stateDelay, int foodCount) {
        JoinableGame game = new JoinableGame(gameName, 0, InetAddress.getLoopbackAddress(), networkController.getLocalPortServerSocket(), width, height, stateDelay, foodCount);
        clientModel.loadGame(game.getWidth(), game.getHeight(), game.getName(), game.getStateDelay(), game.getFoodStatic());
        clientModel.setRole(SnakesProto.NodeRole.MASTER);
        networkController.joinGame(game, playerName, SnakesProto.NodeRole.MASTER);
    }

    public synchronized void setId(int receiverId) {
        clientModel.setId(receiverId);
    }

    public synchronized boolean createPlayer(long id, String name, InetAddress address, int port, SnakesProto.NodeRole role) {
        return serverModel.createPlayer(id, name, address, port, role);

    }

    public synchronized void moveUp() {
        networkController.moveUp();
    }

    public synchronized void moveDown() {
        networkController.moveDown();
    }

    public synchronized void moveLeft() {
        networkController.moveLeft();
    }

    public synchronized void moveRight() {
        networkController.moveRight();
    }

    public synchronized List<Player> getPlayers() {
        return serverModel.getPlayers();
    }

    public synchronized void setState(UnpackedMessage state) {
        clientModel.setState(state);
    }

    public synchronized ServerModel getServerModel() {
        return serverModel;
    }

    public synchronized List<Food> getFoodList() {
        return serverModel.getFoodList();
    }

    public synchronized void setClientModel(ClientModel clientModel) {
        this.clientModel = clientModel;
    }

    public synchronized ClientModel getClientModel() {
        return clientModel;
    }

    public synchronized void makePlayerZombie(long id) {
        System.out.println("Making player zombie");
        serverModel.makePlayerZombie(id);
    }

    public synchronized void exitGame() {
        // Получаем ID текущего игрока
        if (clientModel != null && clientModel.getPlayers() != null) {
            for (Player player : clientModel.getPlayers()) {
                if (player.getId() == clientModel.getSelfId()) {
                    // Превращаем змейку игрока в зомби на сервере
                    serverModel.makePlayerZombie(player.getId());
                    break;
                }
            }
        }
        
        MainController.getInstance().networkController.exitGame();
        if (clientModel != null) {
            clientModel.exitGame();
        }
        // Не останавливаем серверную модель полностью, только делаем зомби
        // serverModel.exitGame(); // Закомментировано, чтобы змейка не умирала
    }

    public synchronized void exitGameOnTimeout() {
        clientModel.exitGameOnTimeout();
    }

    public synchronized List<Client> getClientList() {
        return networkController.getClientListFromServerManager();
    }

    public synchronized void takeOverControl(DatagramSocket socket) {
        System.out.println("taking control");
        clientModel.setRole(SnakesProto.NodeRole.MASTER);
        IdGenerator.setState(networkController.getStateOrder());
        serverModel.createGame(clientModel.getFoodCount(), (int)clientModel.getStateDelay(), clientModel.getGame(), clientModel.getPlayers(), clientModel.getGame().getFoodList());
        networkController.announceMulticast(serverModel.getWidth(), serverModel.getHeight(), serverModel.getFoodStatic(), serverModel.getStateDelay(), serverModel.getGameName());
        networkController.takeOverControl(networkController.getClientListFromClientManager(), socket);
    }

    // Новый метод для получения ID клиента
    public long getSelfId() {
        return clientModel != null ? clientModel.getSelfId() : -1;
    }
}