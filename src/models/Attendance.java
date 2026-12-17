package models;

import java.time.LocalDateTime;

public class Attendance {

    private final int id;
    private final long memberId;
    private final String memberName;
    private final LocalDateTime checkIn;
    private LocalDateTime checkOut;

    public Attendance(int id, long memberId, String memberName,
                      LocalDateTime checkIn) {
        this.id = id;
        this.memberId = memberId;
        this.memberName = memberName;
        this.checkIn = checkIn;
    }

    public int getId() {
        return id;
    }

    public long getMemberId() {
        return memberId;
    }

    public String getMemberName() {
        return memberName;
    }

    public LocalDateTime getCheckIn() {
        return checkIn;
    }

    public LocalDateTime getCheckOut() {
        return checkOut;
    }

    public void setCheckOut(LocalDateTime checkOut) {
        this.checkOut = checkOut;
    }

    public String getStatus() {
        return checkOut == null ? "Inside" : "Checked Out";
    }
}
