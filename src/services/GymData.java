package services;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import javafx.beans.InvalidationListener;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import models.Member;
import models.MembershipPlan;
import models.Payment;
import models.Attendance;

public final class GymData {

    private static final SecureRandom ID_RANDOM = new SecureRandom();

    public static final ObservableList<Member> members =
            FXCollections.observableArrayList();

    public static final ObservableList<MembershipPlan> plans =
            FXCollections.observableArrayList();

    public static final ObservableList<Payment> payments =
            FXCollections.observableArrayList();

    public static final ObservableList<Attendance> attendance =
            FXCollections.observableArrayList();

    private static boolean persistenceListenersInstalled;

    private static final ListChangeListener<Member> membersChanged =
            change -> {
                while (change.next()) {
                    change.getRemoved().forEach(GymData::unobserveMember);
                    change.getAddedSubList().forEach(GymData::observeMember);
                }
                AccessDatabase.saveMembers(members);
            };
    private static final ListChangeListener<MembershipPlan> plansChanged =
            change -> {
                while (change.next()) {
                    change.getRemoved().forEach(GymData::unobservePlan);
                    change.getAddedSubList().forEach(GymData::observePlan);
                }
                AccessDatabase.savePlans(plans);
            };
    private static final ListChangeListener<Payment> paymentsChanged =
            change -> AccessDatabase.savePayments(payments);
    private static final ListChangeListener<Attendance> attendanceChanged =
            change -> {
                while (change.next()) {
                    change.getRemoved().forEach(GymData::unobserveAttendance);
                    change.getAddedSubList().forEach(GymData::observeAttendance);
                }
                AccessDatabase.saveAttendance(attendance);
            };

    private static final InvalidationListener persistMembers =
            observable -> AccessDatabase.saveMembers(members);
    private static final InvalidationListener persistPlans =
            observable -> AccessDatabase.savePlans(plans);
    private static final InvalidationListener persistAttendance =
            observable -> AccessDatabase.saveAttendance(attendance);

    static {
        plans.addAll(
                new MembershipPlan(nextPlanId(), "Monthly", 1, 800),
                new MembershipPlan(nextPlanId(), "Quarterly", 3, 2200),
                new MembershipPlan(nextPlanId(), "Annual", 12, 8000)
        );
    }

    private GymData() {
    }

    public static void loadFromDatabase() {
        AccessDatabase.initialize();

        List<MembershipPlan> storedPlans = AccessDatabase.loadPlans();
        if (storedPlans.isEmpty()
                && !"true".equals(AccessDatabase.getSetting("defaultPlansCreated", "false"))) {
            AccessDatabase.savePlans(plans);
            AccessDatabase.putSetting("defaultPlansCreated", "true");
        } else {
            plans.setAll(storedPlans);
        }

        members.setAll(AccessDatabase.loadMembers());
        payments.setAll(AccessDatabase.loadPayments());
        attendance.setAll(AccessDatabase.loadAttendance());

        if (!persistenceListenersInstalled) {
            members.forEach(GymData::observeMember);
            plans.forEach(GymData::observePlan);
            attendance.forEach(GymData::observeAttendance);
            members.addListener(membersChanged);
            plans.addListener(plansChanged);
            payments.addListener(paymentsChanged);
            attendance.addListener(attendanceChanged);
            persistenceListenersInstalled = true;
        }
    }

    private static void observeMember(Member member) {
        member.nameProperty().addListener(persistMembers);
        member.phoneProperty().addListener(persistMembers);
        member.emailProperty().addListener(persistMembers);
        member.planProperty().addListener(persistMembers);
        member.startDateProperty().addListener(persistMembers);
        member.expirationDateProperty().addListener(persistMembers);
    }

    private static void unobserveMember(Member member) {
        member.nameProperty().removeListener(persistMembers);
        member.phoneProperty().removeListener(persistMembers);
        member.emailProperty().removeListener(persistMembers);
        member.planProperty().removeListener(persistMembers);
        member.startDateProperty().removeListener(persistMembers);
        member.expirationDateProperty().removeListener(persistMembers);
    }

    private static void observePlan(MembershipPlan plan) {
        plan.nameProperty().addListener(persistPlans);
        plan.durationProperty().addListener(persistPlans);
        plan.priceProperty().addListener(persistPlans);
    }

    private static void unobservePlan(MembershipPlan plan) {
        plan.nameProperty().removeListener(persistPlans);
        plan.durationProperty().removeListener(persistPlans);
        plan.priceProperty().removeListener(persistPlans);
    }

    private static void observeAttendance(Attendance record) {
        record.checkOutProperty().addListener(persistAttendance);
    }

    private static void unobserveAttendance(Attendance record) {
        record.checkOutProperty().removeListener(persistAttendance);
    }

    public static String nextMemberId() {
        Set<String> usedIds = new HashSet<>();
        members.forEach(member -> usedIds.add(member.getId()));
        return nextAvailableId("MBR", usedIds, "No member IDs are available.");
    }

    public static String nextPlanId() {
        Set<String> usedIds = new HashSet<>();
        plans.forEach(plan -> usedIds.add(plan.getId()));
        return nextAvailableId("PLN", usedIds, "No plan IDs are available.");
    }

    private static String nextAvailableId(String prefix, Set<String> usedIds,
                                          String errorMessage) {
        List<String> availableIds = new ArrayList<>(
                Math.max(0, 10_000 - usedIds.size())
        );
        for (int number = 0; number < 10_000; number++) {
            String candidate = String.format(Locale.ROOT, "%s-%04d", prefix, number);
            if (!usedIds.contains(candidate)) {
                availableIds.add(candidate);
            }
        }

        if (availableIds.isEmpty()) {
            throw new IllegalStateException(errorMessage);
        }

        return availableIds.get(ID_RANDOM.nextInt(availableIds.size()));
    }

    public static String nextAttendanceId() {
        Set<String> usedIds = new HashSet<>();
        attendance.forEach(record -> usedIds.add(record.getId()));
        return nextAvailableId("ATD", usedIds,
                "No attendance record IDs are available.");
    }

    public static String nextPaymentId() {
        Set<String> usedIds = new HashSet<>();
        payments.forEach(payment -> usedIds.add(payment.getId()));
        return nextAvailableId("TXN", usedIds,
                "No unique transaction IDs are available.");
    }

    public static MembershipPlan findPlan(String name) {
        return plans.stream()
                .filter(plan -> plan.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
    }

    public static double getAmountPaid(UUID memberKey) {
        return payments.stream()
                .filter(payment -> payment.getMemberKey().equals(memberKey))
                .mapToDouble(Payment::getAmount)
                .sum();
    }

    public static String getPaymentStatus(Member member) {
        MembershipPlan plan = findPlan(member.getPlan());
        if (plan == null) {
            return "Unpaid";
        }

        double amountPaid = getAmountPaid(member.getRecordKey());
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

        return Math.max(0, plan.getPrice() - getAmountPaid(member.getRecordKey()));
    }
}
