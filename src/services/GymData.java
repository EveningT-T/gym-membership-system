package services;

import java.security.SecureRandom;
import java.util.Locale;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import models.Member;
import models.MembershipPlan;
import models.Payment;
import models.Attendance;

public final class GymData {

    public static final ObservableList<Member> members =
            FXCollections.observableArrayList();

    public static final ObservableList<MembershipPlan> plans =
            FXCollections.observableArrayList(
                    new MembershipPlan(1, "Monthly", 1, 800),
                    new MembershipPlan(2, "Quarterly", 3, 2200),
                    new MembershipPlan(3, "Annual", 12, 8000)
            );

    public static final ObservableList<Payment> payments =
            FXCollections.observableArrayList();

    public static final ObservableList<Attendance> attendance =
            FXCollections.observableArrayList();

    private static final long FIRST_MEMBER_ID = 6400000000L;
    private static final SecureRandom PAYMENT_ID_RANDOM = new SecureRandom();
    private static int nextPlanId = 4;
    private static int nextAttendanceId = 1;

    private GymData() {
    }

    public static long nextMemberId() {
        long candidate = FIRST_MEMBER_ID;
        while (containsMemberId(candidate)) {
            if (candidate == Long.MAX_VALUE) {
                throw new IllegalStateException("No member IDs are available.");
            }
            candidate++;
        }
        return candidate;
    }

    private static boolean containsMemberId(long id) {
        return members.stream().anyMatch(member -> member.getId() == id);
    }

    public static int nextPlanId() {
        return nextPlanId++;
    }

    public static int nextAttendanceId() {
        return nextAttendanceId++;
    }

    public static String nextPaymentId() {
        if (payments.size() >= 10_000) {
            throw new IllegalStateException("No unique transaction IDs are available.");
        }

        String candidate;
        do {
            candidate = String.format(
                    Locale.ROOT,
                    "TXN-%04d",
                    PAYMENT_ID_RANDOM.nextInt(10_000)
            );
        } while (containsPaymentId(candidate));

        return candidate;
    }

    private static boolean containsPaymentId(String id) {
        return payments.stream().anyMatch(payment -> payment.getId().equals(id));
    }

    public static MembershipPlan findPlan(String name) {
        return plans.stream()
                .filter(plan -> plan.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
    }

    public static double getAmountPaid(long memberId) {
        return payments.stream()
                .filter(payment -> payment.getMemberId() == memberId)
                .mapToDouble(Payment::getAmount)
                .sum();
    }

    public static String getPaymentStatus(Member member) {
        MembershipPlan plan = findPlan(member.getPlan());
        if (plan == null) {
            return "Unpaid";
        }

        double amountPaid = getAmountPaid(member.getId());
        if (amountPaid <= 0) {
            return "Unpaid";
        }
        if (amountPaid < plan.getPrice()) {
            return "Partial";
        }
        return "Paid";
    }

    public static double getBalance(Member member) {
        MembershipPlan plan = findPlan(member.getPlan());
        if (plan == null) {
            return 0;
        }

        return Math.max(0, plan.getPrice() - getAmountPaid(member.getId()));
    }
}
