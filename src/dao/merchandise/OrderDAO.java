package dao.merchandise;

import dao.DatabaseConnection;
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
}
