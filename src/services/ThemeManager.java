package services;

import java.util.Objects;

import javafx.scene.Scene;
import javafx.scene.Parent;

public final class ThemeManager {

    private static final String DARK_THEME_CLASS = "dark-theme";
    private static final String LIGHT_THEME_CLASS = "light-theme";
    private static final String DARK_STYLESHEET = Objects.requireNonNull(
            ThemeManager.class.getResource("/styles/dark.css"),
            "Dark theme stylesheet is missing."
    ).toExternalForm();

    private ThemeManager() {
    }

    public static void apply(Scene scene, String theme) {
        Parent root = scene.getRoot();
        root.getStyleClass().remove(DARK_THEME_CLASS);
        root.getStyleClass().remove(LIGHT_THEME_CLASS);
        scene.getStylesheets().remove(DARK_STYLESHEET);

        if ("Dark".equalsIgnoreCase(theme)) {
            root.getStyleClass().add(DARK_THEME_CLASS);
            scene.getStylesheets().add(DARK_STYLESHEET);
        } else {
            root.getStyleClass().add(LIGHT_THEME_CLASS);
        }
    }
}
