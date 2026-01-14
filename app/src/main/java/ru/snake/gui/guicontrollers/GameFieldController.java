package ru.snake.gui.guicontrollers;

import javafx.fxml.FXML;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GameFieldController {

    public Button exitButton;
    @FXML
    private ResizableCanvas gameCanvas;

    private double cellSize;
    private double offsetX;
    private double offsetY;
    
    private long selfId = -1; // ID текущего игрока
    private Map<Long, SnakesProto.NodeRole> playerRoles = new HashMap<>();

    @FXML
    private VBox leaderboardBox;


    public void updateLeaderboard(List<Player> players) {
        leaderboardBox.getChildren().clear();
        players.sort((a, b) -> Integer.compare(b.getScore(), a.getScore()));
        int maxVisible = 4;
        for (int i = 0; i < Math.min(maxVisible, players.size()); i++) {
            Player player = players.get(i);
            
            // Определяем отображаемое имя с ролью
            String displayName = player.getName() != null ? player.getName() : "Игрок " + player.getId();
            SnakesProto.NodeRole role = playerRoles.get(player.getId());
            if (role != null) {
                String roleName = getRoleName(role);
                displayName += " (" + roleName + ")";
            }
            
            // Создаем текст
            Text t = new Text();
            
            // Устанавливаем цвет текста в зависимости от ID игрока
            Color color = getColorForPlayerId(player.getId());
            
            // Проверяем, зомби ли игрок
            boolean isZombie = player.getSnakeHead() != null && 
                               player.getSnakeHead().getState() == SnakesProto.GameState.Snake.SnakeState.ZOMBIE;
            
            // Если это текущий игрок
            if (player.getId() == selfId) {
                // Имя в ВЕРХНЕМ РЕГИСТРЕ и жирный шрифт
                displayName = displayName.toUpperCase();
                
                if (isZombie) {
                    t.setText("ZOMBIE");
                } else {
                    t.setText(displayName + ": " + player.getScore());
                }
                
                // Крупный шрифт и белый цвет для текущего игрока
                t.setFont(Font.font("Rajdhani", 20));
                t.setFill(Color.WHITE);
                t.setStyle("-fx-font-weight: bold; -fx-effect: dropshadow(gaussian, #a200ff, 5, 0.5, 0, 0);");
            } else {
                // Обычные игроки
                if (isZombie) {
                    t.setText("ZOMBIE");
                    color = Color.GRAY; // Серый цвет для зомби
                } else {
                    t.setText(displayName + ": " + player.getScore());
                }
                
                t.setFont(Font.font("Rajdhani", 16));
                t.setFill(color);
                t.setStyle("-fx-font-weight: bold;");
            }
            
            leaderboardBox.getChildren().add(t);
        }
    }
    
    private String getRoleName(SnakesProto.NodeRole role) {
        switch (role) {
            case NORMAL: return "Игрок";
            case MASTER: return "Ведущий";
            case DEPUTY: return "Заместитель";
            case VIEWER: return "Наблюдатель";
            default: return "Неизвестно";
        }
    }
    
    private String toRgbString(Color color) {
        return String.format("#%02X%02X%02X", 
            (int)(color.getRed() * 255),
            (int)(color.getGreen() * 255),
            (int)(color.getBlue() * 255));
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
            Color.web("#e6194b"), // красный
            Color.web("#3cb44b"), // зеленый
            Color.web("#ffe119"), // желтый
            Color.web("#4363d8"), // синий
            Color.web("#f58231"), // оранжевый
            Color.web("#911eb4"), // фиолетовый
            Color.web("#46f0f0"), // бирюзовый
            Color.web("#f032e6"), // розовый
            Color.web("#bcf60c"), // лаймовый
            Color.web("#fabebe"), // светло-розовый
            Color.web("#008080"), // темно-бирюзовый
            Color.web("#e6beff"), // лавандовый
            Color.web("#9a6324"), // коричневый
            Color.web("#fffac8"), // светло-желтый
            Color.web("#800000"), // темно-красный
            Color.web("#aaffc3"), // светло-зеленый
            Color.web("#808000"), // оливковый
            Color.web("#ffd8b1"), // светло-оранжевый
            Color.web("#000075"), // темно-синий
            Color.web("#808080")  // серый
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


    private void drawHead(int x, int y, int height, Color color, boolean isCurrentPlayer) {
        GraphicsContext gc = gameCanvas.getGraphicsContext2D();
        
        double drawX = offsetX + x * cellSize;
        double drawY = offsetY + (height - 1 - y) * cellSize;

        // Рисуем голову
        gc.setFill(color);
        gc.fillOval(drawX, drawY, cellSize, cellSize);
        
        // Если это текущий игрок, добавляем крест на голову
        if (isCurrentPlayer) {
            gc.setStroke(Color.WHITE);
            gc.setLineWidth(2);
            
            // Вертикальная линия креста
            gc.strokeLine(drawX + cellSize/2, drawY + 2, drawX + cellSize/2, drawY + cellSize - 2);
            // Горизонтальная линия креста
            gc.strokeLine(drawX + 2, drawY + cellSize/2, drawX + cellSize - 2, drawY + cellSize/2);
        }
    }

    private void drawTail(int x, int y, int height, Color color, boolean isCurrentPlayer) {
        GraphicsContext gc = gameCanvas.getGraphicsContext2D();
        
        double drawX = offsetX + x * cellSize;
        double drawY = offsetY + (height - 1 - y) * cellSize;

        // Рисуем тело
        gc.setFill(color);
        gc.fillRect(drawX, drawY, cellSize, cellSize);
        
        // Если это текущий игрок, добавляем диагональные полосы
        if (isCurrentPlayer) {
            gc.setStroke(Color.WHITE);
            gc.setLineWidth(1);
            
            // Диагональная линия из левого верхнего в правый нижний угол
            gc.strokeLine(drawX + 2, drawY + 2, drawX + cellSize - 2, drawY + cellSize - 2);
            // Диагональная линия из правого верхнего в левый нижний угол
            gc.strokeLine(drawX + cellSize - 2, drawY + 2, drawX + 2, drawY + cellSize - 2);
        }
    }

    private void drawFood(int x, int y, int height) {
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
        // Получаем ID текущего игрока
        selfId = MainController.getInstance().getSelfId();
        
        // Для отладки
        System.out.println("Current selfId: " + selfId);
        
        // Заполняем маппинг ролей игроков
        playerRoles.clear();
        for (Client client : clientList) {
            playerRoles.put(client.getId(), client.getRole());
        }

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
            
            // Определяем, является ли эта змейка текущего игрока
            boolean isCurrentPlayer = (snakeHead.getPlayerId() == selfId);

            drawHead(snakeHead.getX(), snakeHead.getY(), height, head, isCurrentPlayer);

            SnakeSegment tail = snakeHead.getNextTail();
            while (tail != null) {
                drawTail(tail.getX(), tail.getY(), height, base, isCurrentPlayer);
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
        selfId = -1;
        playerRoles.clear();
    }

    public void exitGameOnTimeout(int width, int height) {
        clear(width, height);
        selfId = -1;
        playerRoles.clear();
        TimeoutPopup.show();
    }
}