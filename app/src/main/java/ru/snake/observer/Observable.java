package ru.snake.observer;


public interface Observable {
    void addObserver(Observer observer);
    void removeObserver(Observer observer);
    void notifyObservers(Notifications notification, DataTransferObject data);
}
