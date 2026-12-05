package dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Team-management database operations.
 * Keeps the existing team_table (used by Tournament/Match) and stores
 * additional roster members in team_players_table.
 */
public class TeamManagementDAO {

    public static class TeamData {
        public int id, gameId, playerCount;
        public String name, gameName, status, logoPath;
        public List<String> players = new ArrayList<>();
        public TeamData(int id, String name, int gameId, String gameName,
                        int playerCount, String status, String logoPath) {
            this.id=id; this.name=name; this.gameId=gameId; this.gameName=gameName;
            this.playerCount=playerCount; this.status=status; this.logoPath=logoPath;
        }
        @Override public String toString() { return name + " (" + gameName + ")"; }
    }

    public TeamManagementDAO() throws SQLException { ensureSchema(); }

    private void ensureSchema() throws SQLException {
        Connection c = DatabaseConnection.getConnection();
        try (Statement st = c.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS team_players_table (" +
                    "playerID INT AUTO_INCREMENT PRIMARY KEY," +
                    "teamID INT NOT NULL, player_name VARCHAR(80) NOT NULL," +
                    "FOREIGN KEY (teamID) REFERENCES team_table(teamID) ON DELETE CASCADE)");
        }
        try (ResultSet rs = c.getMetaData().getColumns(null, null, "team_table", "team_logo")) {
            if (!rs.next()) try (Statement st = c.createStatement()) {
                st.executeUpdate("ALTER TABLE team_table ADD COLUMN team_logo VARCHAR(500) NULL");
            }
        }
        try (ResultSet rs = c.getMetaData().getColumns(null, null, "team_table", "team_status")) {
            if (!rs.next()) try (Statement st = c.createStatement()) {
                st.executeUpdate("ALTER TABLE team_table ADD COLUMN team_status VARCHAR(20) NOT NULL DEFAULT 'Active'");
            }
        }
    }

    public List<TeamData> getAll(String search) throws SQLException {
        List<TeamData> list = new ArrayList<>();
        String sql = "SELECT t.teamID,t.team_name,t.gameID,g.game_name,t.team_logo,t.team_status," +
                "GREATEST(COUNT(DISTINCT p.playerID),1) AS player_count " +
                "FROM team_table t JOIN games_table g ON g.gameID=t.gameID " +
                "LEFT JOIN team_players_table p ON p.teamID=t.teamID ";
        boolean filter = search != null && !search.trim().isEmpty();
        if (filter) sql += "WHERE t.team_name LIKE ? OR g.game_name LIKE ? ";
        sql += "GROUP BY t.teamID,t.team_name,t.gameID,g.game_name,t.team_logo,t.team_status ORDER BY t.teamID DESC";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            if (filter) {
                String q = "%" + search.trim() + "%";
                ps.setString(1,q); ps.setString(2,q);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(new TeamData(rs.getInt("teamID"),rs.getString("team_name"),
                        rs.getInt("gameID"),rs.getString("game_name"),rs.getInt("player_count"),
                        rs.getString("team_status"),rs.getString("team_logo")));
            }
        }
        return list;
    }

    public TeamData getById(int id) throws SQLException {
        String sql = "SELECT t.teamID,t.team_name,t.gameID,g.game_name,t.team_logo,t.team_status " +
                "FROM team_table t JOIN games_table g ON g.gameID=t.gameID WHERE t.teamID=?";
        try (PreparedStatement ps = DatabaseConnection.getConnection().prepareStatement(sql)) {
            ps.setInt(1,id);
            try (ResultSet rs=ps.executeQuery()) {
                if (!rs.next()) return null;
                TeamData d = new TeamData(id,rs.getString("team_name"),rs.getInt("gameID"),
                        rs.getString("game_name"),0,rs.getString("team_status"),rs.getString("team_logo"));
                try (PreparedStatement pp=DatabaseConnection.getConnection().prepareStatement(
                        "SELECT player_name FROM team_players_table WHERE teamID=? ORDER BY playerID")) {
                    pp.setInt(1,id);
                    try (ResultSet rp=pp.executeQuery()) {
                        while(rp.next()) d.players.add(rp.getString(1));
                    }
                }
                // Existing teams created before this module have one legacy player.
                if (d.players.isEmpty()) {
                    try (PreparedStatement old=DatabaseConnection.getConnection().prepareStatement(
                            "SELECT player_name FROM team_table WHERE teamID=?")) {
                        old.setInt(1,id);
                        try(ResultSet ro=old.executeQuery()) { if(ro.next() && ro.getString(1)!=null) d.players.add(ro.getString(1)); }
                    }
                }
                return d;
            }
        }
    }

    public int save(String name, int gameId, List<String> players, String logo, Integer teamId) throws SQLException {
        return save(name, gameId, players, logo, "Active", teamId);
    }

    public int save(String name, int gameId, List<String> players, String logo,
                    String status, Integer teamId) throws SQLException {
        if (players == null || players.isEmpty()) throw new SQLException("Enter at least one player name.");
        if (status == null || (!status.equalsIgnoreCase("Active") && !status.equalsIgnoreCase("Inactive"))) {
            status = "Active";
        }
        Connection c=DatabaseConnection.getConnection();
        boolean auto=c.getAutoCommit();
        try {
            c.setAutoCommit(false);
            int id;
            if (teamId == null) {
                try(PreparedStatement ps=c.prepareStatement(
                        "INSERT INTO team_table(team_name,player_name,gameID,team_logo,team_status) VALUES(?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1,name); ps.setString(2,players.get(0)); ps.setInt(3,gameId);
                    ps.setString(4,logo); ps.setString(5,status); ps.executeUpdate();
                    try(ResultSet keys=ps.getGeneratedKeys()) { if(!keys.next()) throw new SQLException("Could not generate team ID."); id=keys.getInt(1); }
                }
            } else {
                id=teamId;
                try(PreparedStatement ps=c.prepareStatement(
                        "UPDATE team_table SET team_name=?,player_name=?,gameID=?,team_logo=?,team_status=? WHERE teamID=?")) {
                    ps.setString(1,name); ps.setString(2,players.get(0)); ps.setInt(3,gameId);
                    ps.setString(4,logo); ps.setString(5,status); ps.setInt(6,id);
                    if(ps.executeUpdate()==0) throw new SQLException("Team no longer exists.");
                }
                try(PreparedStatement ps=c.prepareStatement("DELETE FROM team_players_table WHERE teamID=?")) {
                    ps.setInt(1,id); ps.executeUpdate();
                }
            }
            try(PreparedStatement ps=c.prepareStatement(
                    "INSERT INTO team_players_table(teamID,player_name) VALUES(?,?)")) {
                for(String player:players) { ps.setInt(1,id); ps.setString(2,player); ps.addBatch(); }
                ps.executeBatch();
            }
            c.commit();
            return id;
        } catch(SQLException ex) {
            c.rollback(); throw ex;
        } finally { c.setAutoCommit(auto); }
    }

    public void delete(int id) throws SQLException {
        try(PreparedStatement ps=DatabaseConnection.getConnection().prepareStatement(
                "DELETE FROM team_table WHERE teamID=?")) {
            ps.setInt(1,id); ps.executeUpdate();
        }
    }
}
