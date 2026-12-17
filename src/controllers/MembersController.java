package controllers;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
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
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.util.Duration;

import models.Member;
import models.MembershipPlan;
import services.GymData;

public class MembersController {

    @FXML
    private TableView<Member> membersTable;

    @FXML
    private TableColumn<Member, String> idColumn;

    @FXML
    private TableColumn<Member, String> nameColumn;

    @FXML
    private TableColumn<Member, String> phoneColumn;

    @FXML
    private TableColumn<Member, String> emailColumn;

    @FXML
    private TableColumn<Member, String> planColumn;

    @FXML
    private TableColumn<Member, String> startDateColumn;

    @FXML
    private TableColumn<Member, String> expirationColumn;

    @FXML
    private TableColumn<Member, String> paymentColumn;

    @FXML
    private TableColumn<Member, String> statusColumn;

    @FXML
    private TextField searchField;

    @FXML
    private Label totalMembersLabel;

    private static final ObservableList<Member> members =
            GymData.members;

    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("MM/dd/yyyy - hh:mm a", Locale.US);

    private static Timeline cleanupTimeline;

    @FXML
    public void initialize() {
        removeMembersPastGracePeriod();
        startCleanupTimeline();

        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        phoneColumn.setCellValueFactory(new PropertyValueFactory<>("phone"));
        emailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));
        planColumn.setCellValueFactory(new PropertyValueFactory<>("plan"));
        startDateColumn.setCellValueFactory(data ->
                new SimpleStringProperty(formatDateTime(data.getValue().getStartDate()))
        );
        expirationColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(
                        formatDateTime(data.getValue().getExpirationDate())
                )
        );
        paymentColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getPaymentStatus())
        );
        statusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getStatus())
        );

        FilteredList<Member> filteredMembers =
                new FilteredList<>(members, member -> true);

        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            String search = newValue == null
                    ? ""
                    : newValue.trim().toLowerCase(Locale.ROOT);

            filteredMembers.setPredicate(member -> {
                if (search.isEmpty()) {
                    return true;
                }

                return valueForSearch(member.getName()).contains(search)
                        || valueForSearch(member.getPhone()).contains(search)
                        || valueForSearch(member.getEmail()).contains(search)
                        || String.valueOf(member.getId()).contains(search);
            });
        });

        membersTable.setItems(filteredMembers);
        updateTotalMembers();
        members.addListener((ListChangeListener<Member>) change -> updateTotalMembers());

        Timeline refreshTimeline = new Timeline(
                new KeyFrame(Duration.minutes(1), event -> membersTable.refresh())
        );
        refreshTimeline.setCycleCount(Timeline.INDEFINITE);
        refreshTimeline.play();
    }

    private String valueForSearch(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }

    private String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "" : DATE_TIME_FORMAT.format(dateTime);
    }

    private void updateTotalMembers() {
        totalMembersLabel.setText(String.valueOf(members.size()));
    }

    private static void startCleanupTimeline() {
        if (cleanupTimeline == null) {
            cleanupTimeline = new Timeline(
                    new KeyFrame(
                            Duration.minutes(1),
                            event -> removeMembersPastGracePeriod()
                    )
            );
            cleanupTimeline.setCycleCount(Timeline.INDEFINITE);
            cleanupTimeline.play();
        }
    }

    private static void removeMembersPastGracePeriod() {
        LocalDateTime now = LocalDateTime.now();
        members.removeIf(member -> {
            LocalDateTime expirationDate = member.getExpirationDate();
            if (expirationDate != null
                    && now.isAfter(expirationDate.plusDays(3))) {
                return true;
            }

            LocalDateTime startDate = member.getStartDate();
            boolean unpaid = !"Paid".equalsIgnoreCase(member.getPaymentStatus());
            return unpaid
                    && startDate != null
                    && now.isAfter(startDate.plusDays(3));
        });
    }

    private boolean hasDuplicatePhone(String phone, Member currentMember) {
        return members.stream().anyMatch(existing ->
                existing != currentMember && phone.equals(existing.getPhone())
        );
    }

    private boolean hasDuplicateEmail(String email, Member currentMember) {
        return members.stream().anyMatch(existing ->
                existing != currentMember
                        && email.equalsIgnoreCase(existing.getEmail())
        );
    }

    @FXML
    private void addMember() {
        showMemberDialog(null);
    }

    @FXML
    private void editMember() {
        Member selected = membersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Please select a member to edit.");
            return;
        }

        showMemberDialog(selected);
    }

    private void showMemberDialog(Member member) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(member == null ? "Add Member" : "Edit Member");
        dialog.getDialogPane().getButtonTypes().addAll(
                ButtonType.OK,
                ButtonType.CANCEL
        );

        TextField nameField = new TextField();
        TextField phoneField = new TextField();
        phoneField.setPromptText("12 digits");
        TextField emailField = new TextField();
        emailField.setPromptText("example@example.com");

        ComboBox<String> planBox = new ComboBox<>();
        for (MembershipPlan plan : GymData.plans) {
            planBox.getItems().add(plan.getName());
        }

        if (member == null) {
            planBox.setValue("Monthly");
        } else {
            nameField.setText(member.getName());
            phoneField.setText(member.getPhone());
            emailField.setText(member.getEmail());
            planBox.setValue(member.getPlan());
        }

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(15);
        grid.setPadding(new Insets(20));
        grid.add(new Label("Full Name:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Phone:"), 0, 1);
        grid.add(phoneField, 1, 1);
        grid.add(new Label("Email:"), 0, 2);
        grid.add(emailField, 1, 2);
        grid.add(new Label("Plan:"), 0, 3);
        grid.add(planBox, 1, 3);
        dialog.getDialogPane().setContent(grid);

        Button saveButton = (Button) dialog.getDialogPane()
                .lookupButton(ButtonType.OK);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            String name = nameField.getText().trim();
            String phone = phoneField.getText().trim();
            String email = emailField.getText().trim();

            if (name.isEmpty() || phone.isEmpty() || email.isEmpty()) {
                showAlert("Name, phone number, and email are required.");
                event.consume();
            } else if (!phone.matches("\\d{12}")) {
                showAlert("Phone number must contain exactly 12 digits.");
                event.consume();
            } else if (!email.matches(
                    "[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"
            )) {
                showAlert("Enter a valid email address, such as example@example.com.");
                event.consume();
            } else if (hasDuplicatePhone(phone, member)) {
                showAlert("That phone number is already assigned to another member.");
                event.consume();
            } else if (hasDuplicateEmail(email, member)) {
                showAlert("That email address is already assigned to another member.");
                event.consume();
            }
        });

        Optional<ButtonType> result = dialog.showAndWait();
        if (!result.isPresent() || result.get() != ButtonType.OK) {
            return;
        }

        String name = nameField.getText().trim();
        String phone = phoneField.getText().trim();
        String email = emailField.getText().trim();
        String plan = planBox.getValue();
        MembershipPlan selectedPlan = GymData.findPlan(plan);

        if (member == null) {
            Member newMember = new Member(
                    GymData.nextMemberId(),
                    name,
                    phone,
                    email,
                    plan
            );
            if (selectedPlan != null) {
                newMember.calculateExpiration(selectedPlan.getDuration());
            }
            members.add(newMember);
        } else {
            member.setName(name);
            member.setPhone(phone);
            member.setEmail(email);
            member.setPlan(plan);
            if (selectedPlan != null) {
                member.calculateExpiration(selectedPlan.getDuration());
            }
            members.set(members.indexOf(member), member);
            membersTable.refresh();
        }
    }

    @FXML
    private void deleteMember() {
        Member selected = membersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Please select a member to delete.");
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Delete Member");
        confirmation.setHeaderText("Delete " + selected.getName() + "?");
        confirmation.setContentText("This action cannot be undone.");

        Optional<ButtonType> result = confirmation.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            members.remove(selected);
        }
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Gym Membership Tracker");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
