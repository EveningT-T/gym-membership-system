package services;

import java.util.Objects;

import javafx.collections.ObservableList;
import javafx.scene.Parent;
import javafx.scene.Scene;

public final class ThemeManager {

    private static final String DARK_THEME_CLASS = "dark-theme";
    private static final String LIGHT_THEME_CLASS = "light-theme";
    private static final String BASE_STYLESHEET = Objects.requireNonNull(
            ThemeManager.class.getResource("/styles/style.css"),
            "Application stylesheet is missing."
    ).toExternalForm();
    private static final String DARK_STYLESHEET = Objects.requireNonNull(
            ThemeManager.class.getResource("/styles/dark.css"),
            "Dark theme stylesheet is missing."
    ).toExternalForm();

    private ThemeManager() {
    }

    public static void apply(Scene scene, String theme) {
        updateTheme(scene.getRoot(), scene.getStylesheets(), theme);
    }

    public static void apply(Parent root, String theme) {
        if (!root.getStylesheets().contains(BASE_STYLESHEET)) {
            root.getStylesheets().add(BASE_STYLESHEET);
        }
        updateTheme(root, root.getStylesheets(), theme);
    }

    private static void updateTheme(Parent root,
                                   ObservableList<String> stylesheets,
                                   String theme) {
        root.getStyleClass().remove(DARK_THEME_CLASS);
        root.getStyleClass().remove(LIGHT_THEME_CLASS);
        stylesheets.remove(DARK_STYLESHEET);

        if ("Dark".equalsIgnoreCase(theme)) {
            root.getStyleClass().add(DARK_THEME_CLASS);
            stylesheets.add(DARK_STYLESHEET);
        } else {
            root.getStyleClass().add(LIGHT_THEME_CLASS);
        }
    }
}
