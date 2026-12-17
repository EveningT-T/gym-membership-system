package controllers;

import java.util.Optional;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.geometry.Insets;

import models.MembershipPlan;
import services.GymData;

public class PlansController {

    @FXML
    private TableView<MembershipPlan> plansTable;

    @FXML
    private TableColumn<MembershipPlan, String> idColumn;

    @FXML
    private TableColumn<MembershipPlan, String> nameColumn;

    @FXML
    private TableColumn<MembershipPlan, Integer> durationColumn;

    @FXML
    private TableColumn<MembershipPlan, Double> priceColumn;

    private static final javafx.collections.ObservableList<MembershipPlan> plans =
            GymData.plans;

    @FXML
    public void initialize() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        durationColumn.setCellValueFactory(new PropertyValueFactory<>("duration"));
        priceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
        plansTable.setItems(plans);
    }

    @FXML
    private void addPlan() {
        showPlanDialog(null);
    }

    @FXML
    private void editPlan() {
        MembershipPlan selected = plansTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Please select a plan to edit.");
            return;
        }

        showPlanDialog(selected);
    }

    private void showPlanDialog(MembershipPlan plan) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(plan == null ? "Add Membership Plan" : "Edit Membership Plan");
        dialog.getDialogPane().getButtonTypes().addAll(
                ButtonType.OK,
                ButtonType.CANCEL
        );

        TextField nameField = new TextField();
        TextField durationField = new TextField();
        TextField priceField = new TextField();

        if (plan != null) {
            nameField.setText(plan.getName());
            durationField.setText(String.valueOf(plan.getDuration()));
            priceField.setText(String.valueOf(plan.getPrice()));
        }

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(15);
        grid.setPadding(new Insets(20));
        grid.add(new Label("Plan Name:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Duration (Months):"), 0, 1);
        grid.add(durationField, 1, 1);
        grid.add(new Label("Price (PHP):"), 0, 2);
        grid.add(priceField, 1, 2);
        dialog.getDialogPane().setContent(grid);

        Button saveButton = (Button) dialog.getDialogPane()
                .lookupButton(ButtonType.OK);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            String name = nameField.getText().trim();

            try {
                int duration = Integer.parseInt(durationField.getText().trim());
                double price = Double.parseDouble(priceField.getText().trim());

                if (name.isEmpty() || duration <= 0
                        || !Double.isFinite(price) || price < 0) {
                    showAlert("Enter a plan name, positive duration, and non-negative price.");
                    event.consume();
                    return;
                }

                boolean duplicateName = plans.stream().anyMatch(existing ->
                        existing != plan
                                && existing.getName().equalsIgnoreCase(name)
                );
                if (duplicateName) {
                    showAlert("A plan with this name already exists.");
                    event.consume();
                }
            } catch (NumberFormatException exception) {
                showAlert("Duration must be a whole number and price must be a valid amount.");
                event.consume();
            }
        });

        Optional<ButtonType> result = dialog.showAndWait();
        if (!result.isPresent() || result.get() != ButtonType.OK) {
            return;
        }

        String name = nameField.getText().trim();
        int duration = Integer.parseInt(durationField.getText().trim());
        double price = Double.parseDouble(priceField.getText().trim());

        if (plan == null) {
            plans.add(new MembershipPlan(
                    GymData.nextPlanId(),
                    name,
                    duration,
                    price
            ));
        } else {
            plan.setName(name);
            plan.setDuration(duration);
            plan.setPrice(price);
            plans.set(plans.indexOf(plan), plan);
        }
    }

    @FXML
    private void deletePlan() {
        MembershipPlan selected = plansTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Please select a plan to delete.");
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Delete Membership Plan");
        confirmation.setHeaderText("Delete " + selected.getName() + "?");
        confirmation.setContentText("This plan will be removed from the list.");

        Optional<ButtonType> result = confirmation.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            plans.remove(selected);
        }
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Membership Plans");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
