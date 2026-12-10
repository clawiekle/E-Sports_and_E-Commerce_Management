package database.merchandise;

import database.DatabaseConnection;
import model.merch.*;

import java.math.BigDecimal;
import java.sql.*;

public class OrderDAO {

    /**
     * Saves an order in ONE transaction: locks each product row, re-reads the real
     * name and price, checks and lowers stock, then inserts the order and its items.
     * Returns an error message (nothing saved) or null when the order was placed.
     * On success the order gets its orderID.
     */
    public String place(Order order) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        boolean oldAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            // 1) lock the products, take the database price, reduce stock
            for (int i = 0; i < order.getItems().size(); i++) {
                OrderItem item = (OrderItem) order.getItems().get(i);
                String name;
                BigDecimal price;
                int stock;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT merch_name, price, stock_quantity FROM merchandise_table WHERE merchID = ? FOR UPDATE")) {
                    ps.setInt(1, item.getMerchID());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return "\"" + item.getMerchName() + "\" is no longer available.";
                        }
                        name = rs.getString("merch_name");
                        price = rs.getBigDecimal("price");
                        stock = rs.getInt("stock_quantity");
                    }
                }
                if (item.getQuantity() > stock) {
                    conn.rollback();
                    return "Only " + stock + " left in stock for \"" + name + "\".";
                }
                item.setMerchName(name);   // trust the database, not the screen
                item.setUnitPrice(price);
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE merchandise_table SET stock_quantity = stock_quantity - ? WHERE merchID = ?")) {
                    ps.setInt(1, item.getQuantity());
                    ps.setInt(2, item.getMerchID());
                    ps.executeUpdate();
                }
            }

            // 2) the order row
            BigDecimal subtotal = order.getSubtotal();
            String insertOrder = "INSERT INTO orders_table (userID, full_name, phone, address, city, province, " +
                    "payment_method, subtotal, shipping_fee, total, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertOrder, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, order.getUserID());
                ps.setString(2, order.getFullName());
                ps.setString(3, order.getPhone());
                ps.setString(4, order.getAddress());
                ps.setString(5, order.getCity());
                ps.setString(6, order.getProvince());
                ps.setString(7, order.getPaymentMethod());
                ps.setBigDecimal(8, subtotal);
                ps.setBigDecimal(9, order.getShippingFee());
                ps.setBigDecimal(10, order.getTotal());
                ps.setTimestamp(11, Timestamp.valueOf(order.getCreatedAt()));
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) order.setOrderID(keys.getInt(1));
                }
            }

            // 3) the order items
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO order_items_table (orderID, merchID, merch_name, unit_price, quantity) VALUES (?, ?, ?, ?, ?)")) {
                for (int i = 0; i < order.getItems().size(); i++) {
                    OrderItem item = (OrderItem) order.getItems().get(i);
                    ps.setInt(1, order.getOrderID());
                    ps.setInt(2, item.getMerchID());
                    ps.setString(3, item.getMerchName());
                    ps.setBigDecimal(4, item.getUnitPrice());
                    ps.setInt(5, item.getQuantity());
                    ps.executeUpdate();
                }
            }

            conn.commit();
            return null;
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(oldAutoCommit);
        }
    }

    /**
     * Every product a fan has ordered, newest order first. Each row:
     * {orderID (Integer), created_at (LocalDateTime), team name, product name,
     *  quantity (Integer), line total (BigDecimal), image path}.
     */
    public java.util.List<Object[]> itemsForUser(int userId) throws SQLException {
        String sql = "SELECT o.orderID, o.created_at, oi.merch_name, oi.quantity, oi.unit_price, " +
                "t.team_name, m.image_path " +
                "FROM orders_table o JOIN order_items_table oi ON oi.orderID = o.orderID " +
                "LEFT JOIN merchandise_table m ON m.merchID = oi.merchID " +
                "LEFT JOIN team_table t ON t.teamID = m.teamID " +
                "WHERE o.userID = ? ORDER BY o.created_at DESC, o.orderID DESC, oi.orderItemID";
        java.util.List<Object[]> rows = new java.util.ArrayList<>();
        Connection conn = DatabaseConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int qty = rs.getInt("quantity");
                    BigDecimal price = rs.getBigDecimal("unit_price");
                    rows.add(new Object[]{rs.getInt("orderID"), rs.getTimestamp("created_at").toLocalDateTime(),
                            rs.getString("team_name"), rs.getString("merch_name"), qty,
                            price.multiply(BigDecimal.valueOf(qty)), rs.getString("image_path")});
                }
            }
        }
        return rows;
    }
}