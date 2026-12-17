import javafx.application.Application;
import javafx.scene.Scene;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.stage.Stage;
import services.AppSettings;
import services.ThemeManager;

public class App extends Application {
    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        Parent root = FXMLLoader.load(
            getClass().getResource("/views/login.fxml")
        );
        Scene scene = new Scene(root, 800, 600);
        ThemeManager.apply(scene, AppSettings.getTheme());

        primaryStage.setTitle("GYM TRACK");
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.centerOnScreen();
        primaryStage.show();
    }
}
