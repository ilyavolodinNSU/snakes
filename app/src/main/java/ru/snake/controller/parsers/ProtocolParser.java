package ru.snake.controller.parsers;

import me.ippolitov.fit.snakes.SnakesProto;
import ru.snake.controller.MainController;
import ru.snake.controller.server.Client;
import ru.snake.model.generator.IdGenerator;
import ru.snake.model.Player;
import ru.snake.model.entities.Food;
import ru.snake.model.entities.SnakeHead;
import ru.snake.model.models.ClientModel;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;

public class ProtocolParser {
    public static SnakesProto.GameMessage buildStateMsg(List<Player> playerList, long serverId, List<Food> foodList, List<Client> clientList) {
        List<me.ippolitov.fit.snakes.SnakesProto.GameState.Snake> snakes = new ArrayList<>();
        List<SnakesProto.GamePlayer> gamePlayers = buildGamePlayers(playerList, clientList);

        for (Player player : playerList) {
            if (player.getSnakeHead()!=null) {
                List<SnakesProto.GameState.Coord> coords = SnakeParser.serializeSnake(player.getSnakeHead());
                SnakesProto.GameState.Snake snake = me.ippolitov.fit.snakes.SnakesProto.GameState.Snake.newBuilder()
                        .setState(player.getSnakeHead().getState())
                        .setPlayerId((int) player.getId())
                        .addAllPoints(coords)
                        .setHeadDirection(player.getSnakeHead().getDirection())
                        .build();
                snakes.add(snake);
            }
        }

        List<SnakesProto.GameState.Coord> foodCoords = new ArrayList<>();
        for (Food food : foodList) {
            if (food==null) {
                break;
            }
            foodCoords.add(SnakesProto.GameState.Coord.newBuilder().setX(food.getX()).setY(MainController.getInstance().getServerModel().getHeight()-food.getY()-1).build());
        }

        SnakesProto.GameState state = me.ippolitov.fit.snakes.SnakesProto.GameState.newBuilder()
                .setStateOrder((int) IdGenerator.newState())
                .addAllSnakes(snakes)
                .setPlayers(me.ippolitov.fit.snakes.SnakesProto.GamePlayers.newBuilder().addAllPlayers(gamePlayers).build())
                .addAllFoods(foodCoords)
                .build();


        return me.ippolitov.fit.snakes.SnakesProto.GameMessage.newBuilder()
                .setMsgSeq(IdGenerator.newSec())
                .setState(me.ippolitov.fit.snakes.SnakesProto.GameMessage.StateMsg.newBuilder().setState(state).build())
                .setSenderId((int) serverId)
                .build();
    }

    public static UnpackedMessage unpackStateMessage(SnakesProto.GameMessage.StateMsg stateMsg, int timeout) {
        List<SnakesProto.GameState.Snake> snakes = stateMsg.getState().getSnakesList();
        List<SnakesProto.GamePlayer> players = stateMsg.getState().getPlayers().getPlayersList();

        List<SnakeHead> heads = new ArrayList<>();
        for (int i=0; i!=snakes.size(); i++) {
            heads.add(SnakeParser.deserializeSnake(snakes.get(i)));
        }


        List<Player> playerList = new ArrayList<>();

        for (int i=0; i!=players.size(); i++) {
            try {
                SnakesProto.GamePlayer gamePlayer = players.get(i);
                InetAddress addr = InetAddress.getByName(gamePlayer.getIpAddress());
                SnakeHead head = heads.stream()
                        .filter(x -> x.getPlayerId() == gamePlayer.getId())
                        .findFirst()
                        .orElse(null);

                if (head != null) heads.remove(head);

                playerList.add(
                        new Player(
                                gamePlayer.getId(),
                                gamePlayer.getName(),
                                addr,
                                gamePlayer.getPort(),
                                head,
                                gamePlayer.getScore()
                        )
                );
            }
            catch (UnknownHostException e) {
                e.printStackTrace();
            }
        }

        for (SnakeHead head : heads) {
            playerList.add(
                    new Player(
                            head.getPlayerId(),
                            null,
                            null,
                            -1,
                            head,
                            -1
                    )
            );
        }


        List<Food> foodList = new ArrayList<>();

        List<SnakesProto.GameState.Coord> foods = stateMsg.getState().getFoodsList();
        for (int i=0; i!=foods.size(); i++) {
            foodList.add(new Food(foods.get(i).getX(), MainController.getInstance().getClientModel().getHeight()-foods.get(i).getY()-1));
        }

        List<Client> clientList = new ArrayList<>();

        for (int i=0; i!=players.size(); i++) {
            InetAddress addr;
            try {
                addr = InetAddress.getByName(players.get(i).getIpAddress());
            } catch (UnknownHostException e) {
                throw new RuntimeException(e);
            }
            clientList.add(new Client(addr, players.get(i).getPort(), timeout, players.get(i).getRole(), players.get(i).getId()));
        }

        return new UnpackedMessage.Builder()
                .setPlayers(playerList)
                .setClients(clientList)
                .setFoods(foodList)
                .build();
    }


    public static List<SnakesProto.GamePlayer> buildGamePlayers(List<Player> playerList, List<Client> clientList) {
        List<SnakesProto.GamePlayer> gamePlayers = new ArrayList<>();
        boolean isPlayer;
        for (Client client : clientList) {
            isPlayer = false;
            for (Player player : playerList) {
                if (client.getId() == player.getId()) {
                    SnakesProto.GamePlayer gamePlayer = me.ippolitov.fit.snakes.SnakesProto.GamePlayer.newBuilder()
                            .setName(player.getName())
                            .setId((int) client.getId())
                            .setIpAddress(client.getAddress().getHostAddress())
                            .setPort(client.getPort())
                            .setRole(client.getRole())
                            .setScore(player.getScore())
                            .build();
                    gamePlayers.add(gamePlayer);
                    isPlayer = true;
                    break;
                }
            }
            if (!isPlayer) {
                SnakesProto.GamePlayer gamePlayer = me.ippolitov.fit.snakes.SnakesProto.GamePlayer.newBuilder()
                        .setName("")
                        .setId((int) client.getId())
                        .setIpAddress(client.getAddress().getHostAddress())
                        .setPort(client.getPort())
                        .setRole(client.getRole())
                        .setScore(0)
                        .build();
                gamePlayers.add(gamePlayer);
            }
        }

        return gamePlayers;
    }


    public static SnakesProto.GameMessage buildAnnouncementMessage(int width, int height, int foodStatic, long stateDelay, String gameName, List<Client> clientList) {

        List<Player> notZombie = new ArrayList<>();
        for (Player player : MainController.getInstance().getPlayers()) {
            if (player.getSnakeHead()!=null) {
                if (player.getSnakeHead().getState() == SnakesProto.GameState.Snake.SnakeState.ALIVE) {
                    notZombie.add(player);
                }
            }
        }

        return SnakesProto.GameMessage.newBuilder()
                .setAnnouncement(SnakesProto.GameMessage.AnnouncementMsg.newBuilder()
                        .addGames(0, SnakesProto.GameAnnouncement.newBuilder()
                                .setPlayers(SnakesProto.GamePlayers.newBuilder().addAllPlayers(ProtocolParser.buildGamePlayers(notZombie, clientList))
                                        .build())
                                .setConfig(SnakesProto.GameConfig.newBuilder()
                                        .setWidth(width)
                                        .setHeight(height)
                                        .setFoodStatic(foodStatic)
                                        .setStateDelayMs((int)stateDelay)
                                        .build())
                                .setGameName(gameName)
                                .build())
                        .build())
                .setMsgSeq(0)
                .build();
    }
}

