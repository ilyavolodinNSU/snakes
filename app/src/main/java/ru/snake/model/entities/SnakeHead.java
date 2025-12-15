package ru.snake.model.entities;

import me.ippolitov.fit.snakes.SnakesProto;

import static ru.snake.controller.parsers.SnakeParser.wrap;

public class SnakeHead extends SnakeSegment {

    private SnakeSegment lastTail;
    private SnakesProto.Direction direction;
    private long playerId;
    private SnakesProto.GameState.Snake.SnakeState state;
    private SnakesProto.Direction lastDirection;

    // --- Конструктор для новой змейки с длиной 1 ---
    public SnakeHead(int x, int y, long playerId, SnakesProto.GameState.Snake.SnakeState state) {
        super(x, y, null);
        this.playerId = playerId;
        this.lastDirection = SnakesProto.Direction.RIGHT;
        this.direction = SnakesProto.Direction.RIGHT;
        this.state = state;

        // создаём первый сегмент хвоста
        SnakeSegment tail = new SnakeSegment(x - 1, y, this);
        this.setNextTail(tail);
        tail.setPrevTail(this);
        setLastTail(tail);
    }



    public SnakeHead(int x, int y, SnakesProto.Direction direction, long playerId, SnakesProto.GameState.Snake.SnakeState state) {
        super(x, y, null);
        this.playerId = playerId;
        this.direction = direction;
        this.state = state;

    }

    public long getPlayerId() {
        return playerId;
    }

    public SnakesProto.Direction getDirection() {
        return direction;
    }

    public void setDirection(SnakesProto.Direction direction) {
        switch (lastDirection) {
            case UP -> {
                if (direction != SnakesProto.Direction.DOWN) {
                    this.direction = direction;
                }
            }
            case DOWN -> {
                if (direction != SnakesProto.Direction.UP) {
                    this.direction = direction;
                }
            }
            case LEFT -> {
                if (direction != SnakesProto.Direction.RIGHT) {
                    this.direction = direction;
                }
            }
            case RIGHT -> {
                if (direction != SnakesProto.Direction.LEFT) {
                    this.direction = direction;
                }
            }
        }
    }


    public void move(int width, int height) {
        if (getNextTail() == null) {
            switch (direction) {
                case UP -> {
                    setY(wrap(getY() + 1, height));
                    lastDirection = SnakesProto.Direction.UP;
                }
                case DOWN -> {
                    setY(wrap(getY() - 1, height));
                    lastDirection = SnakesProto.Direction.DOWN;
                }
                case LEFT -> {
                    setX(wrap(getX() - 1, width));
                    lastDirection = SnakesProto.Direction.LEFT;
                }
                case RIGHT -> {
                    setX(wrap(getX() + 1, width));
                    lastDirection = SnakesProto.Direction.RIGHT;
                }
            }
            return;
        }

        if (getNextTail().getNextTail() == null) {
            int prevX = getX();
            int prevY = getY();
            switch (direction) {
                case UP -> {
                    setY(wrap(getY() + 1, height));
                    lastDirection = SnakesProto.Direction.UP;
                }
                case DOWN -> {
                    setY(wrap(getY() - 1, height));
                    lastDirection = SnakesProto.Direction.DOWN;
                }
                case LEFT -> {
                    setX(wrap(getX() - 1, width));
                    lastDirection = SnakesProto.Direction.LEFT;
                }
                case RIGHT -> {
                    setX(wrap(getX() + 1, width));
                    lastDirection = SnakesProto.Direction.RIGHT;
                }
            }
            getNextTail().setX(prevX);
            getNextTail().setY(prevY);
            return;
        }

        int prevX = getX();
        int prevY = getY();

        switch (direction) {
            case UP -> {
                setY(wrap(getY() + 1, height));
                lastDirection = SnakesProto.Direction.UP;
            }
            case DOWN -> {
                setY(wrap(getY() - 1, height));
                lastDirection = SnakesProto.Direction.DOWN;
            }
            case LEFT -> {
                setX(wrap(getX() - 1, width));
                lastDirection = SnakesProto.Direction.LEFT;
            }
            case RIGHT -> {
                setX(wrap(getX() + 1, width));
                lastDirection = SnakesProto.Direction.RIGHT;
            }
        }

        SnakeSegment last = lastTail;

        SnakeSegment beforeLast = last.getPrevTail();
        if (beforeLast != null) {
            beforeLast.setNextTail(null);
        }
        last.setPrevTail(this);
        last.setNextTail(getNextTail());
        getNextTail().setPrevTail(last);
        setNextTail(last);

        last.setX(prevX);
        last.setY(prevY);

        setLastTail(beforeLast);
    }

    public void grow() {
        SnakeSegment newTail = new SnakeSegment(lastTail.getX(), lastTail.getY(), this);
        lastTail.setNextTail(newTail);
        newTail.setPrevTail(lastTail);
        lastTail = newTail;
    }

    public void setLastTail(SnakeSegment lastTail) {
        this.lastTail = lastTail;
    }

    public void setState(SnakesProto.GameState.Snake.SnakeState state) {
        this.state = state;
    }

    public SnakesProto.GameState.Snake.SnakeState getState() {
        return state;
    }
}
