package models;

import java.time.LocalDate;
import java.util.UUID;

public class Payment {

    private final String id;
    private final String memberId;
    private final UUID memberKey;
    private final String memberName;
    private final double amount;
    private final String method;
    private final LocalDate date;

    public Payment(String id, String memberId, UUID memberKey, String memberName,
                   double amount, String method, LocalDate date) {
        this.id = id;
        this.memberId = memberId;
        this.memberKey = memberKey;
        this.memberName = memberName;
        this.amount = amount;
        this.method = method;
        this.date = date;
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
