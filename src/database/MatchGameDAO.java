package database;

import dsa.SinglyLinkedList;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** The winner of every single game inside a Best-of-N match (match_table keeps only the series score). */
public class MatchGameDAO {

    private static boolean tableReady = false;

    private Connection connection() throws SQLException {
        Connection c = DatabaseConnection.getConnection();
        if (!tableReady) {
            try (Statement st = c.createStatement()) {
                st.executeUpdate("CREATE TABLE IF NOT EXISTS match_game_table (" +
                        "tournamentID INT NOT NULL," +
                        "team1ID INT NOT NULL," +
                        "team2ID INT NOT NULL," +
                        "game_no INT NOT NULL," +
                        "winnerID INT NOT NULL," +
                        "PRIMARY KEY (tournamentID, team1ID, team2ID, game_no))");
            }
            tableReady = true;
        }
        return c;
    }

    /** Winner team IDs (Integer) of the games played so far, game 1 first. */
    public SinglyLinkedList findWinners(int tournamentId, int team1Id, int team2Id) throws SQLException {
        SinglyLinkedList winners = new SinglyLinkedList();
        try (PreparedStatement ps = connection().prepareStatement(
                "SELECT winnerID FROM match_game_table WHERE tournamentID = ? AND team1ID = ? AND team2ID = ? " +
                        "ORDER BY game_no")) {
            ps.setInt(1, tournamentId);
            ps.setInt(2, team1Id);
            ps.setInt(3, team2Id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) winners.add(rs.getInt(1));
            }
        }
        return winners;
    }

    public void add(int tournamentId, int team1Id, int team2Id, int gameNo, int winnerId) throws SQLException {
        try (PreparedStatement ps = connection().prepareStatement(
                "INSERT INTO match_game_table (tournamentID, team1ID, team2ID, game_no, winnerID) VALUES (?, ?, ?, ?, ?)")) {
            ps.setInt(1, tournamentId);
            ps.setInt(2, team1Id);
            ps.setInt(3, team2Id);
            ps.setInt(4, gameNo);
            ps.setInt(5, winnerId);
            ps.executeUpdate();
        }
    }
}
