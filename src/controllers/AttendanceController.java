package controllers;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.util.StringConverter;

import models.Attendance;
import models.Member;
import services.AppSettings;
import services.GymData;
import services.ThemeManager;

public class AttendanceController {

    @FXML
    private TableView<Attendance> attendanceTable;

    @FXML
    private TableColumn<Attendance, String> idColumn;

    @FXML
    private TableColumn<Attendance, String> memberColumn;

    @FXML
    private TableColumn<Attendance, String> checkInColumn;

    @FXML
    private TableColumn<Attendance, String> checkOutColumn;

    @FXML
    private TableColumn<Attendance, String> statusColumn;

    @FXML
    private TextField searchField;

    @FXML
    private Label todayLabel;

    @FXML
    private Label insideLabel;

    private final DateTimeFormatter formatter =
            DateTimeFormatter.ofPattern("MM/dd/yyyy - hh:mm a", Locale.US);

    @FXML
    public void initialize() {
        idColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getId())
        );
        memberColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getMemberName())
        );
        checkInColumn.setCellValueFactory(data ->
                new SimpleStringProperty(format(data.getValue().getCheckIn()))
        );
        checkOutColumn.setCellValueFactory(data ->
                new SimpleStringProperty(format(data.getValue().getCheckOut()))
        );
        statusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getStatus())
        );

        FilteredList<Attendance> filteredAttendance =
                new FilteredList<>(GymData.attendance, record -> true);
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            String search = newValue == null
                    ? ""
                    : newValue.trim().toLowerCase(Locale.ROOT);

            filteredAttendance.setPredicate(record ->
                    search.isEmpty()
                            || record.getMemberName().toLowerCase(Locale.ROOT).contains(search)
                            || String.valueOf(record.getMemberId()).contains(search)
                            || String.valueOf(record.getId()).contains(search)
            );
        });

        attendanceTable.setItems(filteredAttendance);
        GymData.attendance.addListener(
                (ListChangeListener<Attendance>) change -> updateStatistics()
        );
        updateStatistics();
    }

    private String format(LocalDateTime value) {
        return value == null ? "-" : formatter.format(value);
    }

    private void updateStatistics() {
        long todayCount = GymData.attendance.stream()
                .filter(record -> record.getCheckIn().toLocalDate().equals(LocalDate.now()))
                .count();
        long insideCount = GymData.attendance.stream()
                .filter(record -> record.getCheckOut() == null)
                .count();

        todayLabel.setText(String.valueOf(todayCount));
        insideLabel.setText(String.valueOf(insideCount));
    }

    @FXML
    private void checkIn() {
        if (GymData.members.isEmpty()) {
            showAlert("No registered members found.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Member Check In");
        dialog.setHeaderText("Select a member");
        dialog.getDialogPane().getButtonTypes().addAll(
                ButtonType.OK,
                ButtonType.CANCEL
        );
        ThemeManager.apply(dialog.getDialogPane(), AppSettings.getTheme());

        ObservableList<Member> memberChoices =
                FXCollections.observableArrayList(GymData.members);
        FilteredList<Member> searchableMembers =
                new FilteredList<>(memberChoices, member -> true);
        ComboBox<Member> memberBox = new ComboBox<>(searchableMembers);
        memberBox.setEditable(true);
        memberBox.setPromptText("Search by member name, ID, or phone");
        memberBox.setConverter(new StringConverter<Member>() {
            @Override
            public String toString(Member member) {
                return member == null ? "" : member.getId() + " - " + member.getName();
            }

            @Override
            public Member fromString(String value) {
                return GymData.members.stream()
                        .filter(member -> toString(member).equalsIgnoreCase(value))
                        .findFirst()
                        .orElse(null);
            }
        });
        memberBox.getEditor().textProperty().addListener(
                (observable, oldText, newText) -> {
                    Member selected = memberBox.getValue();
                    String selectedText = memberBox.getConverter().toString(selected);
                    if (selected != null && selectedText.equals(newText)) {
                        return;
                    }

                    String search = newText == null
                            ? ""
                            : newText.trim().toLowerCase(Locale.ROOT);
                    searchableMembers.setPredicate(member ->
                            search.isEmpty()
                                    || member.getName().toLowerCase(Locale.ROOT).contains(search)
                                    || member.getId().toLowerCase(Locale.ROOT).contains(search)
                                    || member.getPhone().contains(search)
                    );
                    if (!search.isEmpty()) {
                        memberBox.show();
                    }
                }
        );

        GridPane content = new GridPane();
        content.setHgap(10);
        content.setVgap(12);
        content.setPadding(new Insets(20));
        content.add(new Label("Member:"), 0, 0);
        content.add(memberBox, 1, 0);
        dialog.getDialogPane().setContent(content);

        Button confirmButton = (Button) dialog.getDialogPane()
                .lookupButton(ButtonType.OK);
        confirmButton.addEventFilter(ActionEvent.ACTION, event -> {
            Member selected = memberBox.getValue();
            if (selected == null
                    || !memberBox.getConverter().toString(selected)
                            .equals(memberBox.getEditor().getText())
                    || !GymData.members.contains(selected)) {
                showAlert("Select a member to check in.");
                event.consume();
            }
        });

        Optional<ButtonType> result = dialog.showAndWait();
        if (!result.isPresent() || result.get() != ButtonType.OK) {
            return;
        }

        Member member = memberBox.getValue();
        if (!"Active".equals(member.getStatus())) {
            showAlert("Check-in denied. Membership status: " + member.getStatus());
            return;
        }

        boolean alreadyInside = GymData.attendance.stream()
                .anyMatch(record -> record.getMemberKey().equals(member.getRecordKey())
                        && record.getCheckOut() == null);
        if (alreadyInside) {
            showAlert("This member is already checked in.");
            return;
        }

        GymData.attendance.add(new Attendance(
                GymData.nextAttendanceId(),
                member.getId(),
                member.getRecordKey(),
                member.getName(),
                LocalDateTime.now()
        ));
        showInfo("Member checked in successfully.");
    }

    @FXML
    private void checkOut() {
        Attendance selected = attendanceTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Select an attendance record first.");
            return;
        }
        if (selected.getCheckOut() != null) {
            showAlert("This member has already checked out.");
            return;
        }

        selected.setCheckOut(LocalDateTime.now());
        GymData.attendance.set(GymData.attendance.indexOf(selected), selected);
        attendanceTable.refresh();
        updateStatistics();
        showInfo("Member checked out successfully.");
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Attendance");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Attendance");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
