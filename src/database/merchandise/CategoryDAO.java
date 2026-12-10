package database.merchandise;

import database.DatabaseConnection;
import dsa.SinglyLinkedList;
import model.merch.*;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class CategoryDAO {

    /** All categories, A to Z. Feeds the Category dropdown in the admin product form. */
    public SinglyLinkedList getAll() throws SQLException {
        SinglyLinkedList list = new SinglyLinkedList();
        Connection conn = DatabaseConnection.getConnection();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT categoryID, category_name FROM categories_table ORDER BY category_name = 'Other', category_name")) {
            while (rs.next()) {
                list.add(new Category(rs.getInt("categoryID"), rs.getString("category_name")));
            }
        }
        return list;
    }

    /** True if this category id exists (used to validate the form). */
    public boolean exists(int categoryId) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        try (java.sql.PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM categories_table WHERE categoryID = ?")) {
            ps.setInt(1, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}