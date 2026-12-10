package database;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Which teams each fan supports (5 tokens per team, once per team), saved in fan_support_table.
 * The table is created the first time this class is used, so no setup step is needed.
 */
public class FanSupportDAO {

    private static boolean tableReady = false;

    private Connection conn() throws SQLException {
        Connection c = DatabaseConnection.getConnection();
        if (!tableReady) {
            try (Statement st = c.createStatement()) {
                st.executeUpdate("CREATE TABLE IF NOT EXISTS fan_support_table (" +
                        "userID INT NOT NULL, " +
                        "teamID INT NOT NULL, " +
                        "supported_at DATETIME DEFAULT CURRENT_TIMESTAMP, " +
                        "PRIMARY KEY (userID, teamID))");
            }
            tableReady = true;
        }
        return c;
    }

    /** True when the fan already supports this team. */
    public boolean isSupported(int userId, int teamId) throws SQLException {
        try (PreparedStatement ps = conn().prepareStatement(
                "SELECT 1 FROM fan_support_table WHERE userID = ? AND teamID = ?")) {
            ps.setInt(1, userId);
            ps.setInt(2, teamId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    /** Saves the support (ignored if it already exists). */
    public void add(int userId, int teamId) throws SQLException {
        try (PreparedStatement ps = conn().prepareStatement(
                "INSERT IGNORE INTO fan_support_table (userID, teamID) VALUES (?, ?)")) {
            ps.setInt(1, userId);
            ps.setInt(2, teamId);
            ps.executeUpdate();
        }
    }

    /** Names of the teams this fan supports, newest first. */
    public List<String> teamNames(int userId) throws SQLException {
        List<String> names = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(
                "SELECT t.team_name FROM fan_support_table s JOIN team_table t ON t.teamID = s.teamID " +
                        "WHERE s.userID = ? ORDER BY s.supported_at DESC")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) names.add(rs.getString(1));
            }
        }
        return names;
    }

    /** {number of orders, number of items bought} for the fan's dashboard. */
    public int[] orderTotals(int userId) throws SQLException {
        try (PreparedStatement ps = conn().prepareStatement(
                "SELECT COUNT(DISTINCT o.orderID), COALESCE(SUM(oi.quantity), 0) " +
                        "FROM orders_table o LEFT JOIN order_items_table oi ON oi.orderID = o.orderID WHERE o.userID = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new int[]{rs.getInt(1), rs.getInt(2)} : new int[]{0, 0};
            }
        }
    }
}