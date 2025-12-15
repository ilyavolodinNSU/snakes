package ru.snake.controller.parsers;

import me.ippolitov.fit.snakes.SnakesProto;
import ru.snake.controller.MainController;
import ru.snake.model.entities.SnakeHead;
import ru.snake.model.entities.SnakeSegment;

import java.util.ArrayList;
import java.util.List;

public class SnakeParser {
    public static List<SnakesProto.GameState.Coord> serializeSnake(SnakeHead snakeHead) {
        if (snakeHead == null) {
            return null;
        }

        List<SnakesProto.GameState.Coord> snake = new ArrayList<>();

        int height = MainController.getInstance().getServerModel().getHeight();

        snake.add(SnakesProto.GameState.Coord.newBuilder()
                .setX(snakeHead.getX())
                .setY(wrap(height - snakeHead.getY() - 1, height))
                .build());

        SnakeSegment prev = snakeHead;
        SnakeSegment current = snakeHead.getNextTail();

        while (current != null) {
            int difX = current.getX() - prev.getX();
            int difY = wrap(height - current.getY() - 1, height) - wrap(height - prev.getY() - 1, height);

            snake.add(SnakesProto.GameState.Coord.newBuilder()
                    .setX(difX)
                    .setY(difY)
                    .build());

            prev = current;
            current = current.getNextTail();
        }

        return snake;
    }

    public static int wrap(int value, int max) {
        value = value % max;
        if (value < 0) value += max;
        return value;
    }

    public static SnakeHead deserializeSnake(SnakesProto.GameState.Snake snake) {
        long id = snake.getPlayerId();
        List<SnakesProto.GameState.Coord> coords = snake.getPointsList();
        SnakesProto.GameState.Snake.SnakeState snakeState = snake.getState();
        SnakesProto.Direction direction = snake.getHeadDirection();

        int width = MainController.getInstance().getClientModel().getWidth();
        int height = MainController.getInstance().getClientModel().getHeight();

        int headX = coords.getFirst().getX();
        int headY = wrap(height - coords.getFirst().getY() - 1, height);
        SnakeHead snakeHead = new SnakeHead(headX, headY, id, snakeState);
        snakeHead.setDirection(direction);

        SnakeSegment prevTail = snakeHead;

        for (int i = 1; i < coords.size(); i++) {
            SnakesProto.GameState.Coord coord = coords.get(i);

            int tailX = wrap(prevTail.getX() + coord.getX(), width);
            int tailY = wrap(prevTail.getY() - coord.getY(), height);

            SnakeSegment tail = new SnakeSegment(tailX, tailY, snakeHead);
            prevTail.setNextTail(tail);
            tail.setPrevTail(prevTail);

            prevTail = tail;
        }

        snakeHead.setLastTail(prevTail);


        return snakeHead;
    }

}
