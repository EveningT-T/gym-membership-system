package controllers;

import java.util.regex.Pattern;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;

import services.AppSettings;
import services.DatabaseException;
import services.ThemeManager;

public class SettingsController {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    @FXML
    private TextField gymNameField;

    @FXML
    private TextField contactField;

    @FXML
    private TextField emailField;

    @FXML
    private Spinner<Integer> warningDaysSpinner;

    @FXML
    private ComboBox<String> themeBox;

    @FXML
    public void initialize() {
        warningDaysSpinner.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(
                        1,
                        365,
                        Math.max(1, Math.min(365, AppSettings.getWarningDays()))
                )
        );
        themeBox.getItems().setAll("Light", "Dark");
        loadSettings();
    }

    @FXML
    private void saveSettings() {
        String gymName = gymNameField.getText().trim();
        String email = emailField.getText().trim();
        int warningDays;
        try {
            warningDays = Integer.parseInt(
                    warningDaysSpinner.getEditor().getText().trim()
            );
        } catch (NumberFormatException exception) {
            showAlert(Alert.AlertType.WARNING,
                    "Expiration warning days must be a whole number between 1 and 365.");
            return;
        }

        if (gymName.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Gym name is required.");
            return;
        }
        if (!email.isEmpty() && !EMAIL_PATTERN.matcher(email).matches()) {
            showAlert(Alert.AlertType.WARNING, "Enter a valid email address.");
            return;
        }
        if (warningDays < 1 || warningDays > 365) {
            showAlert(Alert.AlertType.WARNING,
                    "Expiration warning days must be between 1 and 365.");
            return;
        }
        warningDaysSpinner.getValueFactory().setValue(warningDays);
        if (themeBox.getValue() == null) {
            showAlert(Alert.AlertType.WARNING, "Select an application theme.");
            return;
        }

        try {
            AppSettings.save(gymName, contactField.getText(), email,
                    warningDays, themeBox.getValue());
            ThemeManager.apply(gymNameField.getScene(), AppSettings.getTheme());
            showAlert(Alert.AlertType.INFORMATION, "Settings saved.");
        } catch (DatabaseException | IllegalArgumentException exception) {
            showAlert(Alert.AlertType.ERROR,
                    "Settings could not be saved: " + exception.getMessage());
        }
    }

    @FXML
    private void restoreDefaults() {
        try {
            AppSettings.reset();
            loadSettings();
            ThemeManager.apply(gymNameField.getScene(), AppSettings.getTheme());
            showAlert(Alert.AlertType.INFORMATION, "Settings restored to defaults.");
        } catch (DatabaseException exception) {
            showAlert(Alert.AlertType.ERROR,
                    "Defaults could not be restored: " + exception.getMessage());
        }
    }

    private void loadSettings() {
        gymNameField.setText(AppSettings.getGymName());
        contactField.setText(AppSettings.getContact());
        emailField.setText(AppSettings.getEmail());
        warningDaysSpinner.getValueFactory().setValue(
                Math.max(1, Math.min(365, AppSettings.getWarningDays()))
        );
        themeBox.setValue(AppSettings.getTheme());
    }

    private void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type);
        alert.setTitle("Settings");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
