package ru.snake.model;

import me.ippolitov.fit.snakes.SnakesProto;
import ru.snake.model.entities.SnakeHead;

import java.net.InetAddress;

public class Player {
    long id;
    String name;
    SnakeHead snakeHead;
    int score=0;

    InetAddress address;
    int port;

    public Player(long id, String name, int x, int y, InetAddress address, int port) {
        this.id = id;
        this.snakeHead = new SnakeHead(x, y, id, SnakesProto.GameState.Snake.SnakeState.ALIVE);
        this.name = name;
        this.address = address;
        this.port = port;
    }

    public Player(long id, String name, InetAddress address, int port, SnakeHead snakeHead, int score) {
        this.id = id;
        this.snakeHead = snakeHead;
        this.name = name;
        this.address = address;
        this.port = port;
        this.score = score;
    }

    public Player(long id, String name, InetAddress address, int port) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.port = port;
    }

    public long getId() {
        return id;
    }

    public SnakeHead getSnakeHead() {
        return snakeHead;
    }

    public int getScore() {
        return score;
    }

    public String getName() {
        return name;
    }

    public InetAddress getAddress() {
        return address;
    }

    public int getPort() {
        return port;
    }

    public void setDirection(SnakesProto.Direction direction) {
        System.out.println("snakeHead" + snakeHead);
        snakeHead.setDirection(direction);
    }

    public void addScore() {
        score++;
    }

    public void setSnakeHead(SnakeHead snakeHead) {
        this.snakeHead = snakeHead;
    }
}
