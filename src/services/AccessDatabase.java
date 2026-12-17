package services;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Map;
import java.util.List;
import java.util.UUID;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import models.Attendance;
import models.Member;
import models.MembershipPlan;
import models.Payment;

public final class AccessDatabase {

    private static final Path DATABASE_PATH = Paths.get(
            System.getProperty("gym.database.path", "data/GymMembership.accdb")
    ).toAbsolutePath().normalize();
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int PASSWORD_ITERATIONS = 310_000;
    private static final int PASSWORD_KEY_BITS = 256;
    private static final int PASSWORD_SALT_BYTES = 16;
    private static boolean initialized;

    private AccessDatabase() {
    }

    public static synchronized void initialize() {
        if (initialized) {
            return;
        }

        try {
            Files.createDirectories(DATABASE_PATH.getParent());
            boolean createDatabase = !Files.exists(DATABASE_PATH);
            String url = "jdbc:ucanaccess://" + DATABASE_PATH.toString().replace('\\', '/');
            if (createDatabase) {
                url += ";newDatabaseVersion=V2010";
            }

            try (Connection connection = DriverManager.getConnection(url)) {
                createTableIfMissing(connection, "UserAccounts",
                        "CREATE TABLE UserAccounts ("
                                + "Username TEXT(64) NOT NULL, "
                                + "PasswordHash TEXT(64) NOT NULL, "
                                + "PasswordSalt TEXT(64) NOT NULL, "
                                + "CreatedAt DATETIME NOT NULL, "
                                + "CONSTRAINT PK_UserAccounts PRIMARY KEY (Username))");
                createTableIfMissing(connection, "MembershipPlans",
                        "CREATE TABLE MembershipPlans ("
                                + "PlanId TEXT(8) NOT NULL, "
                                + "PlanName TEXT(100) NOT NULL, "
                                + "DurationMonths INTEGER NOT NULL, "
                                + "Price DOUBLE NOT NULL, "
                                + "CONSTRAINT PK_MembershipPlans PRIMARY KEY (PlanId))");
                createTableIfMissing(connection, "Members",
                        "CREATE TABLE Members ("
                                + "RecordKey TEXT(36) NOT NULL, "
                                + "MemberId TEXT(8) NOT NULL, "
                                + "FullName TEXT(255) NOT NULL, "
                                + "Phone TEXT(32) NOT NULL, "
                                + "Email TEXT(255) NOT NULL, "
                                + "PlanName TEXT(100), "
                                + "StartDate DATETIME, "
                                + "ExpirationDate DATETIME, "
                                + "CONSTRAINT PK_Members PRIMARY KEY (RecordKey), "
                                + "CONSTRAINT UQ_Members_MemberId UNIQUE (MemberId))");
                createTableIfMissing(connection, "Payments",
                        "CREATE TABLE Payments ("
                                + "TransactionId TEXT(8) NOT NULL, "
                                + "MemberId TEXT(8) NOT NULL, "
                                + "MemberKey TEXT(36) NOT NULL, "
                                + "MemberName TEXT(255) NOT NULL, "
                                + "Amount DOUBLE NOT NULL, "
                                + "PaymentMethod TEXT(50) NOT NULL, "
                                + "PaymentDate DATETIME NOT NULL, "
                                + "CONSTRAINT PK_Payments PRIMARY KEY (TransactionId))");
                createTableIfMissing(connection, "AttendanceRecords",
                        "CREATE TABLE AttendanceRecords ("
                                + "RecordId TEXT(8) NOT NULL, "
                                + "MemberId TEXT(8) NOT NULL, "
                                + "MemberKey TEXT(36) NOT NULL, "
                                + "MemberName TEXT(255) NOT NULL, "
                                + "CheckIn DATETIME NOT NULL, "
                                + "CheckOut DATETIME, "
                                + "CONSTRAINT PK_AttendanceRecords PRIMARY KEY (RecordId))");
                createTableIfMissing(connection, "AppSettings",
                        "CREATE TABLE AppSettings ("
                                + "SettingKey TEXT(64) NOT NULL, "
                                + "SettingValue TEXT(255), "
                                + "CONSTRAINT PK_AppSettings PRIMARY KEY (SettingKey))");
            }

            initialized = true;
        } catch (IOException | SQLException exception) {
            throw new DatabaseException(
                    "Could not initialize the Access database at " + DATABASE_PATH,
                    exception
            );
        }
    }

