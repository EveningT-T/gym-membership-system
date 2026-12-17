package services;

import java.util.Map;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public final class AppSettings {

    private static final StringProperty gymName =
            new SimpleStringProperty("GYM TRACKER");
    private static final StringProperty contact = new SimpleStringProperty("");
    private static final StringProperty email = new SimpleStringProperty("");
    private static final IntegerProperty warningDays = new SimpleIntegerProperty(7);
    private static final StringProperty theme = new SimpleStringProperty("Light");

    private AppSettings() {
    }

    public static String getGymName() {
        return gymName.get();
    }

    public static StringProperty gymNameProperty() {
        return gymName;
    }

    public static void setGymName(String name) {
        save(name, getContact(), getEmail(), getWarningDays(), getTheme());
    }

    public static String getContact() {
        return contact.get();
    }

    public static void setContact(String value) {
        save(getGymName(), value, getEmail(), getWarningDays(), getTheme());
    }

    public static String getEmail() {
        return email.get();
    }

    public static void setEmail(String value) {
        save(getGymName(), getContact(), value, getWarningDays(), getTheme());
    }

    public static int getWarningDays() {
        return warningDays.get();
    }

    public static IntegerProperty warningDaysProperty() {
        return warningDays;
    }

    public static void setWarningDays(int days) {
        save(getGymName(), getContact(), getEmail(), days, getTheme());
    }

    public static String getTheme() {
        return theme.get();
    }

    public static void setTheme(String value) {
        save(getGymName(), getContact(), getEmail(), getWarningDays(), value);
    }

    public static void load() {
        gymName.set(AccessDatabase.getSetting("gymName", "GYM TRACKER"));
        contact.set(AccessDatabase.getSetting("contact", ""));
        email.set(AccessDatabase.getSetting("email", ""));
        warningDays.set(Integer.parseInt(
                AccessDatabase.getSetting("warningDays", "7")
        ));
        theme.set(AccessDatabase.getSetting("theme", "Light"));
    }

    public static void save(String name, String contactNumber, String emailAddress,
                             int days, String selectedTheme) {
        if (days < 1) {
            throw new IllegalArgumentException("Warning days must be at least 1.");
        }

        AccessDatabase.putSettings(Map.of(
                "gymName", name,
                "contact", contactNumber,
                "email", emailAddress,
                "warningDays", Integer.toString(days),
                "theme", selectedTheme
        ));
        gymName.set(name);
        contact.set(contactNumber);
        email.set(emailAddress);
        warningDays.set(days);
        theme.set(selectedTheme);
    }

    public static void reset() {
        AccessDatabase.clearSettings();
        gymName.set("GYM TRACKER");
        contact.set("");
        email.set("");
        warningDays.set(7);
        theme.set("Light");
    }
}
