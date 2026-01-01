package ru.snake.model.models;

import me.ippolitov.fit.snakes.SnakesProto;
import ru.snake.controller.parsers.UnpackedMessage;
import ru.snake.model.Game;
import ru.snake.model.JoinableGame;
import ru.snake.model.Player;
import ru.snake.model.generator.IdGenerator;
import ru.snake.observer.DataTransferObject;
import ru.snake.observer.Notifications;
import ru.snake.observer.Observable;
import ru.snake.observer.Observer;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ClientModel implements Observable {
    private final List<Observer> observers = new ArrayList<>();
    private final List<JoinableGame> joinableGameList = new ArrayList<>();
    private static final long CLEANUP_INTERVAL = 2000;

    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r);
                t.setDaemon(true);
                return t;
            });

    private long selfId;
    private List<Player> players = new ArrayList<>();
    private int foodCount;
    private int stateDelay;

    Game game;

    SnakesProto.NodeRole role;
    public ClientModel() {
        this.selfId = IdGenerator.newId();
        scheduler.scheduleAtFixedRate(this::removeExpiredGames, CLEANUP_INTERVAL, CLEANUP_INTERVAL, TimeUnit.MILLISECONDS);
    }

    public List<Player> getPlayers() {
        return players;
    }

    public void removeExpiredGames() {
        joinableGameList.removeIf(JoinableGame::isExpired);

        notifyObservers(Notifications.UPDATED_JOINABLEGAMES, new DataTransferObject.Builder()
                .setJoinableGames(joinableGameList)
                .build());
    }

    public void setRole(SnakesProto.NodeRole role) {
        this.role = role;
    }

    public SnakesProto.NodeRole getRole() {
        return role;
    }

    @Override
    public void addObserver(Observer observer) {
        observers.add(observer);
    }

    @Override
    public void removeObserver(Observer observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers(Notifications notification, DataTransferObject data) {
        for (Observer observer : observers) observer.notify(notification, data);
    }

    public long addJoinableGame(String name, int countOfPlayers, InetAddress senderIp, int senderPort, int width, int height, int stateDelay, int foodCount) {
        JoinableGame existingGame = joinableGameList.stream()
                .filter(g -> g.getSenderIp().equals(senderIp) && g.getSenderPort() == senderPort)
                .findFirst()
                .orElse(null);
        if (existingGame != null) {
            existingGame.refresh(name, countOfPlayers);
            return existingGame.getId();
        }

        JoinableGame joinableGame = new JoinableGame(name, countOfPlayers, senderIp, senderPort, width, height, stateDelay, foodCount);
        joinableGameList.add(joinableGame);

        notifyObservers(Notifications.UPDATED_JOINABLEGAMES, new DataTransferObject.Builder()
                .setJoinableGames(joinableGameList)
                .build());

        return joinableGame.getId();
    }

    public JoinableGame getJoinableGame(long id) {
        for (JoinableGame joinableGame : joinableGameList) {
            if (joinableGame.getId() == id) return joinableGame;
        }
        return null;
    }

    public void loadGame(int width, int height, String gameName, int stateDelay, int foodCount) {
        game = new Game();
        this.stateDelay = stateDelay;
        this.foodCount = foodCount;
        game.createGame(width, height, gameName);
        notifyObservers(Notifications.LOADED_GAME, new DataTransferObject.Builder()
                .setWidth(width)
                .setHeight(height)
                .setField(game.getField())
                .build());
    }


    public void setId(int id) {
        selfId = id;
    }

    public long getSelfId() {
        return selfId;
    }


    public void setState(UnpackedMessage state) {
        setPlayers(state.getPlayers());
        game.setFoodList(state.getFoods());
        notifyObservers(Notifications.UPDATED_STATE, new DataTransferObject.Builder()
                .setPlayers(state.getPlayers())
                .setWidth(getWidth())
                .setHeight(getHeight())
                .setFoodList(state.getFoods())
                .setClientList(state.getClients())
                .build());
    }

    public void setPlayers(List<Player> players) {
        for (Player player : players) {
            System.out.println("clientsnakehead: " + player.getSnakeHead());
        }
        this.players = players;
    }

    public int getWidth() {
        return game.getWidth();
    }

    public int getHeight() {
        return game.getHeight();
    }

    public void exitGame() {
        notifyObservers(Notifications.EXIT_GAME, new DataTransferObject.Builder()
                .setWidth(game.getWidth())
                .setHeight(game.getHeight())
                .build());
        // Не очищаем игру, чтобы зомби-змейка продолжала отображаться
        // game = null; // Закомментировано
    }

    public void exitGameOnTimeout() {
        notifyObservers(Notifications.TIMEOUT, new DataTransferObject.Builder()
                .setWidth(game.getWidth())
                .setHeight(game.getHeight())
                .build());
        game = null;
    }

    public long getStateDelay() {
        return stateDelay;
    }

    public int getFoodCount() {
        return foodCount;
    }

    public Game getGame() {
        return game;
    }
}