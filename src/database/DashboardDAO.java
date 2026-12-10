package database;

import dsa.SinglyLinkedList;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DashboardDAO {

    public int countTeams() throws SQLException { return scalar("SELECT COUNT(*) FROM team_table"); }
    public int countTournaments() throws SQLException { return scalar("SELECT COUNT(*) FROM tournament_table"); }
    public int countMatches() throws SQLException { return scalar("SELECT COUNT(*) FROM match_table"); }

    /** Latest tournaments as one-line summaries: "Name - Game (registered/max teams)". */
    public SinglyLinkedList tournamentSummaries(int limit) throws SQLException {
        String sql = "SELECT tr.tournament_name, g.game_name, tr.max_teams, " +
                "(SELECT COUNT(*) FROM tournament_teams_table tt WHERE tt.tournamentID = tr.tournamentID) AS registered " +
                "FROM tournament_table tr JOIN games_table g ON tr.gameID = g.gameID " +
                "ORDER BY tr.tournamentID DESC LIMIT " + limit;
        SinglyLinkedList lines = new SinglyLinkedList();
        Connection conn = DatabaseConnection.getConnection();
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                lines.add(rs.getString("tournament_name") + "  -  " + rs.getString("game_name")
                        + " (" + rs.getInt("registered") + "/" + rs.getInt("max_teams") + " teams)");
            }
        }
        return lines;
    }

    /**
     * Newest tournaments for the "Tournament Created" card. Each row:
     * {name, game, registered teams, max teams, status label, start date-time (LocalDateTime or null)}.
     */
    public java.util.List<Object[]> createdTournaments(int limit) throws SQLException {
        String sql = "SELECT tr.tournament_name, g.game_name, tr.max_teams, tr.status, tr.start_datetime, " +
                "(SELECT COUNT(*) FROM tournament_teams_table tt WHERE tt.tournamentID = tr.tournamentID) AS registered " +
                "FROM tournament_table tr JOIN games_table g ON tr.gameID = g.gameID " +
                "ORDER BY tr.tournamentID DESC LIMIT " + limit;
        java.util.List<Object[]> rows = new java.util.ArrayList<>();
        Connection conn = DatabaseConnection.getConnection();
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String status = rs.getString("status");
                status = status == null ? "Upcoming" : status.charAt(0) + status.substring(1).toLowerCase();
                java.sql.Timestamp start = rs.getTimestamp("start_datetime");
                rows.add(new Object[]{rs.getString("tournament_name"), rs.getString("game_name"),
                        rs.getInt("registered"), rs.getInt("max_teams"), status,
                        start == null ? null : start.toLocalDateTime()});
            }
        }
        return rows;
    }

    /**
     * Latest rows of the activity log for the "Recent Activity" card. Each row:
     * {time (LocalDateTime), who ("Admin" or the username), what happened, type label for the pill}.
     */
    public java.util.List<Object[]> recentActivity(int limit) throws SQLException {
        String sql = "SELECT created_at, username, role, activity_type, message FROM activity_log " +
                "ORDER BY logID DESC LIMIT " + limit;
        java.util.List<Object[]> rows = new java.util.ArrayList<>();
        Connection conn = DatabaseConnection.getConnection();
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String user = rs.getString("username");
                String role = rs.getString("role");
                String type = rs.getString("activity_type");
                String msg = rs.getString("message");
                if (user != null && msg != null && msg.startsWith(user + ": ")) msg = msg.substring(user.length() + 2);
                boolean admin = user == null || "ADMIN".equalsIgnoreCase(role);
                java.sql.Timestamp at = rs.getTimestamp("created_at");
                rows.add(new Object[]{at == null ? null : at.toLocalDateTime(),
                        user == null ? "Admin" : user, msg == null ? "" : msg, typeLabel(type, msg, admin)});
            }
        }
        return rows;
    }

    /** Pill text for an activity: Login, Logout, Sign Up, Token Earned / Spent, Purchase, or what the admin changed. */
    private static String typeLabel(String type, String message, boolean admin) {
        if ("LOGIN".equals(type)) return "Login";
        if ("LOGOUT".equals(type)) return "Logout";
        if ("REGISTER".equals(type)) return "Sign Up";
        if ("PURCHASE".equals(type)) return "Purchase";
        if ("TOKENS".equals(type)) return message != null && message.contains("-") ? "Token Spent" : "Token Earned";
        String m = ((type == null ? "" : type) + " " + (message == null ? "" : message)).toLowerCase();
        if (m.contains("tournament")) return "Tournament";
        if (m.contains("match") || m.contains("result") || m.contains("score") || m.matches(".*\\d+\\s*-\\s*\\d+.*")) return "Match";
        if (m.contains("team") || m.contains("player")) return "Team";
        if (m.contains("merch") || m.contains("product") || m.contains("stock")) return "Merchandise";
        return admin ? "Admin" : "Fan";
    }

    /** Sum of every order placed by fans (all time). */
    public java.math.BigDecimal totalSales() throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COALESCE(SUM(total), 0) FROM orders_table")) {
            return rs.next() ? rs.getBigDecimal(1) : java.math.BigDecimal.ZERO;
        }
    }

    public int countOrders() throws SQLException { return scalar("SELECT COUNT(*) FROM orders_table"); }

    /** Upcoming and ongoing tournaments (what the dashboard card says it counts). */
    public int countActiveTournaments() throws SQLException {
        return scalar("SELECT COUNT(*) FROM tournament_table WHERE status IN ('UPCOMING', 'ONGOING')");
    }

    private int scalar(String sql) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}