package controllers;

import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import services.AccessDatabase;
import services.AppSettings;
import services.DatabaseException;
import services.GymData;
import services.ThemeManager;

public class LoginController {

    private static final Pattern USERNAME_PATTERN =
            Pattern.compile("^[a-zA-Z0-9._-]{3,64}$");
    private static final int MIN_PASSWORD_LENGTH = 10;

    @FXML
    private Label subtitleLabel;

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private VBox confirmationContainer;

    @FXML
    private PasswordField confirmationField;

    @FXML
    private Label statusLabel;

    @FXML
    private Button submitButton;

    private boolean creatingAdministrator;

    @FXML
    public void initialize() {
        try {
            AccessDatabase.initialize();
            AppSettings.load();
            setCreatingAdministrator(!AccessDatabase.hasAccounts());
            usernameField.sceneProperty().addListener(
                    (observable, previousScene, scene) -> {
                        if (scene != null) {
                            ThemeManager.apply(scene, AppSettings.getTheme());
                        }
                    }
            );
        } catch (DatabaseException exception) {
            statusLabel.setText("The database could not be opened: "
                    + exception.getMessage());
            submitButton.setDisable(true);
        }
    }

    @FXML
    private void submit() {
        String username = usernameField.getText().trim();
        char[] password = passwordField.getText().toCharArray();
        char[] confirmation = confirmationField.getText().toCharArray();

        try {
            if (!USERNAME_PATTERN.matcher(username).matches()) {
                statusLabel.setText(
                        "Username must be 3-64 characters using letters, numbers, '.', '_' or '-'."
                );
                return;
            }

            if (creatingAdministrator) {
                createAdministrator(username, password, confirmation);
            } else {
                signIn(username, password);
            }
        } catch (DatabaseException | IllegalArgumentException exception) {
            statusLabel.setText(exception.getMessage());
        } finally {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmation, '\0');
            passwordField.clear();
            confirmationField.clear();
        }
    }

    private void createAdministrator(String username, char[] password,
                                     char[] confirmation) {
        if (password.length < MIN_PASSWORD_LENGTH) {
            statusLabel.setText("Use a password with at least 10 characters.");
            return;
        }
        if (!Arrays.equals(password, confirmation)) {
            statusLabel.setText("The passwords do not match.");
            return;
        }

        AccessDatabase.createInitialAdmin(username, password);
        usernameField.setText(username.toLowerCase(Locale.ROOT));
        setCreatingAdministrator(false);
        statusLabel.setText("Administrator created. Sign in to continue.");
        passwordField.requestFocus();
    }

    private void signIn(String username, char[] password) {
        if (password.length == 0) {
            statusLabel.setText("Enter your password.");
            return;
        }
        if (!AccessDatabase.authenticate(username, password)) {
            statusLabel.setText("Invalid username or password.");
            return;
        }

        GymData.loadFromDatabase();
        AppSettings.load();

        try {
            Parent root = FXMLLoader.load(
                    getClass().getResource("/views/loading.fxml")
            );
            Stage stage = (Stage) submitButton.getScene().getWindow();
            Scene scene = new Scene(root, 700, 400);
            ThemeManager.apply(scene, AppSettings.getTheme());
            stage.setScene(scene);
            stage.setTitle("GYM TRACK");
            stage.setResizable(false);
            stage.setMaximized(false);
            stage.centerOnScreen();
        } catch (Exception exception) {
            throw new DatabaseException(
                    "Could not open the application after sign-in.", exception
            );
        }
    }

    private void setCreatingAdministrator(boolean creating) {
        creatingAdministrator = creating;
        confirmationContainer.setVisible(creating);
        confirmationContainer.setManaged(creating);
        submitButton.setText(creating ? "Create Administrator" : "Sign In");
        subtitleLabel.setText(creating
                ? "Create the first administrator account"
                : "Sign in to continue");
    }
}
