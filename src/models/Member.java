package models;

import java.time.LocalDateTime;
import java.util.UUID;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.StringProperty;
import services.GymData;

public class Member {

    private final StringProperty id;
    private final UUID recordKey;
    private final StringProperty name;
    private final StringProperty phone;
    private final StringProperty email;
    private final StringProperty plan;
    private final ObjectProperty<LocalDateTime> startDate;
    private final ObjectProperty<LocalDateTime> expirationDate;

    public Member(String id, String name, String phone, String email, String plan) {
        this(id, UUID.randomUUID(), name, phone, email, plan);
    }

    public Member(String id, UUID recordKey, String name, String phone,
                  String email, String plan) {

        this.id = new SimpleStringProperty(id);
        this.recordKey = recordKey;
        this.name = new SimpleStringProperty(name);
        this.phone = new SimpleStringProperty(phone);
        this.email = new SimpleStringProperty(email);
        this.plan = new SimpleStringProperty(plan);
        this.startDate = new SimpleObjectProperty<>(LocalDateTime.now());
        this.expirationDate = new SimpleObjectProperty<>();
        calculateExpiration();
    }

    public String getId() {
        return id.get();
    }

    public UUID getRecordKey() {
        return recordKey;
    }

    public String getName() {
        return name.get();
    }

    public StringProperty nameProperty() {
        return name;
    }

    public String getPhone() {
        return phone.get();
    }

    public StringProperty phoneProperty() {
        return phone;
    }

    public String getEmail() {
        return email.get();
    }

    public StringProperty emailProperty() {
        return email;
    }

    public String getPlan() {
        return plan.get();
    }

    public StringProperty planProperty() {
        return plan;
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
        return startDate.get();
    }

    public ObjectProperty<LocalDateTime> startDateProperty() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate.set(startDate);
        calculateExpiration();
    }

    public LocalDateTime getExpirationDate() {
        return expirationDate.get();
    }

    public ObjectProperty<LocalDateTime> expirationDateProperty() {
        return expirationDate;
    }

    public void setExpirationDate(LocalDateTime expirationDate) {
        this.expirationDate.set(expirationDate);
    }

    public void calculateExpiration() {
        if (getStartDate() == null) {
            return;
        }

        String membershipPlan = getPlan();
        if (membershipPlan == null) {
            expirationDate.set(getStartDate());
            return;
        }

        switch (membershipPlan) {
            case "Monthly":
                expirationDate.set(getStartDate().plusMonths(1));
                break;
            case "Quarterly":
                expirationDate.set(getStartDate().plusMonths(3));
                break;
            case "Annual":
                expirationDate.set(getStartDate().plusYears(1));
                break;
            default:
                expirationDate.set(getStartDate());
        }
    }

    public void calculateExpiration(int durationMonths) {
        if (getStartDate() == null) {
            expirationDate.set(null);
            return;
        }

        expirationDate.set(getStartDate().plusMonths(Math.max(0, durationMonths)));
    }

    public String getStatus() {
        if (getExpirationDate() == null) {
            return "Pending";
        }

        if (LocalDateTime.now().isAfter(getExpirationDate())) {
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