package ru.snake.gui.guicontrollers;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;

public class TimeoutPopupController {


    @FXML
    private Button okButton;

    @FXML
    public void initialize() {
        okButton.setOnAction(e -> close());
    }

    public void close() {
        Stage stage = (Stage) okButton.getScene().getWindow();
        stage.close();
    }
}
