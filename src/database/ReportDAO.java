package database;

import model.report.MerchandiseReport;
import model.report.UserActivityReport;

import java.math.BigDecimal;
import java.sql.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Merchandise and User Activity reports, read from the real tables the app writes to:
 * user_table, activity_log (logins, logouts, sign-ups, tokens, purchases, admin actions),
 * merchandise_table, categories_table, team_table, orders_table and order_items_table.
 * So everything a fan or the admin does shows up here.
 */
public class ReportDAO {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a", Locale.US);

    private Connection conn() throws SQLException {
        return DatabaseConnection.getConnection();   // the app's shared connection (do not close it)
    }

    private static String orderNo(Timestamp created, int orderID) {
        int year = created == null ? java.time.Year.now().getValue() : created.toLocalDateTime().getYear();
        return String.format("ES-%d-%05d", year, orderID);
    }

    private static String when(Timestamp t) {
        return t == null ? "" : t.toLocalDateTime().format(WHEN);
    }

    private static String peso(BigDecimal v) {
        return String.format("P%,.2f", v == null ? 0.0 : v.doubleValue());
    }

    // ================================================================== merchandise

    public MerchandiseReport fetchMerchandiseReport() throws SQLException {
        MerchandiseReport report = new MerchandiseReport();
        Connection conn = conn();

        // inventory: every product the admin added, with how many fans bought (all time and today)
        String invSql = "SELECT m.merchID, m.merch_name, t.team_name, COALESCE(c.category_name, 'Uncategorized') AS category, " +
                "m.price, m.stock_quantity, " +
                "COALESCE((SELECT SUM(oi.quantity) FROM order_items_table oi WHERE oi.merchID = m.merchID), 0) AS sold_all, " +
                "COALESCE((SELECT SUM(oi.quantity) FROM order_items_table oi JOIN orders_table o ON o.orderID = oi.orderID " +
                "          WHERE oi.merchID = m.merchID AND DATE(o.created_at) = CURDATE()), 0) AS sold_today " +
                "FROM merchandise_table m JOIN team_table t ON t.teamID = m.teamID " +
                "LEFT JOIN categories_table c ON c.categoryID = m.categoryID " +
                "ORDER BY t.team_name, m.merch_name";
        List<Object[]> inv = new ArrayList<>();
        int available = 0, starting = 0;
        double stockValue = 0;
        try (PreparedStatement ps = conn.prepareStatement(invSql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int stock = rs.getInt("stock_quantity");
                int soldAll = rs.getInt("sold_all");
                BigDecimal price = rs.getBigDecimal("price");
                available += stock;
                starting += stock + soldAll;
                stockValue += price.doubleValue() * stock;
                String status = stock == 0 ? "Out of Stock" : stock <= 5 ? "Low Stock" : "In Stock";
                inv.add(new Object[]{rs.getString("merch_name") + " (" + rs.getString("team_name") + ")",
                        rs.getString("category"), peso(price), stock + soldAll, rs.getInt("sold_today"),
                        stock + " left", status});
            }
        }
        report.setInventoryRows(inv);
        report.setTotalAvailableUnits(available);
        report.setTotalStartingUnits(starting);
        report.setTotalStockValue(stockValue);

        // top movers: products ranked by units fans bought
        String moverSql = "SELECT oi.merch_name, COALESCE(c.category_name, '—') AS category, " +
                "MAX(oi.unit_price) AS unit_price, SUM(oi.quantity) AS units, SUM(oi.quantity * oi.unit_price) AS revenue " +
                "FROM order_items_table oi LEFT JOIN merchandise_table m ON m.merchID = oi.merchID " +
                "LEFT JOIN categories_table c ON c.categoryID = m.categoryID " +
                "GROUP BY oi.merch_name, c.category_name ORDER BY units DESC, revenue DESC LIMIT 20";
        List<Object[]> movers = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(moverSql); ResultSet rs = ps.executeQuery()) {
            int rank = 1;
            while (rs.next()) {
                movers.add(new Object[]{rank++, rs.getString("merch_name"), rs.getString("category"),
                        peso(rs.getBigDecimal("unit_price")), rs.getInt("units"), peso(rs.getBigDecimal("revenue"))});
            }
        }
        report.setTopProductMovers(movers);
        report.setBestSellingItem(movers.isEmpty() ? "—" : (String) movers.get(0)[1]);

