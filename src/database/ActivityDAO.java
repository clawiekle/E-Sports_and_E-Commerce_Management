package database;

import dsa.SinglyLinkedList;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Simple persistent activity feed shown in "Recent Activity" on the admin dashboard. */
public class ActivityDAO {

    public void log(String message) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("INSERT INTO activity_log (message) VALUES (?)")) {
            ps.setString(1, message);
            ps.executeUpdate();
        }
    }

    /** Activity types written by logUser (shown in Reports > User Activities). */
    public static final String LOGIN = "LOGIN", LOGOUT = "LOGOUT", REGISTER = "REGISTER",
            PURCHASE = "PURCHASE", TOKENS = "TOKENS";

    /**
     * Logs something a user did. Also writes the normal "Recent Activity" message
     * ("username: details") so the admin dashboard feed shows it too.
     */
    public void logUser(model.User user, String type, String details) throws SQLException {
        String message = user.getUsername() + ": " + details;
        if (message.length() > 255) message = message.substring(0, 255);
        Connection conn = DatabaseConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO activity_log (message, userID, username, role, activity_type) VALUES (?, ?, ?, ?, ?)")) {
            ps.setString(1, message);
            ps.setInt(2, user.getUserId());
            ps.setString(3, user.getUsername());
            ps.setString(4, user.getRole());
            ps.setString(5, type);
            ps.executeUpdate();
        }
    }

    /** Same as logUser but never throws: a logging problem must not break login, checkout, etc. */
    public void logUserQuietly(model.User user, String type, String details) {
        try {
            logUser(user, type, details);
        } catch (SQLException ignored) {
        }
    }

    /** Newest first, each line formatted like "Sep 29, 3:05 PM  -  Team "X" was added". */
    public SinglyLinkedList recent(int limit) throws SQLException {
        String sql = "SELECT message, DATE_FORMAT(created_at, '%b %e, %l:%i %p') AS t " +
                "FROM activity_log ORDER BY logID DESC LIMIT ?";
        SinglyLinkedList lines = new SinglyLinkedList();
        Connection conn = DatabaseConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lines.add(rs.getString("t") + "  -  " + rs.getString("message"));
                }
            }
        }
        return lines;
    }

    /**
     * One fan's own activity of the given types, newest first. Each row is
     * {date text, type, details, ISO timestamp} where details drops the "username: " prefix.
     */
    public SinglyLinkedList forUser(int userId, String... types) throws SQLException {
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < types.length; i++) in.append(i == 0 ? "?" : ", ?");
        String sql = "SELECT message, username, activity_type, DATE_FORMAT(created_at, '%b %e, %Y \u2022 %l:%i %p') AS t, created_at " +
                "FROM activity_log WHERE userID = ? AND activity_type IN (" + in + ") ORDER BY logID DESC LIMIT 500";
        SinglyLinkedList rows = new SinglyLinkedList();
        Connection conn = DatabaseConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            for (int i = 0; i < types.length; i++) ps.setString(i + 2, types[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String msg = rs.getString("message");
                    String prefix = rs.getString("username") + ": ";
                    if (msg != null && msg.startsWith(prefix)) msg = msg.substring(prefix.length());
                    java.sql.Timestamp at = rs.getTimestamp("created_at");
                    rows.add(new String[]{rs.getString("t"), rs.getString("activity_type"), msg,
                            at == null ? "" : at.toLocalDateTime().toString()});
                }
            }
        }
        return rows;
    }
}