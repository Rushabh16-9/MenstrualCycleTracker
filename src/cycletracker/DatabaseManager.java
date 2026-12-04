package cycletracker;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class DatabaseManager {

    private static final Path CONFIG_FILE = Paths.get("db.properties");
    private static final Path LEGACY_CSV = Paths.get("cycle_history.csv");

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/menstrual_cycle_tracker?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";

    private static boolean initialized = false;

    private static Properties loadConfig() {
        Properties props = new Properties();
        props.setProperty("db.url", DEFAULT_URL);
        props.setProperty("db.user", DEFAULT_USER);
        props.setProperty("db.password", DEFAULT_PASSWORD);

        if (Files.exists(CONFIG_FILE)) {
            try (InputStream in = Files.newInputStream(CONFIG_FILE)) {
                props.load(in);
            } catch (IOException ignored) {
            }
        } else {
            saveConfig(props);
        }
        return props;
    }

    private static void saveConfig(Properties props) {
        try (OutputStream out = Files.newOutputStream(CONFIG_FILE)) {
            props.store(out, "MySQL Database Configuration");
        } catch (IOException ignored) {
        }
    }

    public static String getDbUrl() {
        return loadConfig().getProperty("db.url", DEFAULT_URL);
    }

    public static String getDbUser() {
        return loadConfig().getProperty("db.user", DEFAULT_USER);
    }

    public static synchronized void updateCredentials(String url, String user, String password) {
        Properties props = loadConfig();
        props.setProperty("db.url", url != null && !url.trim().isEmpty() ? url.trim() : DEFAULT_URL);
        props.setProperty("db.user", user != null && !user.trim().isEmpty() ? user.trim() : DEFAULT_USER);
        props.setProperty("db.password", password != null ? password : "");
        saveConfig(props);
        initialized = false;
    }

    public static Connection getConnection() throws SQLException {
        Properties props = loadConfig();
        return DriverManager.getConnection(
                props.getProperty("db.url", DEFAULT_URL),
                props.getProperty("db.user", DEFAULT_USER),
                props.getProperty("db.password", DEFAULT_PASSWORD)
        );
    }

    public static synchronized void initialize() throws SQLException {
        if (initialized) {
            return;
        }
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS users ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "username VARCHAR(50) NOT NULL UNIQUE, "
                    + "full_name VARCHAR(100) NOT NULL, "
                    + "password_hash VARCHAR(64) NOT NULL, "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)"
            );
            stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS cycles ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "user_id INT NOT NULL, "
                    + "start_date DATE NOT NULL, "
                    + "cycle_length INT NOT NULL, "
                    + "period_duration INT NOT NULL, "
                    + "symptoms VARCHAR(150) NOT NULL, "
                    + "pregnant BOOLEAN NOT NULL DEFAULT FALSE, "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE)"
            );
            stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS pregnancy_checkups ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "user_id INT NOT NULL, "
                    + "checkup_date DATE NOT NULL, "
                    + "week INT NOT NULL, "
                    + "weight_kg VARCHAR(20) NOT NULL, "
                    + "notes VARCHAR(255) NOT NULL, "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE)"
            );

            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM users")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    User demo = insertUser(conn, "demo", "Demo User", "demo123");
                    migrateLegacyCsv(conn, demo.getId());
                }
            }
            initialized = true;
        }
    }

    private static void migrateLegacyCsv(Connection conn, int demoUserId) {
        if (!Files.exists(LEGACY_CSV)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(LEGACY_CSV, StandardCharsets.UTF_8);
            for (String line : lines) {
                if (!line.trim().isEmpty()) {
                    CycleRecord r = CycleRecord.fromCsvRow(line);
                    insertCycle(conn, demoUserId, r);
                }
            }
        } catch (Exception ignored) {
        }
    }

    public static User authenticate(String username, String password) throws SQLException {
        initialize();
        if (username == null || password == null) {
            return null;
        }
        String cleanUser = username.trim().toLowerCase();
        String hash = hashPassword(password);
        String sql = "SELECT id, username, full_name, password_hash FROM users WHERE username = ? AND password_hash = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cleanUser);
            ps.setString(2, hash);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new User(
                            rs.getInt("id"),
                            rs.getString("username"),
                            rs.getString("full_name"),
                            rs.getString("password_hash")
                    );
                }
            }
        }
        return null;
    }

    public static User registerUser(String username, String fullName, String password) throws SQLException {
        initialize();
        String cleanUser = username != null ? username.trim().toLowerCase() : "";
        String cleanName = fullName != null ? fullName.trim() : "";

        if (cleanUser.isEmpty() || cleanName.isEmpty() || password == null || password.isEmpty()) {
            throw new IllegalArgumentException("All fields are required.");
        }
        if (cleanUser.length() < 3) {
            throw new IllegalArgumentException("Username must be at least 3 characters.");
        }
        if (password.length() < 4) {
            throw new IllegalArgumentException("Password must be at least 4 characters.");
        }

        try (Connection conn = getConnection()) {
            String checkSql = "SELECT id FROM users WHERE username = ?";
            try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                ps.setString(1, cleanUser);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        throw new IllegalArgumentException("Username '" + cleanUser + "' already exists.");
                    }
                }
            }
            return insertUser(conn, cleanUser, cleanName, password);
        }
    }

    private static User insertUser(Connection conn, String username, String fullName, String password) throws SQLException {
        String hash = hashPassword(password);
        String sql = "INSERT INTO users (username, full_name, password_hash) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, fullName);
            ps.setString(3, hash);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return new User(keys.getInt(1), username, fullName, hash);
                }
            }
        }
        throw new SQLException("Failed to create user.");
    }

    public static List<CycleRecord> getCyclesForUser(int userId) throws SQLException {
        initialize();
        List<CycleRecord> result = new ArrayList<>();
        String sql = "SELECT start_date, cycle_length, period_duration, symptoms, pregnant "
                + "FROM cycles WHERE user_id = ? ORDER BY id ASC";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDate date = rs.getDate("start_date").toLocalDate();
                    int cycleLen = rs.getInt("cycle_length");
                    int periodDur = rs.getInt("period_duration");
                    String symp = rs.getString("symptoms");
                    boolean pregnant = rs.getBoolean("pregnant");
                    result.add(new CycleRecord(date, cycleLen, periodDur, symp, pregnant));
                }
            }
        }
        return result;
    }

    public static void addCycleForUser(int userId, CycleRecord record) throws SQLException {
        initialize();
        try (Connection conn = getConnection()) {
            insertCycle(conn, userId, record);
        }
    }

    private static void insertCycle(Connection conn, int userId, CycleRecord record) throws SQLException {
        String sql = "INSERT INTO cycles (user_id, start_date, cycle_length, period_duration, symptoms, pregnant) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setDate(2, Date.valueOf(record.getStartDate()));
            ps.setInt(3, record.getCycleLength());
            ps.setInt(4, record.getPeriodDuration());
            ps.setString(5, record.getSymptoms());
            ps.setBoolean(6, record.isPregnant());
            ps.executeUpdate();
        }
    }

    public static void clearCyclesForUser(int userId) throws SQLException {
        initialize();
        String sql = "DELETE FROM cycles WHERE user_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    public static List<PregnancyCheckup> getCheckupsForUser(int userId) throws SQLException {
        initialize();
        List<PregnancyCheckup> result = new ArrayList<>();
        String sql = "SELECT id, checkup_date, week, weight_kg, notes "
                + "FROM pregnancy_checkups WHERE user_id = ? ORDER BY id ASC";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new PregnancyCheckup(
                            rs.getInt("id"),
                            userId,
                            rs.getDate("checkup_date").toLocalDate(),
                            rs.getInt("week"),
                            rs.getString("weight_kg"),
                            rs.getString("notes")
                    ));
                }
            }
        }
        return result;
    }

    public static PregnancyCheckup addCheckupForUser(
            int userId, LocalDate date, int week, String weightKg, String notes) throws SQLException {
        initialize();
        String sql = "INSERT INTO pregnancy_checkups (user_id, checkup_date, week, weight_kg, notes) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setDate(2, Date.valueOf(date));
            ps.setInt(3, week);
            ps.setString(4, weightKg != null ? weightKg.trim() : "");
            ps.setString(5, notes != null ? notes.trim() : "");
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return new PregnancyCheckup(keys.getInt(1), userId, date, week, weightKg, notes);
                }
            }
        }
        throw new SQLException("Failed to save pregnancy checkup.");
    }

    public static void clearCheckupsForUser(int userId) throws SQLException {
        initialize();
        String sql = "DELETE FROM pregnancy_checkups WHERE user_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    private static String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }
}
