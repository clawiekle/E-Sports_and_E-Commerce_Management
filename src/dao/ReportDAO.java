package dao;

import model.report.MerchandiseReport;
import model.report.TournamentReport;
import model.report.UserActivityReport;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ReportDAO {

    private static final String DB_URL  = "jdbc:mysql://localhost:3306/esports_db";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "";

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

    public TournamentReport fetchTournamentReport() throws SQLException {
        TournamentReport report = new TournamentReport();

        try (Connection conn = getConnection()) {
            // 1. Summary KPIs (Latest tournament)
            String summarySql =
                    "SELECT t.format, " +
                            "(SELECT COUNT(*) FROM teams) AS total_teams, " +
                            "(SELECT COUNT(*) FROM matches WHERE status = 'Completed') AS total_matches " +
                            "FROM tournaments t ORDER BY t.tournament_id DESC LIMIT 1";

            try (PreparedStatement ps = conn.prepareStatement(summarySql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    report.setTournamentFormat(rs.getString("format"));
                    report.setTotalTeams(rs.getInt("total_teams"));
                    report.setTotalMatches(rs.getInt("total_matches"));
                }
            }

            // 2. Tournament Standings
            String standingSql =
                    "SELECT tm.team_name, " +
                            "SUM(CASE WHEN m.winner_id = tm.team_id THEN 1 ELSE 0 END) AS wins, " +
                            "SUM(CASE WHEN (m.team1_id = tm.team_id OR m.team2_id = tm.team_id) " +
                            "         AND m.winner_id IS NOT NULL AND m.winner_id <> tm.team_id THEN 1 ELSE 0 END) AS losses, " +
                            "COUNT(m.match_id) AS matches_done " +
                            "FROM teams tm " +
                            "LEFT JOIN matches m ON tm.team_id IN (m.team1_id, m.team2_id) AND m.status = 'Completed' " +
                            "GROUP BY tm.team_id, tm.team_name " +
                            "ORDER BY wins DESC, losses ASC";

            List<Object[]> standings = new ArrayList<>();
            int rank = 1;
            try (PreparedStatement ps = conn.prepareStatement(standingSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String teamName = rs.getString("team_name");
                    if (rank == 1) {
                        report.setChampion(teamName);
                    }
                    standings.add(new Object[]{
                            rank++,
                            teamName,
                            rs.getInt("wins"),
                            rs.getInt("losses"),
                            rs.getInt("matches_done")
                    });
                }
            }
            report.setStandings(standings);

            // 3. Match Results
            String matchSql =
                    "SELECT m.match_date, m.round_name, t1.team_name AS team1, m.team1_score, " +
                            "m.team2_score, t2.team_name AS team2, m.status " +
                            "FROM matches m " +
                            "JOIN teams t1 ON m.team1_id = t1.team_id " +
                            "JOIN teams t2 ON m.team2_id = t2.team_id " +
                            "ORDER BY m.match_date DESC";

            List<Object[]> matches = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(matchSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    matches.add(new Object[]{
                            rs.getString("match_date"),
                            rs.getString("round_name"),
                            rs.getString("team1"),
                            rs.getInt("team1_score") + "-" + rs.getInt("team2_score"),
                            rs.getString("team2"),
                            rs.getString("status")
                    });
                }
            }
            report.setMatchResults(matches);
        }
        return report;
    }

    public MerchandiseReport fetchMerchandiseReport() throws SQLException {
        MerchandiseReport report = new MerchandiseReport();

        try (Connection conn = getConnection()) {
            // Inventory & Stocks
            String invSql =
                    "SELECT item_name, category, price, stock_quantity " +
                            "FROM merchandise ORDER BY item_name ASC";

            List<Object[]> invRows = new ArrayList<>();
            int totalAvail = 0;
            double stockValue = 0.0;

            try (PreparedStatement ps = conn.prepareStatement(invSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String name = rs.getString("item_name");
                    String category = rs.getString("category");
                    double price = rs.getDouble("price");
                    int stock = rs.getInt("stock_quantity");
                    String status = stock > 0 ? "In Stock" : "Out of Stock";

                    totalAvail += stock;
                    stockValue += (price * stock);

                    invRows.add(new Object[]{
                            name, category, String.format("P%.2f", price),
                            stock, 0, stock + " left", status
                    });
                }
            }

            report.setInventoryRows(invRows);
            report.setTotalAvailableUnits(totalAvail);
            report.setTotalStartingUnits(totalAvail);
            report.setTotalStockValue(stockValue);
        }
        return report;
    }

    public UserActivityReport fetchUserActivityReport() throws SQLException {
        UserActivityReport report = new UserActivityReport();

        try (Connection conn = getConnection()) {
            String countSql =
                    "SELECT " +
                            "(SELECT COUNT(*) FROM teams) AS reg_teams, " +
                            "(SELECT COUNT(*) FROM users WHERE role = 'Fan') AS reg_fans";

            try (PreparedStatement ps = conn.prepareStatement(countSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    report.setRegisteredTeams(rs.getInt("reg_teams"));
                    report.setRegisteredFans(rs.getInt("reg_fans"));
                }
            }

            String logSql =
                    "SELECT u.username, u.role, a.action_type, a.details, a.created_at " +
                            "FROM activity_logs a " +
                            "JOIN users u ON a.user_id = u.user_id " +
                            "ORDER BY a.created_at DESC";

            List<Object[]> logs = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(logSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    logs.add(new Object[]{
                            rs.getString("username"),
                            rs.getString("role"),
                            rs.getString("action_type"),
                            rs.getString("details"),
                            rs.getTimestamp("created_at")
                    });
                }
            }
            report.setActivityLogs(logs);
        }
        return report;
    }
}