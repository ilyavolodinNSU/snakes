package ru.snake.gui.guicontrollers;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import ru.snake.controller.MainController;
import ru.snake.gui.SceneManager;
import ru.snake.model.JoinableGame;
import ru.snake.model.generator.IdGenerator;

import java.util.List;
import java.util.Objects;

public class JoinGameController {
    public VBox gamesList;
    public Button btnBack;
    public TextField nicknameField;
    public CheckBox watchCheckBox;


    public void initialize() {
        btnBack.setOnAction(event -> backToMenu());
    }

    public void backToMenu() {
        MainController.getInstance().stopSearchGames();
        SceneManager.swipeTo("mainMenu");
    }

    public void setGames(List<JoinableGame> games) {
        gamesList.getChildren().clear();

        for (JoinableGame game : games) {
            HBox gameItem = createGameItem(game);
            gamesList.getChildren().add(gameItem);
        }
    }



    private HBox createGameItem(JoinableGame game) {
        HBox gameItem = new HBox();
        gameItem.setSpacing(10);
        gameItem.setPadding(new Insets(10, 16, 10, 16));
        gameItem.setAlignment(Pos.CENTER_LEFT);

        gameItem.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-border-color: #a200ff;" +
                        "-fx-border-radius: 15;" +
                        "-fx-background-radius: 15;" +
                        "-fx-cursor: hand;"
        );

        VBox leftBox = new VBox();
        leftBox.setSpacing(5);

        Label gameNameLabel = new Label(game.getName());
        gameNameLabel.setStyle("-fx-text-fill: #00fff7; -fx-font-family: 'Rajdhani'; -fx-font-size: 20px; -fx-font-weight: bold;");

        Label infoLabel = new Label(
                "Еда: " + game.getFoodStatic() + " | " +
                        "Поле: " + game.getWidth() + "x" + game.getHeight() + " | " +
                        "Тик: " + game.getStateDelay() + " мс"
        );
        infoLabel.setStyle("-fx-text-fill: #a200ff; -fx-font-family: 'Rajdhani'; -fx-font-size: 14px;");

        leftBox.getChildren().addAll(gameNameLabel, infoLabel);

        VBox rightBox = new VBox();
        rightBox.setAlignment(Pos.CENTER_RIGHT);

        Label playersLabel = new Label(game.getCountOfPlayers() + " игроков");
        playersLabel.setStyle("-fx-text-fill: #6000ff; -fx-font-family: 'Rajdhani'; -fx-font-size: 16px; -fx-font-weight: bold;");

        rightBox.getChildren().add(playersLabel);

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        gameItem.getChildren().addAll(leftBox, spacer, rightBox);

        gameItem.setOnMouseEntered(e -> gameItem.setStyle(
                "-fx-background-color: rgba(255, 255, 255, 0.05);" +
                        "-fx-border-color: #a200ff;" +
                        "-fx-border-radius: 15;" +
                        "-fx-background-radius: 15;" +
                        "-fx-cursor: hand;" +
                        "-fx-effect: dropshadow(gaussian, #a200ff, 15, 0.6, 0, 0);"
        ));
        gameItem.setOnMouseExited(e -> gameItem.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-border-color: #a200ff;" +
                        "-fx-border-radius: 15;" +
                        "-fx-background-radius: 15;" +
                        "-fx-cursor: hand;"
        ));

        String nickname = Objects.equals(nicknameField.getText(), "") ? "Player" + IdGenerator.newId() : nicknameField.getText();

        gameItem.setOnMousePressed(e -> {
            gameItem.setOpacity(0.7);
            joinGame(game.getId(), nickname);
        });
        gameItem.setOnMouseReleased(e -> gameItem.setOpacity(1.0));
        gameItem.setOnMouseClicked(e -> System.out.println("Вы выбрали игру: " + game.getName()));

        return gameItem;
    }



    public void joinGame(long id, String playerName) {
        SceneManager.swipeTo("gameField");
        MainController.getInstance().joinGame(id, playerName, watchCheckBox.isSelected());
    }
}
