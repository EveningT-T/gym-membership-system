package controllers;

import java.time.LocalDate;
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

import models.Member;
import models.Payment;
import services.GymData;

public class PaymentsController {

    @FXML
    private TableView<Payment> paymentsTable;

    @FXML
    private TableColumn<Payment, String> idColumn;

    @FXML
    private TableColumn<Payment, String> memberColumn;

    @FXML
    private TableColumn<Payment, Double> amountColumn;

    @FXML
    private TableColumn<Payment, String> methodColumn;

    @FXML
    private TableColumn<Payment, LocalDate> dateColumn;

    @FXML
    private TextField searchField;

    @FXML
    private Label revenueLabel;

    @FXML
    private Label transactionsLabel;

    @FXML
    public void initialize() {
        idColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getId())
        );
        memberColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getMemberName())
        );
        amountColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getAmount())
        );
        methodColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getMethod())
        );
        dateColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getDate())
        );

        FilteredList<Payment> filteredPayments =
                new FilteredList<>(GymData.payments, payment -> true);
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            String search = newValue == null
                    ? ""
                    : newValue.trim().toLowerCase(Locale.ROOT);

            filteredPayments.setPredicate(payment ->
                    search.isEmpty()
                            || payment.getMemberName().toLowerCase(Locale.ROOT).contains(search)
                            || String.valueOf(payment.getId()).contains(search)
            );
        });
        paymentsTable.setItems(filteredPayments);
        GymData.payments.addListener(
                (ListChangeListener<Payment>) change -> updateStatistics()
        );
        updateStatistics();
    }

    private void updateStatistics() {
        double revenue = GymData.payments.stream()
                .mapToDouble(Payment::getAmount)
                .sum();

        revenueLabel.setText(String.format(Locale.US, "PHP %,.2f", revenue));
        transactionsLabel.setText(String.valueOf(GymData.payments.size()));
    }

    @FXML
    private void recordPayment() {
        if (GymData.members.isEmpty()) {
            showAlert("Register a member first.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Record Payment");
        dialog.getDialogPane().getButtonTypes().addAll(
                ButtonType.OK,
                ButtonType.CANCEL
        );

        ComboBox<Member> memberBox = new ComboBox<>();
        ObservableList<Member> memberChoices =
                FXCollections.observableArrayList(GymData.members);
        FilteredList<Member> searchableMembers =
                new FilteredList<>(memberChoices);
        memberBox.setItems(searchableMembers);
        memberBox.setEditable(true);
        memberBox.setPromptText("Search by member name, ID, or phone");
        memberBox.setConverter(new StringConverter<Member>() {
            @Override
            public String toString(Member member) {
                return member == null
                        ? ""
                        : member.getId() + " - " + member.getName();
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
                                    || String.valueOf(member.getId()).contains(search)
                                    || member.getPhone().contains(search)
                    );
                    if (!search.isEmpty()) {
                        memberBox.show();
                    }
                }
        );
        TextField amountField = new TextField();
        amountField.setPromptText("Payment amount");
        ComboBox<String> methodBox = new ComboBox<>();
        methodBox.getItems().addAll("Cash", "GCash", "Maya", "Bank Transfer");
        methodBox.setValue("Cash");
        Label balanceLabel = new Label("Balance: PHP 0.00");

        memberBox.valueProperty().addListener((observable, oldMember, member) ->
                updateBalanceLabel(balanceLabel, member)
        );

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(15);
        grid.setPadding(new Insets(20));
        grid.add(new Label("Member:"), 0, 0);
        grid.add(memberBox, 1, 0);
        grid.add(new Label("Amount Paid:"), 0, 1);
        grid.add(amountField, 1, 1);
        grid.add(new Label("Payment Method:"), 0, 2);
        grid.add(methodBox, 1, 2);
        grid.add(balanceLabel, 1, 3);
        dialog.getDialogPane().setContent(grid);

        Button saveButton = (Button) dialog.getDialogPane()
                .lookupButton(ButtonType.OK);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            Member member = memberBox.getValue();
            try {
                double amount = Double.parseDouble(amountField.getText().trim());
                if (member == null
                        || !memberBox.getConverter().toString(member)
                                .equals(memberBox.getEditor().getText())
                        || methodBox.getValue() == null
                        || !Double.isFinite(amount)
                        || amount <= 0
                        || amount > GymData.getBalance(member)) {
                    throw new IllegalArgumentException();
                }
            } catch (IllegalArgumentException exception) {
                showAlert("Select a member and enter a valid amount not exceeding the balance.");
                event.consume();
            }
        });

        Optional<ButtonType> result = dialog.showAndWait();
        if (!result.isPresent() || result.get() != ButtonType.OK) {
            return;
        }

        Member member = memberBox.getValue();
        double amount = Double.parseDouble(amountField.getText().trim());
        GymData.payments.add(new Payment(
                GymData.nextPaymentId(),
                member.getId(),
                member.getRecordKey(),
                member.getName(),
                amount,
                methodBox.getValue(),
                LocalDate.now()
        ));

        showInfo("Payment recorded successfully.");
    }

    private void updateBalanceLabel(Label balanceLabel, Member member) {
        double balance = member == null ? 0 : GymData.getBalance(member);
        balanceLabel.setText(String.format(Locale.US, "Balance: PHP %,.2f", balance));
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Payments");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Payments");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
