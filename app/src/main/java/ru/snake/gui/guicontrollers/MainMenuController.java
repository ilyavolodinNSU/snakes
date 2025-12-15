package ru.snake.gui.guicontrollers;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import ru.snake.controller.MainController;
import ru.snake.gui.SceneManager;

public class MainMenuController {
    //кнопки
    public Button btnCreate;
    public Button btnJoin;
    public Button btnSettings;
    public Button btnExit;

    //

    @FXML
    protected void initialize() {
        btnCreate.setOnAction(event -> createGame());
        btnJoin.setOnAction(event -> searchGames());
    }


    private void createGame() {
        SceneManager.swipeTo("createGameMenu");
    }

    private void searchGames() {
        SceneManager.swipeTo("joinGameMenu");
        MainController.getInstance().searchGames();
    }
}