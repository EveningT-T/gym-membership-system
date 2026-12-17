package models;

import java.time.LocalDateTime;
import java.util.UUID;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;

public class Attendance {

    private final String id;
    private final String memberId;
    private final UUID memberKey;
    private final String memberName;
    private final LocalDateTime checkIn;
    private final ObjectProperty<LocalDateTime> checkOut;

    public Attendance(String id, String memberId, UUID memberKey, String memberName,
                      LocalDateTime checkIn) {
        this(id, memberId, memberKey, memberName, checkIn, null);
    }

    public Attendance(String id, String memberId, UUID memberKey, String memberName,
                      LocalDateTime checkIn, LocalDateTime checkOut) {
        this.id = id;
        this.memberId = memberId;
        this.memberKey = memberKey;
        this.memberName = memberName;
        this.checkIn = checkIn;
        this.checkOut = new SimpleObjectProperty<>(checkOut);
    }

    public String getId() {
        return id;
    }

    public String getMemberId() {
        return memberId;
    }

    public UUID getMemberKey() {
        return memberKey;
    }

    public String getMemberName() {
        return memberName;
    }

    public LocalDateTime getCheckIn() {
        return checkIn;
    }

    public LocalDateTime getCheckOut() {
        return checkOut.get();
    }

    public ObjectProperty<LocalDateTime> checkOutProperty() {
        return checkOut;
    }

    public void setCheckOut(LocalDateTime checkOut) {
        this.checkOut.set(checkOut);
    }

    public String getStatus() {
        return getCheckOut() == null ? "Inside" : "Checked Out";
    }
}