        // sales by team: revenue from fan orders, grouped by the product's team (highest first)
        String teamSql = "SELECT t.team_name, COALESCE(SUM(oi.quantity * oi.unit_price), 0) AS revenue, " +
                "COALESCE(SUM(oi.quantity), 0) AS units " +
                "FROM order_items_table oi JOIN merchandise_table m ON m.merchID = oi.merchID " +
                "JOIN team_table t ON t.teamID = m.teamID GROUP BY t.team_name ORDER BY revenue DESC";
        List<Object[]> byTeam = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(teamSql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                byTeam.add(new Object[]{rs.getString("team_name"), rs.getDouble("revenue"), rs.getInt("units")});
            }
        }
        report.setSalesByTeam(byTeam);

        // total sales today
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COALESCE(SUM(total), 0) FROM orders_table WHERE DATE(created_at) = CURDATE()");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) report.setTotalSales(rs.getDouble(1));
        }

        // recent orders placed by fans
        report.setRecentOrders(orders(conn, "", 50, true));
        return report;
    }

    /**
     * Orders with the fan's username and an item summary. withDate=true gives the Recent Orders columns
     * {order, date, username, items, total, status}; false gives Merchandise Purchases columns
     * {order, date, @user, items, delivery, total, status}.
     */
    private List<Object[]> orders(Connection conn, String extraWhere, int limit, boolean withDate) throws SQLException {
        String sql = "SELECT o.orderID, o.created_at, u.username, o.city, o.province, o.total, " +
                "GROUP_CONCAT(CONCAT(oi.merch_name, ' x', oi.quantity) ORDER BY oi.orderItemID SEPARATOR ', ') AS items " +
                "FROM orders_table o JOIN user_table u ON u.userID = o.userID " +
                "LEFT JOIN order_items_table oi ON oi.orderID = o.orderID " +
                "WHERE 1 = 1 " + extraWhere +
                " GROUP BY o.orderID, o.created_at, u.username, o.city, o.province, o.total " +
                "ORDER BY o.created_at DESC, o.orderID DESC LIMIT " + limit;
        List<Object[]> rows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Timestamp at = rs.getTimestamp("created_at");
                String no = orderNo(at, rs.getInt("orderID"));
                String items = rs.getString("items") == null ? "" : rs.getString("items");
                if (withDate) {
                    rows.add(new Object[]{no, when(at), rs.getString("username"), items,
                            peso(rs.getBigDecimal("total")), "Completed"});
                } else {
                    rows.add(new Object[]{no, when(at), "@" + rs.getString("username"), items,
                            "Delivery - " + rs.getString("city") + ", " + rs.getString("province"),
                            peso(rs.getBigDecimal("total")), "Completed"});
                }
            }
        }
        return rows;
    }

    // ================================================================== user activity

    public UserActivityReport fetchUserActivityReport(String timeRange, String searchQuery) throws SQLException {
        UserActivityReport report = new UserActivityReport();
        String search = searchQuery == null ? "" : searchQuery.trim();
        String like = "%" + search + "%";
        Connection conn = conn();

        // fixed strings only (never user input), so safe to put in the SQL
        String range;
        switch (timeRange == null ? "All Time" : timeRange) {
            case "Today":      range = " AND %s >= CURDATE() "; break;
            case "Last 7 Days":  range = " AND %s >= DATE_SUB(CURDATE(), INTERVAL 6 DAY) "; break;   // today + 6 days back
            case "Last 30 Days": range = " AND %s >= DATE_SUB(CURDATE(), INTERVAL 29 DAY) "; break;
            case "Last Year":    range = " AND %s >= DATE_SUB(CURDATE(), INTERVAL 1 YEAR) "; break;
            default:           range = ""; break;
        }

        // 1) recent activity: every fan action plus the admin's own actions (products, tournaments, results)
        String actSql = "SELECT created_at, username, role, activity_type, message FROM activity_log " +
                "WHERE (? = '' OR username LIKE ? OR message LIKE ? OR activity_type LIKE ?) " +
                (range.isEmpty() ? "" : String.format(range, "created_at")) +
                "ORDER BY logID DESC LIMIT 500";
        List<Object[]> acts = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(actSql)) {
            ps.setString(1, search);
            ps.setString(2, like);
            ps.setString(3, like);
            ps.setString(4, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String user = rs.getString("username");
                    String msg = rs.getString("message");
                    if (user != null && msg != null && msg.startsWith(user + ": ")) msg = msg.substring(user.length() + 2);
                    String type = rs.getString("activity_type");
                    String role = rs.getString("role");
                    acts.add(new Object[]{when(rs.getTimestamp("created_at")),
                            user == null ? "Admin" : "@" + user,
                            activityLabel(type, msg),
                            msg,
                            activityKind(type, msg, role)});
                }
            }
        }
        report.setRecentActivities(acts);

        // 2) registered fans: favourite team = team they bought the most from, latest purchase, active in last 30 days
        String fanSql = "SELECT u.userID, u.username, u.tokens, " +
                "(SELECT t.team_name FROM order_items_table oi JOIN orders_table o ON o.orderID = oi.orderID " +
                "  JOIN merchandise_table m ON m.merchID = oi.merchID JOIN team_table t ON t.teamID = m.teamID " +
                "  WHERE o.userID = u.userID GROUP BY t.team_name ORDER BY SUM(oi.quantity) DESC LIMIT 1) AS team, " +
                "(SELECT oi.merch_name FROM order_items_table oi JOIN orders_table o ON o.orderID = oi.orderID " +
                "  WHERE o.userID = u.userID ORDER BY o.created_at DESC, oi.orderItemID DESC LIMIT 1) AS last_item, " +
                "(SELECT MAX(a.created_at) FROM activity_log a WHERE a.userID = u.userID) AS last_seen " +
                "FROM user_table u WHERE UPPER(u.role) = 'FAN' AND (? = '' OR u.username LIKE ?) " +
                // with a time range: only fans who did something (login, purchase, tokens...) in that period
                (range.isEmpty() ? "" : "AND EXISTS (SELECT 1 FROM activity_log a2 WHERE a2.userID = u.userID "
                        + String.format(range, "a2.created_at") + ") ") +
                "ORDER BY u.userID DESC";
        List<Object[]> fans = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(fanSql)) {
            ps.setString(1, search);
            ps.setString(2, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp seen = rs.getTimestamp("last_seen");
                    boolean active = seen != null && seen.toLocalDateTime()
                            .isAfter(java.time.LocalDateTime.now().minusDays(30));
                    fans.add(new Object[]{"@" + rs.getString("username") + "  (" + rs.getInt("tokens") + " tokens)",
                            rs.getString("team") == null ? "—" : rs.getString("team"),
                            rs.getString("last_item") == null ? "—" : rs.getString("last_item"),
                            active ? "Active" : "Inactive"});
                }
            }
        }
        report.setRegisteredFans(fans);

        // 3) transactions: merchandise orders and token earn/spend, newest first
        String orderFilter = " AND (? = '' OR u.username LIKE ? OR o.payment_method LIKE ? " +
                "OR EXISTS (SELECT 1 FROM order_items_table s WHERE s.orderID = o.orderID AND s.merch_name LIKE ?)) " +
                (range.isEmpty() ? "" : String.format(range, "o.created_at"));
        List<Object[]> tx = new ArrayList<>();
        List<Object[]> txTimes = new ArrayList<>();   // {Timestamp, row} to merge both kinds by time
        String txOrders = "SELECT o.orderID, o.created_at, u.username, o.payment_method, o.total, " +
                "GROUP_CONCAT(CONCAT(oi.merch_name, ' x', oi.quantity) SEPARATOR ', ') AS items " +
                "FROM orders_table o JOIN user_table u ON u.userID = o.userID " +
                "LEFT JOIN order_items_table oi ON oi.orderID = o.orderID WHERE 1 = 1" + orderFilter +
                " GROUP BY o.orderID, o.created_at, u.username, o.payment_method, o.total";
        try (PreparedStatement ps = conn.prepareStatement(txOrders)) {
            ps.setString(1, search);
            ps.setString(2, like);
            ps.setString(3, like);
            ps.setString(4, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp at = rs.getTimestamp("created_at");
                    txTimes.add(new Object[]{at, new Object[]{orderNo(at, rs.getInt("orderID")), when(at),
                            "@" + rs.getString("username"), "Purchase", rs.getString("payment_method"),
                            rs.getString("items"), peso(rs.getBigDecimal("total")), "Completed"}});
                }
            }
        }
        String txTokens = "SELECT logID, created_at, username, message FROM activity_log " +
                "WHERE activity_type = 'TOKENS' AND (? = '' OR username LIKE ? OR message LIKE ?) " +
                (range.isEmpty() ? "" : String.format(range, "created_at"));
        try (PreparedStatement ps = conn.prepareStatement(txTokens)) {
            ps.setString(1, search);
            ps.setString(2, like);
            ps.setString(3, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String user = rs.getString("username");
                    String msg = rs.getString("message");
                    if (user != null && msg != null && msg.startsWith(user + ": ")) msg = msg.substring(user.length() + 2);
                    java.util.regex.Matcher m = java.util.regex.Pattern.compile("([+-]\\s*\\d+)").matcher(msg == null ? "" : msg);
                    String amount = m.find() ? m.group(1).replace(" ", "") + " tokens" : "—";
                    Timestamp at = rs.getTimestamp("created_at");
                    String low = msg == null ? "" : msg.toLowerCase();
                    String kind = amount.startsWith("-")
                            ? (low.contains("support") ? "Team Support" : "Token Spent")
                            : (low.contains("login") ? "Login Bonus" : "Token Earned");
                    txTimes.add(new Object[]{at, new Object[]{
                            String.format("TK-%05d", rs.getInt("logID")), when(at), "@" + user,
                            kind, "Tokens", msg, amount, "Completed"}});
                }
            }
        }
        txTimes.sort((a, b) -> {
            Timestamp x = (Timestamp) a[0], y = (Timestamp) b[0];
            if (x == null || y == null) return 0;
            return y.compareTo(x);
        });
        for (Object[] t : txTimes) tx.add((Object[]) t[1]);
        report.setTransactions(tx);

        // 4) merchandise purchases made by fans
        String esc = "'%" + search.replace("\\", "\\\\").replace("'", "''")
                .replace("%", "\\%").replace("_", "\\_") + "%'";
        report.setMerchandisePurchases(orders(conn, " AND (u.username LIKE " + esc + " OR o.city LIKE " + esc
                + " OR o.province LIKE " + esc + " OR EXISTS (SELECT 1 FROM order_items_table s WHERE s.orderID = o.orderID"
                + " AND s.merch_name LIKE " + esc + "))"
                + (range.isEmpty() ? "" : String.format(range, "o.created_at")), 500, false));
        return report;
    }

    /** Type column of Recent Activity: what the activity was about (colour-coded in the table). */
    private static String activityKind(String type, String message, String role) {
        if ("PURCHASE".equals(type)) return "Merchandise";
        if ("TOKENS".equals(type)) return "Token";
        if ("LOGIN".equals(type) || "LOGOUT".equals(type) || "REGISTER".equals(type)) return "Fan";
        String m = (type + " " + (message == null ? "" : message)).toLowerCase();
        if (m.contains("tournament")) return "Tournament";
        if (m.contains("match") || m.contains("result") || m.contains("score")) return "Match";
        if (m.contains("team") || m.contains("player")) return "Team";
        if (m.contains("merch") || m.contains("product") || m.contains("stock")) return "Merchandise";
        return role == null || "ADMIN".equalsIgnoreCase(role) ? "Admin" : "Fan";
    }

    private static String activityLabel(String type, String message) {
        if (type == null) return "Admin Action";
        switch (type) {
            case "LOGIN": return "Login";
            case "LOGOUT": return "Logout";
            case "REGISTER": return "Sign Up";
            case "PURCHASE": return "Purchase";
            case "TOKENS": return message != null && message.contains("-") ? "Token Spent" : "Token Earned";
            default: return type;
        }
    }
}