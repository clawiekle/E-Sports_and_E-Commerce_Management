package database;

import java.sql.*;
import java.time.LocalDateTime;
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
            // tournaments an Inactive team was taken out of, so they can be restored when it is Active again
            st.executeUpdate("CREATE TABLE IF NOT EXISTS inactive_team_tournaments (" +
                    "teamID INT NOT NULL, tournamentID INT NOT NULL, PRIMARY KEY (teamID, tournamentID)," +
                    "FOREIGN KEY (teamID) REFERENCES team_table(teamID) ON DELETE CASCADE," +
                    "FOREIGN KEY (tournamentID) REFERENCES tournament_table(tournamentID) ON DELETE CASCADE)");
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
                String oldStatus = "Active";
                try(PreparedStatement ps=c.prepareStatement("SELECT team_status FROM team_table WHERE teamID=?")) {
                    ps.setInt(1,id);
                    try(ResultSet rs=ps.executeQuery()) { if(rs.next()) oldStatus=rs.getString(1); }
                }
                boolean toInactive = status.equalsIgnoreCase("Inactive") && !"Inactive".equalsIgnoreCase(oldStatus);
                boolean toActive = status.equalsIgnoreCase("Active") && "Inactive".equalsIgnoreCase(oldStatus);
                if (toInactive) {
                    List<String> blocking = getBlockingTournaments(c, id);
                    if (!blocking.isEmpty()) throw new SQLException("This team is playing in an ongoing or locked tournament ("
                            + String.join(", ", blocking) + "). It can be set to Inactive after the tournament ends.");
                    removeFromOpenTournaments(c, id);
                } else if (toActive) {
                    restoreToOpenTournaments(c, id);
                }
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

    /** What is connected to a team (used to decide whether to warn before deleting). */
    public static class TeamLinks {
        public int tournaments, matches, products;
        public boolean any() { return tournaments > 0 || matches > 0 || products > 0; }
    }

    public TeamLinks getLinks(int id) throws SQLException {
        TeamLinks links = new TeamLinks();
        Connection c = DatabaseConnection.getConnection();
        links.tournaments = count(c, "SELECT COUNT(DISTINCT tournamentID) FROM tournament_teams_table WHERE teamID=?", id, 1);
        links.matches = count(c, "SELECT COUNT(*) FROM match_table WHERE team1ID=? OR team2ID=? OR winnerID=?", id, 3);
        links.products = count(c, "SELECT COUNT(*) FROM merchandise_table WHERE teamID=?", id, 1);
        return links;
    }

    private int count(Connection c, String sql, int id, int params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 1; i <= params; i++) ps.setInt(i, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : 0; }
        }
    }

    /**
     * Deletes the team together with everything connected to it: its matches, its tournament
     * registrations and its merchandise (past order receipts are kept, they just lose the product link).
     * The roster rows go with the team automatically. All or nothing.
     */
    // ---------------------------------------------------- tournaments vs. Inactive status

    /** Tournaments that have begun (ongoing, or inside the lock window before the start): the team must stay. */
    private static final String BLOCKING =
            "(tr.status = 'ONGOING' OR (tr.status = 'UPCOMING' AND tr.start_datetime <= ?))";
    /** Upcoming tournaments that are still open: the team can be taken out and put back. */
    private static final String OPEN =
            "(tr.status = 'UPCOMING' AND (tr.start_datetime IS NULL OR tr.start_datetime > ?))";

    private static Timestamp lockLimit() {
        return Timestamp.valueOf(LocalDateTime.now().plusHours(model.Tournament.MATCH_LEAD_HOURS));
    }

    public List<String> getBlockingTournaments(int teamId) throws SQLException {
        return getBlockingTournaments(DatabaseConnection.getConnection(), teamId);
    }

    public List<String> getOpenTournaments(int teamId) throws SQLException {
        return names(DatabaseConnection.getConnection(), OPEN, teamId);
    }

    private List<String> getBlockingTournaments(Connection c, int teamId) throws SQLException {
        return names(c, BLOCKING, teamId);
    }

    private List<String> names(Connection c, String condition, int teamId) throws SQLException {
        List<String> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT DISTINCT tr.tournament_name FROM tournament_teams_table tt " +
                        "JOIN tournament_table tr ON tr.tournamentID = tt.tournamentID " +
                        "WHERE tt.teamID = ? AND " + condition + " ORDER BY tr.tournament_name")) {
            ps.setInt(1, teamId);
            ps.setTimestamp(2, lockLimit());
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(rs.getString(1)); }
        }
        return list;
    }

    /** Takes the team out of every open upcoming tournament and remembers which ones. */
    private void removeFromOpenTournaments(Connection c, int teamId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM inactive_team_tournaments WHERE teamID = ?")) {
            ps.setInt(1, teamId); ps.executeUpdate();
        }
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT IGNORE INTO inactive_team_tournaments (teamID, tournamentID) " +
                        "SELECT tt.teamID, tt.tournamentID FROM tournament_teams_table tt " +
                        "JOIN tournament_table tr ON tr.tournamentID = tt.tournamentID " +
                        "WHERE tt.teamID = ? AND " + OPEN)) {
            ps.setInt(1, teamId); ps.setTimestamp(2, lockLimit()); ps.executeUpdate();
        }
        try (PreparedStatement ps = c.prepareStatement(
                "DELETE tt FROM tournament_teams_table tt " +
                        "JOIN tournament_table tr ON tr.tournamentID = tt.tournamentID " +
                        "WHERE tt.teamID = ? AND " + OPEN)) {
            ps.setInt(1, teamId); ps.setTimestamp(2, lockLimit()); ps.executeUpdate();
        }
    }

    /** Puts the team back into the tournaments it was removed from, if still open, same game and not full. */
    private void restoreToOpenTournaments(Connection c, int teamId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO tournament_teams_table (tournamentID, teamID) " +
                        "SELECT tr.tournamentID, it.teamID FROM inactive_team_tournaments it " +
                        "JOIN tournament_table tr ON tr.tournamentID = it.tournamentID " +
                        "JOIN team_table t ON t.teamID = it.teamID " +
                        "WHERE it.teamID = ? AND tr.gameID = t.gameID AND " + OPEN + " " +
                        "AND (SELECT COUNT(*) FROM tournament_teams_table x WHERE x.tournamentID = tr.tournamentID) < tr.max_teams " +
                        "AND NOT EXISTS (SELECT 1 FROM tournament_teams_table x " +
                        "WHERE x.tournamentID = tr.tournamentID AND x.teamID = it.teamID)")) {
            ps.setInt(1, teamId); ps.setTimestamp(2, lockLimit()); ps.executeUpdate();
        }
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM inactive_team_tournaments WHERE teamID = ?")) {
            ps.setInt(1, teamId); ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        Connection c = DatabaseConnection.getConnection();
        boolean auto = c.getAutoCommit();
        try {
            c.setAutoCommit(false);
            run(c, "DELETE FROM match_table WHERE team1ID=? OR team2ID=? OR winnerID=?", id, 3);
            run(c, "DELETE FROM tournament_teams_table WHERE teamID=?", id, 1);
            run(c, "DELETE FROM merchandise_table WHERE teamID=?", id, 1);
            run(c, "DELETE FROM team_table WHERE teamID=?", id, 1);
            c.commit();
        } catch (SQLException ex) {
            c.rollback(); throw ex;
        } finally { c.setAutoCommit(auto); }
    }

    private void run(Connection c, String sql, int id, int params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 1; i <= params; i++) ps.setInt(i, id);
            ps.executeUpdate();
        }
    }
}
