package models;

import java.time.LocalDateTime;

import javafx.beans.property.LongProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import services.GymData;

public class Member {

    private final LongProperty id;
    private final StringProperty name;
    private final StringProperty phone;
    private final StringProperty email;
    private final StringProperty plan;
    private LocalDateTime startDate;
    private LocalDateTime expirationDate;

    public Member(long id, String name, String phone, String email, String plan) {

        this.id = new SimpleLongProperty(id);
        this.name = new SimpleStringProperty(name);
        this.phone = new SimpleStringProperty(phone);
        this.email = new SimpleStringProperty(email);
        this.plan = new SimpleStringProperty(plan);
        this.startDate = LocalDateTime.now();
        calculateExpiration();
    }

    public long getId() {
        return id.get();
    }

    public String getName() {
        return name.get();
    }

    public String getPhone() {
        return phone.get();
    }

    public String getEmail() {
        return email.get();
    }

    public String getPlan() {
        return plan.get();
    }

    public String getPaymentStatus() {
        return GymData.getPaymentStatus(this);
    }

    public void setName(String name) {
        this.name.set(name);
    }

    public void setPhone(String phone) {
        this.phone.set(phone);
    }

    public void setEmail(String email) {
        this.email.set(email);
    }

    public void setPlan(String plan) {
        this.plan.set(plan);
        calculateExpiration();
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
        calculateExpiration();
    }

    public LocalDateTime getExpirationDate() {
        return expirationDate;
    }

    public void setExpirationDate(LocalDateTime expirationDate) {
        this.expirationDate = expirationDate;
    }

    public void calculateExpiration() {
        if (startDate == null) {
            return;
        }

        String membershipPlan = getPlan();
        if (membershipPlan == null) {
            expirationDate = startDate;
            return;
        }

        switch (membershipPlan) {
            case "Monthly":
                expirationDate = startDate.plusMonths(1);
                break;
            case "Quarterly":
                expirationDate = startDate.plusMonths(3);
                break;
            case "Annual":
                expirationDate = startDate.plusYears(1);
                break;
            default:
                expirationDate = startDate;
        }
    }

    public void calculateExpiration(int durationMonths) {
        if (startDate == null) {
            expirationDate = null;
            return;
        }

        expirationDate = startDate.plusMonths(Math.max(0, durationMonths));
    }

    public String getStatus() {
        if (expirationDate == null) {
            return "Pending";
        }

        if (LocalDateTime.now().isAfter(expirationDate)) {
            return "Expired";
        }

        return "Paid".equalsIgnoreCase(getPaymentStatus())
                ? "Active"
                : "Pending";
    }

    @Override
    public String toString() {
        return getId() + " - " + getName();
    }
}