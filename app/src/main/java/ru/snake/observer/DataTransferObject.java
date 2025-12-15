package ru.snake.observer;

import ru.snake.controller.server.Client;
import ru.snake.model.Field;
import ru.snake.model.JoinableGame;
import ru.snake.model.Player;
import ru.snake.model.entities.Food;

import java.util.List;

public class DataTransferObject {
    private final List<JoinableGame> joinableGames;
    private final List<Player> players;
    private final List<Food> foodList;
    private final int width;
    private final int height;
    private final Field field;
    private final List<Client> clientList;

    private DataTransferObject(Builder builder) {
        this.joinableGames = builder.joinableGames;
        this.players = builder.players;
        this.foodList = builder.foodList;
        this.width = builder.width;
        this.height = builder.height;
        this.field = builder.field;
        this.clientList = builder.clientList;
    }

    public List<JoinableGame> getJoinableGames() {
        return joinableGames;
    }

    public List<Player> getPlayers() {
        return players;
    }

    public List<Food> getFoodList() {
        return foodList;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public Field getField() {
        return field;
    }

    public List<Client> getClientList() {
        return clientList;
    }

    public static class Builder {
        private List<JoinableGame> joinableGames;
        private List<Player> players;
        private List<Food> foodList;
        private int width;
        private int height;
        private Field field;
        private List<Client> clientList;

        public Builder setJoinableGames(List<JoinableGame> joinableGames) {
            this.joinableGames = joinableGames;
            return this;
        }

        public Builder setPlayers(List<Player> players) {
            this.players = players;
            return this;
        }

        public Builder setFoodList(List<Food> foodList) {
            this.foodList = foodList;
            return this;
        }

        public Builder setWidth(int width) {
            this.width = width;
            return this;
        }

        public Builder setHeight(int height) {
            this.height = height;
            return this;
        }

        public Builder setField(Field field) {
            this.field = field;
            return this;
        }

        public Builder setClientList(List<Client> clientList) {
            this.clientList = clientList;
            return this;
        }

        public DataTransferObject build() {
            return new DataTransferObject(this);
        }
    }
}
