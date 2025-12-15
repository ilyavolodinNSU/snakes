package ru.snake.model.entities;

public class SnakeSegment extends BaseEntity {
    private SnakeSegment nextTail;
    private SnakeSegment prevTail;
    private SnakeHead snakeHead;

    public SnakeSegment(int x, int y, SnakeHead snakeHead) {
        this.x = x;
        this.y = y;
        this.snakeHead = snakeHead;
        this.nextTail = null;
        this.prevTail = null;
    }

    public SnakeSegment() {
        this.snakeHead = null;
        this.nextTail = null;
        this.prevTail = null;
    }

    public SnakeSegment getNextTail() {
        return nextTail;
    }

    public void setNextTail(SnakeSegment nextTail) {
        this.nextTail = nextTail;
    }

    public SnakeSegment getPrevTail() {
        return prevTail;
    }

    public void setPrevTail(SnakeSegment prevTail) {
        this.prevTail = prevTail;
    }

    public SnakeHead getSnakeHead() {
        return snakeHead;
    }
}
