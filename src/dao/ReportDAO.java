package dao;

import model.report.MerchandiseReport;
import model.report.UserActivityReport;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ReportDAO {

    private static final String DB_URL = "jdbc:mysql://localhost:3306/esports_db";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "";

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

    public MerchandiseReport fetchMerchandiseReport() throws SQLException {
        MerchandiseReport report = new MerchandiseReport();

        try (Connection conn = getConnection()) {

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

    public UserActivityReport fetchUserActivityReport(String timeRange, String searchQuery) throws SQLException {
        UserActivityReport report = new UserActivityReport();
        String search = (searchQuery == null) ? "" : searchQuery.trim();

        // Fixed strings only (never user input), so safe to concatenate.
        String dateClause;
        switch (timeRange == null ? "All Time" : timeRange) {
            case "Today":      dateClause = " AND a.created_at >= CURDATE() "; break;
            case "This Week":  dateClause = " AND a.created_at >= DATE_SUB(CURDATE(), INTERVAL 7 DAY) "; break;
            case "This Month": dateClause = " AND a.created_at >= DATE_SUB(CURDATE(), INTERVAL 1 MONTH) "; break;
            default:           dateClause = ""; break;
        }

        String activitySql =
                "SELECT a.created_at, u.username, a.action_type, a.details, a.category " +
                        "FROM activity_logs a " +
                        "JOIN users u ON a.user_id = u.user_id " +
                        "WHERE (? = '' OR u.username LIKE ? OR a.details LIKE ? OR a.action_type LIKE ?) " +
                        dateClause +
                        "ORDER BY a.created_at DESC";

        try (Connection conn = getConnection()) {

            List<Object[]> activities = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(activitySql)) {
                String like = "%" + search + "%";
                ps.setString(1, search);
                ps.setString(2, like);
                ps.setString(3, like);
                ps.setString(4, like);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        activities.add(new Object[]{
                                rs.getTimestamp("created_at"),
                                rs.getString("username"),
                                rs.getString("action_type"),
                                rs.getString("details"),
                                rs.getString("category")
                        });
                    }
                }
            }
            report.setRecentActivities(activities);

            String fansSql =
                    "SELECT u.full_name, u.username, t.team_name, u.status " +
                            "FROM users u " +
                            "LEFT JOIN teams t ON u.favorite_team_id = t.team_id " +
                            "WHERE u.role = 'Fan' ORDER BY u.user_id DESC";

            List<Object[]> fans = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(fansSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String profile = rs.getString("full_name") + " (@" + rs.getString("username") + ")";
                    String affinity = rs.getString("team_name") != null ? rs.getString("team_name") : "—";
                    fans.add(new Object[]{
                            profile,
                            affinity,
                            "—",
                            rs.getString("status")
                    });
                }
            }
            report.setRegisteredFans(fans);

            String txSql =
                    "SELECT tx.transaction_code, u.username, tx.tx_type, tx.payment_method, tx.details, tx.amount, tx.status " +
                            "FROM transactions tx " +
                            "JOIN users u ON tx.user_id = u.user_id " +
                            "ORDER BY tx.created_at DESC";

            List<Object[]> transactions = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(txSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    transactions.add(new Object[]{
                            rs.getString("transaction_code"),
                            "@" + rs.getString("username"),
                            rs.getString("tx_type"),
                            rs.getString("payment_method"),
                            rs.getString("details"),
                            String.format("P%.2f", rs.getDouble("amount")),
                            rs.getString("status")
                    });
                }
            }
            report.setTransactions(transactions);

            String purchaseSql =
                    "SELECT o.order_code, u.username, o.item_summary, o.delivery_info, o.total_amount, o.status " +
                            "FROM orders o " +
                            "JOIN users u ON o.user_id = u.user_id " +
                            "ORDER BY o.created_at DESC";

            List<Object[]> purchases = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(purchaseSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    purchases.add(new Object[]{
                            rs.getString("order_code"),
                            "@" + rs.getString("username"),
                            rs.getString("item_summary"),
                            rs.getString("delivery_info"),
                            String.format("P%.2f", rs.getDouble("total_amount")),
                            rs.getString("status")
                    });
                }
            }
            report.setMerchandisePurchases(purchases);
        }

        return report;
    }
}