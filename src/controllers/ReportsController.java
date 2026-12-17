package controllers;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;

import javafx.collections.ListChangeListener;
import javafx.collections.WeakListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;

import models.Attendance;
import models.Member;
import models.MembershipPlan;
import models.Payment;
import services.GymData;

public class ReportsController {

    @FXML
    private Label totalMembersLabel;

    @FXML
    private Label activeLabel;

    @FXML
    private Label pendingLabel;

    @FXML
    private Label expiredLabel;

    @FXML
    private Label totalRevenueLabel;

    @FXML
    private Label monthlyRevenueLabel;

    @FXML
    private Label todayAttendanceLabel;

    @FXML
    private Label currentlyInsideLabel;

    @FXML
    private PieChart membershipChart;

    @FXML
    private BarChart<String, Number> revenueChart;

    private final ListChangeListener<Member> membersChanged =
            change -> refreshReports();
    private final WeakListChangeListener<Member> weakMembersChanged =
            new WeakListChangeListener<>(membersChanged);
    private final ListChangeListener<Payment> paymentsChanged =
            change -> refreshReports();
    private final WeakListChangeListener<Payment> weakPaymentsChanged =
            new WeakListChangeListener<>(paymentsChanged);
    private final ListChangeListener<Attendance> attendanceChanged =
            change -> refreshReports();
    private final WeakListChangeListener<Attendance> weakAttendanceChanged =
            new WeakListChangeListener<>(attendanceChanged);
    private final ListChangeListener<MembershipPlan> plansChanged =
            change -> refreshReports();
    private final WeakListChangeListener<MembershipPlan> weakPlansChanged =
            new WeakListChangeListener<>(plansChanged);

    @FXML
    public void initialize() {
        GymData.members.addListener(weakMembersChanged);
        GymData.payments.addListener(weakPaymentsChanged);
        GymData.attendance.addListener(weakAttendanceChanged);
        GymData.plans.addListener(weakPlansChanged);
        refreshReports();
    }

    private void refreshReports() {
        updateMembershipStatistics();
        updateRevenueStatistics();
        updateAttendanceStatistics();
        updateMembershipChart();
        updateRevenueChart();
    }

    private void updateMembershipStatistics() {
        long active = GymData.members.stream()
                .filter(member -> "Active".equals(member.getStatus()))
                .count();
        long pending = GymData.members.stream()
                .filter(member -> "Pending".equals(member.getStatus()))
                .count();
        long expired = GymData.members.stream()
                .filter(member -> "Expired".equals(member.getStatus()))
                .count();

        totalMembersLabel.setText(String.valueOf(GymData.members.size()));
        activeLabel.setText(String.valueOf(active));
        pendingLabel.setText(String.valueOf(pending));
        expiredLabel.setText(String.valueOf(expired));
    }

    private void updateRevenueStatistics() {
        YearMonth currentMonth = YearMonth.now();
        double totalRevenue = GymData.payments.stream()
                .mapToDouble(Payment::getAmount)
                .sum();
        double monthlyRevenue = GymData.payments.stream()
                .filter(payment -> YearMonth.from(payment.getDate()).equals(currentMonth))
                .mapToDouble(Payment::getAmount)
                .sum();

        totalRevenueLabel.setText(String.format(Locale.US, "PHP %,.2f", totalRevenue));
        monthlyRevenueLabel.setText(String.format(Locale.US, "PHP %,.2f", monthlyRevenue));
    }

    private void updateAttendanceStatistics() {
        LocalDate today = LocalDate.now();
        long checkInsToday = GymData.attendance.stream()
                .filter(record -> record.getCheckIn().toLocalDate().equals(today))
                .count();
        long currentlyInside = GymData.attendance.stream()
                .filter(record -> record.getCheckOut() == null)
                .count();

        todayAttendanceLabel.setText(String.valueOf(checkInsToday));
        currentlyInsideLabel.setText(String.valueOf(currentlyInside));
    }

    private void updateMembershipChart() {
        long active = GymData.members.stream()
                .filter(member -> "Active".equals(member.getStatus()))
                .count();
        long pending = GymData.members.stream()
                .filter(member -> "Pending".equals(member.getStatus()))
                .count();
        long expired = GymData.members.stream()
                .filter(member -> "Expired".equals(member.getStatus()))
                .count();

        membershipChart.getData().clear();
        if (active > 0) {
            membershipChart.getData().add(new PieChart.Data("Active", active));
        }
        if (pending > 0) {
            membershipChart.getData().add(new PieChart.Data("Pending", pending));
        }
        if (expired > 0) {
            membershipChart.getData().add(new PieChart.Data("Expired", expired));
        }
    }

    private void updateRevenueChart() {
        revenueChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        YearMonth currentMonth = YearMonth.now();

        for (int monthsAgo = 5; monthsAgo >= 0; monthsAgo--) {
            YearMonth month = currentMonth.minusMonths(monthsAgo);
            double revenue = GymData.payments.stream()
                    .filter(payment -> YearMonth.from(payment.getDate()).equals(month))
                    .mapToDouble(Payment::getAmount)
                    .sum();
            String label = month.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                    + " " + month.getYear();
            series.getData().add(new XYChart.Data<>(label, revenue));
        }

        revenueChart.getData().add(series);
    }
}
