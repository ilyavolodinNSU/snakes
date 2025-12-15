package ru.snake.gui;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;
import ru.snake.controller.MainController;
import ru.snake.controller.server.Client;
import ru.snake.gui.guicontrollers.GameFieldController;
import ru.snake.gui.guicontrollers.JoinGameController;
import ru.snake.gui.guicontrollers.MainMenuController;
import ru.snake.model.models.ClientModel;
import ru.snake.model.Player;
import ru.snake.model.entities.Food;
import ru.snake.observer.DataTransferObject;
import ru.snake.model.JoinableGame;
import ru.snake.observer.Notifications;
import ru.snake.observer.Observer;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

public class MainApp extends Application implements Observer {
    @Override
    public void start(Stage stage) {
        Platform.setImplicitExit(true);

        ClientModel clientModel = new ClientModel();
        clientModel.addObserver(this);
        MainController.getInstance().setClientModel(clientModel);

        SceneManager.init(stage);

        SceneManager.loadScene("mainMenu", "main-menu.fxml");
        SceneManager.loadScene("createGameMenu", "create-game-menu.fxml");
        SceneManager.loadScene("gameField", "game-field.fxml");
        SceneManager.loadScene("joinGameMenu", "join-game-menu.fxml");

        SceneManager.showSceneInstant("mainMenu");

    }


    public void setGames(List<JoinableGame> games) {
        Objects.requireNonNull(SceneManager.getController("joinGameMenu", JoinGameController.class)).setGames(games);
    }

    public void updateState(List<Player> players, List<Client> clientList, List<Food> foodList, int width, int height) {
        Objects.requireNonNull(SceneManager.getController("gameField", GameFieldController.class)).updateState(players, clientList, foodList, width, height);
    }

    public static void main(String[] args) {
        launch();
    }

    @Override
    public void notify(Notifications notification, DataTransferObject data) {
        switch (notification) {
            case UPDATED_JOINABLEGAMES -> Platform.runLater(() -> setGames(data.getJoinableGames()));
            case UPDATED_STATE -> Platform.runLater(() -> updateState(data.getPlayers(), data.getClientList(), data.getFoodList(), data.getWidth(), data.getHeight()));
            case LOADED_GAME -> Platform.runLater(() -> loadGame(data.getWidth(), data.getHeight()));
            case EXIT_GAME -> Platform.runLater(() -> exitGame(data.getWidth(), data.getHeight()));
            case TIMEOUT -> Platform.runLater(() -> exitGameOnTimeout(data.getWidth(), data.getHeight()));
        }
    }

    private void exitGame(int width, int height) {
        SceneManager.swipeTo("mainMenu");
        Objects.requireNonNull(SceneManager.getController("gameField", GameFieldController.class)).exitGame(width, height);
    }

    private void exitGameOnTimeout(int width, int height) {
        SceneManager.swipeTo("mainMenu");
        Objects.requireNonNull(SceneManager.getController("gameField", GameFieldController.class)).exitGameOnTimeout(width, height);
    }

    private void loadGame(int width, int height) {
        Objects.requireNonNull(SceneManager.getController("gameField", GameFieldController.class)).drawField(width, height);
        Objects.requireNonNull(SceneManager.getController("gameField", GameFieldController.class)).setupListeners(width, height);
    }

}