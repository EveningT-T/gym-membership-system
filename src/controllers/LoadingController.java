package controllers;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.stage.Stage;
import javafx.util.Duration;
import services.AppSettings;
import services.ThemeManager;

public class LoadingController {

    @FXML
    private ProgressBar progressBar;

    @FXML
    private Label percentageLabel;

    @FXML
    public void initialize() {

        Timeline timeline = new Timeline();

        for (int i = 0; i <= 100; i++) {
            final int progress = i;

            KeyFrame frame = new KeyFrame(
                Duration.millis(i * 30),
                event -> {
                    progressBar.setProgress(progress / 100.0);
                    percentageLabel.setText(progress + "%");

                    if (progress == 100) {
                        openDashboard();
                    }
                }
            );

            timeline.getKeyFrames().add(frame);
        }

        timeline.play();
    }

    private void openDashboard() {
        try {
            var dashboardResource = getClass().getResource("/views/dashboard.fxml");
            if (dashboardResource == null) {
                percentageLabel.setText("Dashboard view not found");
                return;
            }

            Parent root = FXMLLoader.load(
                dashboardResource
            );

            Stage stage = (Stage) progressBar.getScene().getWindow();

            Scene scene = new Scene(root, 1100, 700);
            ThemeManager.apply(scene, AppSettings.getTheme());
            stage.setScene(scene);
            stage.setTitle("GYM TRACK");
            stage.setResizable(true);
            stage.sizeToScene();
            stage.centerOnScreen();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}