    public static Path getDatabasePath() {
        return DATABASE_PATH;
    }

    public static boolean hasAccounts() {
        return withConnection(connection -> {
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery(
                         "SELECT COUNT(*) FROM UserAccounts")) {
                return result.next() && result.getInt(1) > 0;
            }
        });
    }

    public static void createInitialAdmin(String username, char[] password) {
        String normalizedUsername = normalizeUsername(username);
        PasswordDigest digest = hashPassword(password);

        withConnection(connection -> {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery(
                         "SELECT COUNT(*) FROM UserAccounts")) {
                if (result.next() && result.getInt(1) != 0) {
                    throw new DatabaseException(
                            "An administrator account has already been created."
                    );
                }
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }

            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO UserAccounts "
                            + "(Username, PasswordHash, PasswordSalt, CreatedAt) "
                            + "VALUES (?, ?, ?, ?)")) {
                statement.setString(1, normalizedUsername);
                statement.setString(2, digest.hash());
                statement.setString(3, digest.salt());
                statement.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
                statement.executeUpdate();
                connection.commit();
                return null;
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        });
    }

    public static boolean authenticate(String username, char[] password) {
        String normalizedUsername = normalizeUsername(username);
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT PasswordHash, PasswordSalt "
                            + "FROM UserAccounts WHERE Username = ?")) {
                statement.setString(1, normalizedUsername);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        hashPassword(password);
                        return false;
                    }

                    String expectedHash = result.getString("PasswordHash");
                    byte[] expected = Base64.getDecoder().decode(expectedHash);
                    byte[] actual = derivePassword(
                            password,
                            Base64.getDecoder().decode(result.getString("PasswordSalt"))
                    );
                    return MessageDigest.isEqual(expected, actual);
                }
            }
        });
    }

    public static List<MembershipPlan> loadPlans() {
        return withConnection(connection -> {
            List<MembershipPlan> records = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery(
                         "SELECT PlanId, PlanName, DurationMonths, Price "
                                 + "FROM MembershipPlans")) {
                while (result.next()) {
                    records.add(new MembershipPlan(
                            result.getString("PlanId"),
                            result.getString("PlanName"),
                            result.getInt("DurationMonths"),
                            result.getDouble("Price")
                    ));
                }
            }
            return records;
        });
    }

    public static List<Member> loadMembers() {
        return withConnection(connection -> {
            List<Member> records = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery(
                         "SELECT RecordKey, MemberId, FullName, Phone, Email, "
                                 + "PlanName, StartDate, ExpirationDate FROM Members")) {
                while (result.next()) {
                    Member member = new Member(
                            result.getString("MemberId"),
                            UUID.fromString(result.getString("RecordKey")),
                            result.getString("FullName"),
                            result.getString("Phone"),
                            result.getString("Email"),
                            result.getString("PlanName")
                    );
                    Timestamp startDate = result.getTimestamp("StartDate");
                    Timestamp expirationDate = result.getTimestamp("ExpirationDate");
                    member.setStartDate(startDate == null
                            ? null
                            : startDate.toLocalDateTime());
                    member.setExpirationDate(expirationDate == null
                            ? null
                            : expirationDate.toLocalDateTime());
                    records.add(member);
                }
            }
            return records;
        });
    }

    public static List<Payment> loadPayments() {
        return withConnection(connection -> {
            List<Payment> records = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery(
                         "SELECT TransactionId, MemberId, MemberKey, MemberName, "
                                 + "Amount, PaymentMethod, PaymentDate FROM Payments")) {
                while (result.next()) {
                    java.sql.Date paymentDate = result.getDate("PaymentDate");
                    records.add(new Payment(
                            result.getString("TransactionId"),
                            result.getString("MemberId"),
                            UUID.fromString(result.getString("MemberKey")),
                            result.getString("MemberName"),
                            result.getDouble("Amount"),
                            result.getString("PaymentMethod"),
                            paymentDate.toLocalDate()
                    ));
                }
            }
            return records;
        });
    }

    public static List<Attendance> loadAttendance() {
        return withConnection(connection -> {
            List<Attendance> records = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery(
                         "SELECT RecordId, MemberId, MemberKey, MemberName, "
                                 + "CheckIn, CheckOut FROM AttendanceRecords")) {
                while (result.next()) {
                    Timestamp checkIn = result.getTimestamp("CheckIn");
                    Timestamp checkOut = result.getTimestamp("CheckOut");
                    records.add(new Attendance(
                            result.getString("RecordId"),
                            result.getString("MemberId"),
                            UUID.fromString(result.getString("MemberKey")),
                            result.getString("MemberName"),
                            checkIn.toLocalDateTime(),
                            checkOut == null ? null : checkOut.toLocalDateTime()
                    ));
                }
            }
            return records;
        });
    }

    public static void savePlans(List<MembershipPlan> plans) {
        replaceAll("MembershipPlans", "INSERT INTO MembershipPlans "
                + "(PlanId, PlanName, DurationMonths, Price) VALUES (?, ?, ?, ?)",
                plans, (statement, plan) -> {
                    statement.setString(1, plan.getId());
                    statement.setString(2, plan.getName());
                    statement.setInt(3, plan.getDuration());
                    statement.setDouble(4, plan.getPrice());
                });
    }

    public static void saveMembers(List<Member> members) {
        replaceAll("Members", "INSERT INTO Members "
                + "(RecordKey, MemberId, FullName, Phone, Email, PlanName, "
                + "StartDate, ExpirationDate) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                members, (statement, member) -> {
                    statement.setString(1, member.getRecordKey().toString());
                    statement.setString(2, member.getId());
                    statement.setString(3, member.getName());
                    statement.setString(4, member.getPhone());
                    statement.setString(5, member.getEmail());
                    statement.setString(6, member.getPlan());
                    setDateTime(statement, 7, member.getStartDate());
                    setDateTime(statement, 8, member.getExpirationDate());
                });
    }

    public static void savePayments(List<Payment> payments) {
        replaceAll("Payments", "INSERT INTO Payments "
                + "(TransactionId, MemberId, MemberKey, MemberName, Amount, "
                + "PaymentMethod, PaymentDate) VALUES (?, ?, ?, ?, ?, ?, ?)",
                payments, (statement, payment) -> {
                    statement.setString(1, payment.getId());
                    statement.setString(2, payment.getMemberId());
                    statement.setString(3, payment.getMemberKey().toString());
                    statement.setString(4, payment.getMemberName());
                    statement.setDouble(5, payment.getAmount());
                    statement.setString(6, payment.getMethod());
                    statement.setDate(7, java.sql.Date.valueOf(payment.getDate()));
                });
    }

    public static void saveAttendance(List<Attendance> attendance) {
        replaceAll("AttendanceRecords", "INSERT INTO AttendanceRecords "
                + "(RecordId, MemberId, MemberKey, MemberName, CheckIn, CheckOut) "
                + "VALUES (?, ?, ?, ?, ?, ?)",
                attendance, (statement, record) -> {
                    statement.setString(1, record.getId());
                    statement.setString(2, record.getMemberId());
                    statement.setString(3, record.getMemberKey().toString());
                    statement.setString(4, record.getMemberName());
                    setDateTime(statement, 5, record.getCheckIn());
                    setDateTime(statement, 6, record.getCheckOut());
                });
    }

    public static String getSetting(String key, String defaultValue) {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT SettingValue FROM AppSettings WHERE SettingKey = ?")) {
                statement.setString(1, key);
                try (ResultSet result = statement.executeQuery()) {
                    return result.next() ? result.getString("SettingValue") : defaultValue;
                }
            }
        });
    }

    public static void putSetting(String key, String value) {
        putSettings(Map.of(key, value));
    }

    public static void putSettings(Map<String, String> settings) {
        withConnection(connection -> {
            connection.setAutoCommit(false);
            try {
                for (Map.Entry<String, String> setting : settings.entrySet()) {
                    try (PreparedStatement update = connection.prepareStatement(
                            "UPDATE AppSettings SET SettingValue = ? WHERE SettingKey = ?")) {
                        update.setString(1, setting.getValue());
                        update.setString(2, setting.getKey());
                        if (update.executeUpdate() == 0) {
                            try (PreparedStatement insert = connection.prepareStatement(
                                    "INSERT INTO AppSettings (SettingKey, SettingValue) "
                                            + "VALUES (?, ?)")) {
                                insert.setString(1, setting.getKey());
                                insert.setString(2, setting.getValue());
                                insert.executeUpdate();
                            }
                        }
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
            return null;
        });
    }

    public static void clearSettings() {
        withConnection(connection -> {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate(
                        "DELETE FROM AppSettings WHERE SettingKey <> 'defaultPlansCreated'"
                );
            }
            return null;
        });
    }

    private static void createTableIfMissing(Connection connection, String tableName,
                                             String createSql) throws SQLException {
        try (ResultSet tables = connection.getMetaData().getTables(
                null, null, tableName, new String[]{"TABLE"})) {
            if (!tables.next()) {
                try (Statement statement = connection.createStatement()) {
                    statement.executeUpdate(createSql);
                }
            }
        }
    }

    private static String normalizeUsername(String username) {
        return username.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private static PasswordDigest hashPassword(char[] password) {
        byte[] salt = new byte[PASSWORD_SALT_BYTES];
        SECURE_RANDOM.nextBytes(salt);
        return new PasswordDigest(
                Base64.getEncoder().encodeToString(derivePassword(password, salt)),
                Base64.getEncoder().encodeToString(salt)
        );
    }

    private static byte[] derivePassword(char[] password, byte[] salt) {
        PBEKeySpec specification = new PBEKeySpec(
                password, salt, PASSWORD_ITERATIONS, PASSWORD_KEY_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(specification)
                    .getEncoded();
        } catch (Exception exception) {
            throw new DatabaseException("Could not verify the account password.", exception);
        } finally {
            specification.clearPassword();
        }
    }

    private static <T> void replaceAll(String tableName, String insertSql,
                                       List<T> records, RecordBinder<T> binder) {
        withConnection(connection -> {
            connection.setAutoCommit(false);
            try (Statement delete = connection.createStatement()) {
                delete.executeUpdate("DELETE FROM " + tableName);
                try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
                    for (T record : records) {
                        binder.bind(insert, record);
                        insert.executeUpdate();
                    }
                }
                connection.commit();
                return null;
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        });
    }

    private static void setDateTime(PreparedStatement statement, int index,
                                   LocalDateTime value) throws SQLException {
        if (value == null) {
            statement.setNull(index, java.sql.Types.TIMESTAMP);
        } else {
            statement.setTimestamp(index, Timestamp.valueOf(value));
        }
    }

    private static void rollback(Connection connection, Throwable failure) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
        }
    }

    private static <T> T withConnection(SqlOperation<T> operation) {
        initialize();
        try (Connection connection = DriverManager.getConnection(
                "jdbc:ucanaccess://" + DATABASE_PATH.toString().replace('\\', '/'))) {
            return operation.execute(connection);
        } catch (SQLException exception) {
            throw new DatabaseException(
                    "Access database operation failed at " + DATABASE_PATH,
                    exception
            );
        }
    }

    private record PasswordDigest(String hash, String salt) {
    }

    @FunctionalInterface
    private interface SqlOperation<T> {
        T execute(Connection connection) throws SQLException;
    }

    @FunctionalInterface
    private interface RecordBinder<T> {
        void bind(PreparedStatement statement, T record) throws SQLException;
    }
}
