package ru.snake.gui.guicontrollers;

import javafx.fxml.FXML;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import me.ippolitov.fit.snakes.SnakesProto;
import ru.snake.controller.MainController;
import ru.snake.controller.server.Client;
import ru.snake.gui.components.ResizableCanvas;
import ru.snake.gui.components.TimeoutPopup;
import ru.snake.model.Player;
import ru.snake.model.entities.Food;
import ru.snake.model.entities.SnakeHead;
import ru.snake.model.entities.SnakeSegment;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class GameFieldController {

    public Button exitButton;
    @FXML
    private ResizableCanvas gameCanvas;

    private double cellSize;
    private double offsetX;
    private double offsetY;

    @FXML
    private VBox leaderboardBox;


    public void updateLeaderboard(List<Player> players) {
        leaderboardBox.getChildren().clear();
        players.sort((a, b) -> Integer.compare(b.getScore(), a.getScore()));
        int maxVisible = 4;
        for (int i = 0; i < Math.min(maxVisible, players.size()); i++) {
            Player player = players.get(i);
            double alpha = 1.0 - 0.2 * i;
            Text t = new Text(player.getName() + ": " + player.getScore());
            if (player.getSnakeHead()!=null&&player.getSnakeHead().getState()==SnakesProto.GameState.Snake.SnakeState.ZOMBIE) {
                t = new Text( "ZOMBIE: " + player.getScore());
            }
            Color color = Color.web("#00fff7").deriveColor(0, 1, 1, alpha);
            t.setFill(color);
            t.setStyle("-fx-font-family: 'Rajdhani'; -fx-font-size: 16; -fx-font-weight: bold;");
            leaderboardBox.getChildren().add(t);
        }
    }

    private String getColorForPlayer(String name) {
        int hash = Math.abs(name.hashCode());
        float hue = (hash % 360);
        float saturation = 0.7f;
        float brightness = 0.9f;

        Color color = Color.hsb(hue, saturation, brightness);
        return "rgba(" +
                (int)(color.getRed() * 255) + "," +
                (int)(color.getGreen() * 255) + "," +
                (int)(color.getBlue() * 255) + ",1.0)";
    }


    @FXML
    public void initialize() {
        gameCanvas.setMouseTransparent(true);
        setupControls();
        exitButton.setOnAction(event -> backToMenu());
    }

    private void backToMenu() {
        MainController.getInstance().exitGame();
    }

    private static final Color[] PLAYER_COLORS = {
            Color.web("#e6194b"),
            Color.web("#3cb44b"),
            Color.web("#ffe119"),
            Color.web("#4363d8"),
            Color.web("#f58231"),
            Color.web("#911eb4"),
            Color.web("#46f0f0"),
            Color.web("#f032e6"),
            Color.web("#bcf60c"),
            Color.web("#fabebe"),
            Color.web("#008080"),
            Color.web("#e6beff"),
            Color.web("#9a6324"),
            Color.web("#fffac8"),
            Color.web("#800000"),
            Color.web("#aaffc3"),
            Color.web("#808000"),
            Color.web("#ffd8b1"),
            Color.web("#000075"),
            Color.web("#808080")
    };

    private Color getColorForPlayerId(long playerId) {
        long index = Math.abs(playerId) % PLAYER_COLORS.length;
        return PLAYER_COLORS[(int) index];
    }


    private Color lighten(Color color, double factor) {
        return new Color(
                Math.min(color.getRed() + factor, 1.0),
                Math.min(color.getGreen() + factor, 1.0),
                Math.min(color.getBlue() + factor, 1.0),
                1.0
        );
    }

    public void setupListeners(int width, int height) {
        gameCanvas.widthProperty().addListener((obs, oldVal, newVal) -> drawField(width, height));
        gameCanvas.heightProperty().addListener((obs, oldVal, newVal) -> drawField(width, height));
    }


    private void setupControls() {
        gameCanvas.setFocusTraversable(true);

        gameCanvas.setOnKeyPressed(event -> {
            KeyCode code = event.getCode();

            switch (code) {
                case W -> moveUp();
                case A -> moveLeft();
                case S -> moveDown();
                case D -> moveRight();
            }
        });
    }

    private void moveUp() {
        MainController.getInstance().moveUp();
    }

    private void moveDown() {
        MainController.getInstance().moveDown();
    }

    private void moveLeft() {
        MainController.getInstance().moveLeft();
    }

    private void moveRight() {
        MainController.getInstance().moveRight();
    }

    public void drawField(int width, int height) {
        GraphicsContext gc = gameCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, gameCanvas.getWidth(), gameCanvas.getHeight());

        double cellWidth = gameCanvas.getWidth() / width;
        double cellHeight = gameCanvas.getHeight() / height;
        cellSize = Math.min(cellWidth, cellHeight);

        offsetX = (gameCanvas.getWidth() - cellSize * width) / 2;
        offsetY = (gameCanvas.getHeight() - cellSize * height) / 2;

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                Color color = Color.DARKSLATEBLUE;

                gc.setFill(color);
                gc.fillRect(offsetX + x * cellSize, offsetY + y * cellSize, cellSize, cellSize);

                gc.setStroke(Color.BLACK);
                gc.strokeRect(offsetX + x * cellSize, offsetY + y * cellSize, cellSize, cellSize);
            }
        }
    }


    private void drawHead(int x, int y, int height, Color color) {
        GraphicsContext gc = gameCanvas.getGraphicsContext2D();

        gc.setFill(color);
        gc.fillOval(
                offsetX + x * cellSize,
                offsetY + (height - 1 - y) * cellSize,
                cellSize,
                cellSize
        );
    }

    private void drawTail(int x, int y, int height, Color color) {
        GraphicsContext gc = gameCanvas.getGraphicsContext2D();

        gc.setFill(color);
        gc.fillRect(
                offsetX + x * cellSize,
                offsetY + (height - 1 - y) * cellSize,
                cellSize,
                cellSize
        );
    }

    private void drawFood(int x, int y, int height) {
        //System.out.println("FOOD: " + x + " " + y + " " + height);

        GraphicsContext gc = gameCanvas.getGraphicsContext2D();

        gc.setFill(Color.RED);
        gc.fillRect(
                offsetX + x * cellSize,
                offsetY + (height - 1 - y) * cellSize,
                cellSize,
                cellSize
        );
    }


    public void clear(int width, int height) {
        GraphicsContext gc = gameCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, gameCanvas.getWidth(), gameCanvas.getHeight());
        drawField(width, height);
    }

    public void updateState(List<Player> players, List<Client> clientList, List<Food> foodList, int width, int height) {

        clear(width, height);

        List<SnakeHead> snakes = new ArrayList<>();


        for (Player player : players) {
            if (player.getSnakeHead()!=null) {
                snakes.add(player.getSnakeHead());
            }
        }

        for (SnakeHead snakeHead : snakes) {
            Color base = getColorForPlayerId(snakeHead.getPlayerId());
            Color head = lighten(base, 0.25);

            drawHead(snakeHead.getX(), snakeHead.getY(), height, head);

            SnakeSegment tail = snakeHead.getNextTail();
            while (tail != null) {
                drawTail(tail.getX(), tail.getY(), height, base);
                tail = tail.getNextTail();
            }
        }


        for (Food food : foodList) {
            drawFood(food.getX(), food.getY(), height);
        }

        List<Player> leaderboardPlayers = new ArrayList<>();

        for (Player player : players) {
            if (player.getSnakeHead()!=null) {
                leaderboardPlayers.add(player);
            }
        }

        updateLeaderboard(leaderboardPlayers);
    }

    public void exitGame(int width, int height) {
        clear(width, height);
    }

    public void exitGameOnTimeout(int width, int height) {
        clear(width, height);
        TimeoutPopup.show();
    }
}
