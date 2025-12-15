package ru.snake.controller.parsers;

import ru.snake.controller.server.Client;
import ru.snake.model.Player;
import ru.snake.model.entities.Food;

import java.util.ArrayList;
import java.util.List;

public class UnpackedMessage {
    private final List<Player> players;
    private final List<Food> foods;
    private final List<Client> clients;

    public List<Player> getPlayers() {
        return players;
    }

    public List<Food> getFoods() {
        return foods;
    }

    public List<Client> getClients() {
        return clients;
    }

    private UnpackedMessage(Builder builder) {
        this.players = builder.players;
        this.foods = builder.foods;
        this.clients = builder.clients;
    }

    public static class Builder {
        private List<Player> players = new ArrayList<>();
        private List<Food> foods = new ArrayList<>();
        private List<Client> clients = new ArrayList<>();

        public Builder setPlayers(List<Player> players) {
            this.players = players;
            return this;
        }

        public Builder setFoods(List<Food> foods) {
            this.foods = foods;
            return this;
        }

        public Builder setClients(List<Client> clientList) {
            this.clients = clientList;
            return this;
        }

        public UnpackedMessage build() {
            return new UnpackedMessage(this);
        }
    }
}
