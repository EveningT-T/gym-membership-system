package models;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class MembershipPlan {

    private final IntegerProperty id;
    private final StringProperty name;
    private final IntegerProperty duration;
    private final DoubleProperty price;

    public MembershipPlan(int id, String name, int duration, double price) {
        this.id = new SimpleIntegerProperty(id);
        this.name = new SimpleStringProperty(name);
        this.duration = new SimpleIntegerProperty(duration);
        this.price = new SimpleDoubleProperty(price);
    }

    public int getId() {
        return id.get();
    }

    public String getName() {
        return name.get();
    }

    public int getDuration() {
        return duration.get();
    }

    public double getPrice() {
        return price.get();
    }

    public void setName(String name) {
        this.name.set(name);
    }

    public void setDuration(int duration) {
        this.duration.set(duration);
    }

    public void setPrice(double price) {
        this.price.set(price);
    }
}
