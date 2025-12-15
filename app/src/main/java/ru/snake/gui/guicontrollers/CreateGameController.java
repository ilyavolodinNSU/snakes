package ru.snake.gui.guicontrollers;

import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import ru.snake.controller.MainController;
import ru.snake.gui.SceneManager;
import ru.snake.model.generator.IdGenerator;

public class CreateGameController {

    public TextField nicknameField;
    public TextField gameNameField;

    public ComboBox<String> fieldSizeCombo;
    public ComboBox<String> foodCountCombo;
    public ComboBox<String> stepDelayCombo;

    public Button btnStartGame;
    public Button btnBack;

    public void initialize() {
        btnBack.setOnAction(event -> backToMenu());
        btnStartGame.setOnAction(event -> createGame());
    }

    private void backToMenu() {
        SceneManager.swipeTo("mainMenu");
    }

    private void createGame() {
        String nickname = nicknameField.getText();
        if (nickname == null || nickname.isBlank()) nickname = "Player" + IdGenerator.newId();

        String gameName = gameNameField.getText();
        if (gameName == null || gameName.isBlank()) gameName = "New Game";

        String size = fieldSizeCombo.getValue();
        int width = 20;
        int height = 20;

        if (size != null && size.contains("x")) {
            String[] parts = size.split("x");
            width = Integer.parseInt(parts[0]);
            height = Integer.parseInt(parts[1]);
        }

        int foodCount = foodCountCombo.getValue() != null
                ? Integer.parseInt(foodCountCombo.getValue())
                : 3;

        int stateDelay = stepDelayCombo.getValue() != null
                ? Integer.parseInt(stepDelayCombo.getValue())
                : 500;

        MainController.getInstance().createGame(
                gameName,
                width,
                height,
                foodCount,
                stateDelay
        );

        MainController.getInstance().selfJoinGame(gameName, nickname ,width, height, stateDelay, foodCount);
        SceneManager.swipeTo("gameField");
    }
}
