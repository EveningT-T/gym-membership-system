package models;

import java.time.LocalDate;

public class Payment {

    private final String id;
    private final long memberId;
    private final String memberName;
    private final double amount;
    private final String method;
    private final LocalDate date;

    public Payment(String id, long memberId, String memberName,
                   double amount, String method, LocalDate date) {
        this.id = id;
        this.memberId = memberId;
        this.memberName = memberName;
        this.amount = amount;
        this.method = method;
        this.date = date;
    }

    public String getId() {
        return id;
    }

    public long getMemberId() {
        return memberId;
    }

    public String getMemberName() {
        return memberName;
    }

    public double getAmount() {
        return amount;
    }

    public String getMethod() {
        return method;
    }

    public LocalDate getDate() {
        return date;
    }
}
