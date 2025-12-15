package ru.snake.gui.components;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import ru.snake.gui.SceneManager;

import java.util.Objects;

public class TimeoutPopup {

    private static final FXMLLoader loader = new FXMLLoader(
            TimeoutPopup.class.getResource("/ru/snake/gui/components/timeout-popup.fxml")
    );

    public static void show() {
        try {
            Parent root = loader.load(); // создаётся НОВЫЙ root каждый раз
            root.getStylesheets().add(Objects.requireNonNull(SceneManager.class.getResource("/styles/menu.css")).toExternalForm());
            loader.setRoot(null);
            loader.setController(null);

            Stage stage = new Stage();
            stage.initStyle(StageStyle.TRANSPARENT);
            stage.initModality(Modality.APPLICATION_MODAL);

            Scene scene = new Scene(root);
            scene.setFill(Color.TRANSPARENT);

            stage.setScene(scene);
            stage.showAndWait();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
