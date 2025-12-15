package ru.snake.model;

import ru.snake.model.generator.IdGenerator;

import java.net.InetAddress;

public class JoinableGame {
    private String name;
    private int countOfPlayers;
    private final long id;

    private final InetAddress senderIp;
    private final int senderPort;

    private long lastUpdateTime;
    private final long TIMEOUT_MILLIS = 3500; // время жизни
    private final int width;
    private final int height;

    private final int stateDelay;
    private final int foodStatic;

    public JoinableGame(String name, int countOfPlayers, InetAddress senderIp, int senderPort, int width, int height, int stateDelay, int foodStatic) {
        this.name = name;
        this.countOfPlayers = countOfPlayers;
        this.senderIp = senderIp;
        this.senderPort = senderPort;
        this.lastUpdateTime = System.currentTimeMillis();
        this.id = IdGenerator.newId();
        this.width = width;
        this.height = height;
        this.stateDelay = stateDelay;
        this.foodStatic = foodStatic;
    }

    public String getName() {
        return name;
    }

    public long getId() {
        return id;
    }

    public int getCountOfPlayers() {
        return countOfPlayers;
    }

    public InetAddress getSenderIp() {
        return senderIp;
    }

    public int getSenderPort() {
        return senderPort;
    }

    // Вызывай это, когда получаешь новый пакет об игре
    public void refresh(String name, int countOfPlayers) {
        this.name = name;
        this.countOfPlayers = countOfPlayers;
        lastUpdateTime = System.currentTimeMillis();
    }

    // Проверка на истечение таймаута
    public boolean isExpired() {
        return System.currentTimeMillis() - lastUpdateTime > TIMEOUT_MILLIS;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getStateDelay() {
        return stateDelay;
    }

    public int getFoodStatic() {
        return foodStatic;
    }
}
