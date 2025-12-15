package ru.snake.observer;


public interface Observer {
    void notify(Notifications notification, DataTransferObject data);
}

