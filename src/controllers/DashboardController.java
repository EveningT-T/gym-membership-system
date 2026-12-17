package controllers;

import java.io.IOException;
import java.net.URL;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import services.AppSettings;
import services.ThemeManager;

public class DashboardController {

    @FXML
    private StackPane contentArea;

    @FXML
    private Button dashboardBtn;

    @FXML
    private Button membersBtn;

    @FXML
    private Button plansBtn;

    @FXML
    private Button paymentsBtn;

    @FXML
    private Button attendanceBtn;

    @FXML
    private Button reportsBtn;

    @FXML
    private Button settingsBtn;

    @FXML
    private Label gymNameLabel;

    private Button activeButton;

    @FXML
    public void initialize() {
        gymNameLabel.textProperty().bind(AppSettings.gymNameProperty());
        if (loadPage("home.fxml")) {
            setActiveButton(dashboardBtn);
        }
    }

    private boolean loadPage(String page) {
        try {
            URL pageUrl = getClass().getResource("/views/" + page);
            if (pageUrl == null) {
                throw new IllegalArgumentException("View not found: /views/" + page);
            }
            FXMLLoader loader = new FXMLLoader(pageUrl);
            Parent root = loader.load();
            contentArea.getChildren().setAll(root);
            return true;
        } catch (IOException | RuntimeException exception) {
            System.err.println("Error loading /views/" + page);
            exception.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Page Could Not Be Loaded");
            alert.setHeaderText("Unable to open " + page);
            alert.setContentText(exception.getMessage() == null
                    ? "Check the application output for details."
                    : exception.getMessage());
            alert.showAndWait();
            return false;
        }
    }

    private void setActiveButton(Button button) {

        if (activeButton != null) {
            activeButton.getStyleClass().remove("active");
        }

        button.getStyleClass().add("active");

        activeButton = button;
    }

    @FXML
    private void showDashboard() {
        if (loadPage("home.fxml")) {
            setActiveButton(dashboardBtn);
        }
    }

    @FXML
    private void showMembers() {
        if (loadPage("members.fxml")) {
            setActiveButton(membersBtn);
        }
    }

    @FXML
    private void showPlans() {
        if (loadPage("plans.fxml")) {
            setActiveButton(plansBtn);
        }
    }

    @FXML
    private void showPayments() {
        if (loadPage("payments.fxml")) {
            setActiveButton(paymentsBtn);
        }
    }

    @FXML
    private void showAttendance() {
        if (loadPage("attendance.fxml")) {
            setActiveButton(attendanceBtn);
        }
    }

    @FXML
    private void showReports() {
        if (loadPage("reports.fxml")) {
            setActiveButton(reportsBtn);
        }
    }

    @FXML
    private void showSettings() {
        if (loadPage("settings.fxml")) {
            setActiveButton(settingsBtn);
        }
    }

    @FXML
    private void logout() {
        try {
            Parent root = FXMLLoader.load(
                    getClass().getResource("/views/login.fxml")
            );
            Stage stage = (Stage) contentArea.getScene().getWindow();
            Scene scene = new Scene(root, 800, 600);
            ThemeManager.apply(scene, AppSettings.getTheme());
            stage.setMaximized(false);
            stage.setScene(scene);
            stage.setTitle("GYM TRACK");
            stage.setResizable(false);
            stage.setWidth(800);
            stage.setHeight(600);
            stage.centerOnScreen();
        } catch (IOException exception) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Logout");
            alert.setHeaderText("Unable to return to the sign-in screen");
            alert.setContentText(exception.getMessage());
            alert.showAndWait();
        }
    }
}