package ru.snake.gui;

import javafx.animation.TranslateTransition;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class SceneManager {

    private static StackPane rootContainer;
    private static final Map<String, Parent> scenes = new HashMap<>();
    private static final Map<String, Object> controllers = new HashMap<>(); // <-- для контроллеров
    private static Parent currentScene;
    private static final String CSS_PATH = "/styles/menu.css";
    private static boolean initialized = false;

    // Инициализация Stage и rootContainer — вызывается один раз в MainApp
    public static void init(Stage stage) {
        if (initialized) return;

        rootContainer = new StackPane();
        Scene scene = new Scene(rootContainer, 800, 600);
        stage.setScene(scene);
        stage.show();

        initialized = true;
    }

    /**
     * Загружаем FXML, сохраняем сцену и контроллер.
     * @param name имя сцены
     * @param fxmlPath путь к FXML
     */
    public static void loadScene(String name, String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(SceneManager.class.getResource(fxmlPath)));
            Parent sceneRoot = loader.load();
            Object controller = loader.getController(); // получаем контроллер

            // Подключаем CSS
            sceneRoot.getStylesheets().add(Objects.requireNonNull(SceneManager.class.getResource(CSS_PATH)).toExternalForm());

            scenes.put(name, sceneRoot);
            controllers.put(name, controller); // сохраняем контроллер
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Получить контроллер по имени сцены
    public static <T> T getController(String name, Class<T> clazz) {
        Object controller = controllers.get(name);
        if (controller == null) {
            System.err.println("Controller for scene " + name + " not found!");
            return null;
        }
        return clazz.cast(controller);
    }

    // Мгновенно показать сцену
    public static void showSceneInstant(String name) {
        Parent scene = scenes.get(name);
        if (scene != null && rootContainer != null) {
            rootContainer.getChildren().clear();
            rootContainer.getChildren().add(scene);
            currentScene = scene;
        } else {
            System.err.println("Scene " + name + " not found or SceneManager not initialized!");
        }
    }

    public static void swipeTo(String name) {
        if (rootContainer == null) {
            System.err.println("SceneManager not initialized!");
            return;
        }

        Parent newScene = scenes.get(name);
        if (newScene == null) {
            System.err.println("Scene " + name + " not found!");
            return;
        }

        rootContainer.getChildren().add(newScene);

        if (currentScene != null) {
            Parent oldScene = currentScene;

            TranslateTransition ttCurrent = new TranslateTransition(Duration.millis(400), oldScene);
            ttCurrent.setToX(-rootContainer.getWidth());

            newScene.setTranslateX(rootContainer.getWidth());
            TranslateTransition ttNew = new TranslateTransition(Duration.millis(400), newScene);
            ttNew.setToX(0);

            ttCurrent.play();
            ttNew.play();

            ttCurrent.setOnFinished(e -> rootContainer.getChildren().remove(oldScene));
        }

        currentScene = newScene;
    }

}
