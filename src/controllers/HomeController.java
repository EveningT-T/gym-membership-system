package controllers;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.Locale;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.WeakChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.WeakListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import models.Attendance;
import models.Member;
import models.MembershipPlan;
import models.Payment;
import services.AppSettings;
import services.GymData;

public class HomeController {

    @FXML
    private Label totalMembersLabel;

    @FXML
    private Label activeLabel;

    @FXML
    private Label pendingLabel;

    @FXML
    private Label expiredLabel;

    @FXML
    private Label revenueLabel;

    @FXML
    private Label attendanceLabel;

    @FXML
    private Label insideLabel;

    @FXML
    private Label expiringLabel;

    @FXML
    private TableView<Payment> recentPaymentsTable;

    @FXML
    private TableColumn<Payment, String> transactionColumn;

    @FXML
    private TableColumn<Payment, String> memberColumn;

    @FXML
    private TableColumn<Payment, Double> amountColumn;

    @FXML
    private TableColumn<Payment, String> methodColumn;

    @FXML
    private TableColumn<Payment, LocalDate> dateColumn;

    private final ListChangeListener<Member> membersChanged =
            change -> refreshDashboard();
    private final WeakListChangeListener<Member> weakMembersChanged =
            new WeakListChangeListener<>(membersChanged);
    private final ListChangeListener<Payment> paymentsChanged =
            change -> refreshDashboard();
    private final WeakListChangeListener<Payment> weakPaymentsChanged =
            new WeakListChangeListener<>(paymentsChanged);
    private final ListChangeListener<Attendance> attendanceChanged =
            change -> refreshDashboard();
    private final WeakListChangeListener<Attendance> weakAttendanceChanged =
            new WeakListChangeListener<>(attendanceChanged);
    private final ListChangeListener<MembershipPlan> plansChanged =
            change -> refreshDashboard();
    private final WeakListChangeListener<MembershipPlan> weakPlansChanged =
            new WeakListChangeListener<>(plansChanged);
    private final ChangeListener<Number> warningDaysChanged =
            (observable, oldValue, newValue) -> refreshDashboard();
    private final WeakChangeListener<Number> weakWarningDaysChanged =
            new WeakChangeListener<>(warningDaysChanged);

    @FXML
    public void initialize() {
        transactionColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getId()));
        memberColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getMemberName()));
        amountColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getAmount()));
        methodColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getMethod()));
        dateColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getDate()));

        GymData.members.addListener(weakMembersChanged);
        GymData.payments.addListener(weakPaymentsChanged);
        GymData.attendance.addListener(weakAttendanceChanged);
        GymData.plans.addListener(weakPlansChanged);
        AppSettings.warningDaysProperty().addListener(weakWarningDaysChanged);
        refreshDashboard();
    }

    private void refreshDashboard() {
        updateMembers();
        updateRevenue();
        updateAttendance();
        updateExpiringSoon();
        updateRecentPayments();
    }

    private void updateMembers() {
        totalMembersLabel.setText(String.valueOf(GymData.members.size()));

        long active = GymData.members.stream()
                .filter(member -> "Active".equals(member.getStatus()))
                .count();
        long pending = GymData.members.stream()
                .filter(member -> "Pending".equals(member.getStatus()))
                .count();
        long expired = GymData.members.stream()
                .filter(member -> "Expired".equals(member.getStatus()))
                .count();

        activeLabel.setText(String.valueOf(active));
        pendingLabel.setText(String.valueOf(pending));
        expiredLabel.setText(String.valueOf(expired));
    }

    private void updateRevenue() {
        YearMonth currentMonth = YearMonth.now();
        double revenue = GymData.payments.stream()
                .filter(payment -> YearMonth.from(payment.getDate()).equals(currentMonth))
                .mapToDouble(Payment::getAmount)
                .sum();

        revenueLabel.setText(String.format(Locale.US, "PHP %,.2f", revenue));
    }

    private void updateAttendance() {
        LocalDate today = LocalDate.now();
        long todayCount = GymData.attendance.stream()
                .filter(record -> record.getCheckIn().toLocalDate().equals(today))
                .count();
        long insideCount = GymData.attendance.stream()
                .filter(record -> record.getCheckOut() == null)
                .count();

        attendanceLabel.setText(String.valueOf(todayCount));
        insideLabel.setText(String.valueOf(insideCount));
    }

    private void updateExpiringSoon() {
        LocalDate today = LocalDate.now();
        LocalDate warningDate = today.plusDays(AppSettings.getWarningDays());
        long expiring = GymData.members.stream()
                .filter(member -> "Active".equals(member.getStatus())
                        && member.getExpirationDate() != null
                        && !member.getExpirationDate().toLocalDate().isBefore(today)
                        && !member.getExpirationDate().toLocalDate().isAfter(warningDate))
                .count();

        expiringLabel.setText(String.valueOf(expiring));
    }

    private void updateRecentPayments() {
        ObservableList<Payment> recent =
                FXCollections.observableArrayList(GymData.payments);
        recent.sort(Comparator.comparing(Payment::getDate)
                .thenComparing(Payment::getId)
                .reversed());

        if (recent.size() > 10) {
            recent = FXCollections.observableArrayList(recent.subList(0, 10));
        }

        recentPaymentsTable.setItems(recent);
    }
}
