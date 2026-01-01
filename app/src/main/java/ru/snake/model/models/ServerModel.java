package ru.snake.model.models;

import me.ippolitov.fit.snakes.SnakesProto;
import ru.snake.controller.server.Client;
import ru.snake.model.Field;
import ru.snake.model.Game;
import ru.snake.model.JoinableGame;
import ru.snake.model.Player;
import ru.snake.model.entities.Food;
import ru.snake.model.entities.SnakeHead;
import ru.snake.observer.DataTransferObject;
import ru.snake.observer.Notifications;
import ru.snake.observer.Observable;
import ru.snake.observer.Observer;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;

public class ServerModel {

    private final List<Observer> observers = new ArrayList<>();
    private final List<JoinableGame> joinableGameList = new ArrayList<>();

    private int selfId;
    private List<Player> players = new ArrayList<>();
    private int foodCount;
    private int stateDelay = 1000;

    Game game;


    boolean collision = true;
    public int getId() {
        return selfId;
    }

    public boolean createPlayer(long id, String name, InetAddress address, int port, SnakesProto.NodeRole role) {
        System.out.println("Creating player " + id + " " + name + " " + address + " " + port + " " + role);
        if (role == SnakesProto.NodeRole.NORMAL || role == SnakesProto.NodeRole.MASTER) {
            int[] pos = game.spawnPlayer(id);
            if (pos != null) {
                players.add(new Player(id, name, pos[0], pos[1], address, port));
                return true;
            }
        }
        else return role == SnakesProto.NodeRole.VIEWER;
        return false;
    }

    public void createGame(int width, int height, int foodCount, int stateDelay, String gameName) {
        game = new Game();
        game.createGame(width, height, gameName);
        this.foodCount = foodCount;
        this.stateDelay = stateDelay;
    }


    public void stopGame() {
        players.clear();
        if (game != null) {
            game.getFoodList().clear();
        }
        game = null;
        this.foodCount = -1;
        this.stateDelay = 1000;
    }

    public List<Player> getPlayers() {
        return players;
    }

    public void newState() {
        if (game == null) return;
        game.eatFood(players);
        for (Player player : players) {
            SnakeHead snake = player.getSnakeHead();
            if (snake==null) {
                continue;
            }
            snake.move(getWidth(), getHeight());
        }

        game.updateField(getPlayers(), game.getFoodList());
        game.destroySnakes(getPlayers());
        game.updateField(getPlayers(), game.getFoodList());
        if (!players.isEmpty()) {
            game.updateFood(foodCount + players.size());
        }
        game.updateField(getPlayers(), game.getFoodList());
    }

    public int getWidth() {
        return game.getWidth();
    }

    public int getHeight() {
        return game.getHeight();
    }

    public Field getField() {
        return game.getField();
    }

    public void setDirection(long id, SnakesProto.Direction direction) {
        for (Player player : players) {
            if (player.getId() == id) player.setDirection(direction);
        }
    }

    public List<Food> getFoodList() {
        return game.getFoodList();
    }

    public Game getGame() {
        return game;
    }

    public int getFoodStatic() {
        return foodCount;
    }

    public long getStateDelay() {
        return stateDelay;
    }

    public void makePlayerZombie(long id) {
        for (Player player : players) {
            System.out.println(player.getId() + " " + id);
            if (player.getId() == id) {
                System.out.println("ZOMBIE + " + player.getSnakeHead());
                if (player.getSnakeHead()!=null) {
                    player.getSnakeHead().setState(SnakesProto.GameState.Snake.SnakeState.ZOMBIE);
                }
            }
        }
    }

    public void createGame(int foodCount, int stateDelay, Game game, List<Player> players, List<Food> foodList) {
        this.game = game;
        this.foodCount = foodCount;
        this.stateDelay = stateDelay;
        this.players = players;
        game.setFoodList(foodList);
        game.updateField(getPlayers(), game.getFoodList());
        System.out.println(players.size() + " players created");
        for (Player player : players) {
            System.out.println(player.getSnakeHead());
        }
    }

    public String getGameName() {
        return game.getGameName();
    }

    public void exitGame() {
        // Не очищаем игру полностью, только делаем зомби всех игроков
        for (Player player : players) {
            makePlayerZombie(player.getId());
        }
        // Игра продолжается, зомби-змейки остаются на поле
    }
}