package database.merchandise;

import database.DatabaseConnection;
import dsa.SinglyLinkedList;
import model.merch.*;
import model.Team;

import java.sql.*;

public class MerchandiseDAO {

    // Shared SELECT: product + its team name + its category name (category may be missing).
    private static final String SELECT =
            "SELECT m.merchID, m.teamID, t.team_name, m.categoryID, c.category_name, " +
            "m.merch_name, m.price, m.stock_quantity, m.description, m.image_path " +
            "FROM merchandise_table m " +
            "JOIN team_table t ON m.teamID = t.teamID " +
            "LEFT JOIN categories_table c ON m.categoryID = c.categoryID ";

    /**
     * Teams that have at least one product, with how many. Optional search by team name.
     * Feeds the team cards on the fan side and the admin Merchandise list.
     */
    public SinglyLinkedList getTeamsWithMerchandise(String search) throws SQLException {
        String sql = "SELECT t.teamID, t.team_name, t.player_name, t.gameID, g.game_name, " +
                "(SELECT COUNT(*) FROM merchandise_table m WHERE m.teamID = t.teamID) AS product_count " +
                "FROM team_table t JOIN games_table g ON t.gameID = g.gameID " +
                "WHERE EXISTS (SELECT 1 FROM merchandise_table m WHERE m.teamID = t.teamID) ";
        boolean filter = search != null && !search.isEmpty();
        if (filter) sql += "AND t.team_name LIKE ? ";
        sql += "ORDER BY t.team_name";

        SinglyLinkedList list = new SinglyLinkedList();
        Connection conn = database.DatabaseConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (filter) ps.setString(1, "%" + search + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Team team = new Team(rs.getInt("teamID"), rs.getString("team_name"),
                            rs.getString("player_name"), rs.getInt("gameID"), rs.getString("game_name"));
                    list.add(new TeamSummary(team, rs.getInt("product_count")));
                }
            }
        }
        return list;
    }

    /** All products of one team. */
    public SinglyLinkedList getByTeam(int teamId) throws SQLException {
        SinglyLinkedList list = new SinglyLinkedList();
        Connection conn = database.DatabaseConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(SELECT + "WHERE m.teamID = ? ORDER BY m.merch_name")) {
            ps.setInt(1, teamId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    /** One product, or null if it no longer exists. */
    public Merchandise getById(int merchId) throws SQLException {
        Connection conn = database.DatabaseConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(SELECT + "WHERE m.merchID = ?")) {
            ps.setInt(1, merchId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** True if this team already has a product with this name (excludeId = product being edited, or 0 when adding). */
    public boolean nameExists(int teamId, String name, int excludeId) throws SQLException {
        String sql = "SELECT 1 FROM merchandise_table WHERE teamID = ? AND LOWER(merch_name) = LOWER(?) AND merchID <> ?";
        Connection conn = database.DatabaseConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, teamId);
            ps.setString(2, name);
            ps.setInt(3, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void add(Merchandise m) throws SQLException {
        String sql = "INSERT INTO merchandise_table (teamID, categoryID, merch_name, price, stock_quantity, description, image_path) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";
        Connection conn = database.DatabaseConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, m);
            ps.executeUpdate();
        }
    }

    public void update(Merchandise m) throws SQLException {
        String sql = "UPDATE merchandise_table SET teamID = ?, categoryID = ?, merch_name = ?, price = ?, " +
                "stock_quantity = ?, description = ?, image_path = ? WHERE merchID = ?";
        Connection conn = database.DatabaseConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, m);
            ps.setInt(8, m.getMerchID());
            ps.executeUpdate();
        }
    }

    public void delete(int merchId) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM merchandise_table WHERE merchID = ?")) {
            ps.setInt(1, merchId);
            ps.executeUpdate();
        }
    }

    // parameters 1..7 shared by add and update
    private void bind(PreparedStatement ps, Merchandise m) throws SQLException {
        ps.setInt(1, m.getTeamID());
        if (m.getCategoryID() > 0) ps.setInt(2, m.getCategoryID()); else ps.setNull(2, Types.INTEGER);
        ps.setString(3, m.getName());
        ps.setBigDecimal(4, m.getPrice());
        ps.setInt(5, m.getStock());
        ps.setString(6, m.getDescription());
        ps.setString(7, m.getImagePath());
    }

    private Merchandise map(ResultSet rs) throws SQLException {
        Merchandise m = new Merchandise();
        m.setMerchID(rs.getInt("merchID"));
        m.setTeamID(rs.getInt("teamID"));
        m.setTeamName(rs.getString("team_name"));
        m.setCategoryID(rs.getInt("categoryID"));      // 0 when NULL
        m.setCategoryName(rs.getString("category_name"));
        m.setName(rs.getString("merch_name"));
        m.setPrice(rs.getBigDecimal("price"));
        m.setStock(rs.getInt("stock_quantity"));
        m.setDescription(rs.getString("description"));
        m.setImagePath(rs.getString("image_path"));
        return m;
    }
}
