package protocol;

import database.MatchGameDAO;
import dsa.BracketTree;
import dsa.MatchNode;
import dsa.SinglyLinkedList;
import model.Team;
import model.Tournament;
import model.MatchEntry;

import java.sql.SQLException;
import java.time.LocalDateTime;

/** Match Management: lists every bracket match from the database and records results through BracketService. */
public class MatchService {

    private final TournamentService tournamentService = new TournamentService();
    private final BracketService bracketService = new BracketService();
    private final MatchGameDAO gameDAO = new MatchGameDAO();

    /** All matches of every tournament that has a bracket (ongoing or completed), newest tournament first. */
    public SinglyLinkedList getAllMatches() throws SQLException {
        SinglyLinkedList result = new SinglyLinkedList();
        SinglyLinkedList tournaments = tournamentService.getAll("");
        for (int i = 0; i < tournaments.size(); i++) {
            Tournament t = (Tournament) tournaments.get(i);
            SinglyLinkedList matches = getMatches(t);
            for (int j = 0; j < matches.size(); j++) result.add(matches.get(j));
        }
        return result;
    }

    /** The matches of one tournament in bracket order, or an empty list when it has no bracket yet. */
    public SinglyLinkedList getMatches(Tournament t) throws SQLException {
        SinglyLinkedList list = new SinglyLinkedList();
        BracketTree tree = bracketService.getBracket(t);
        if (tree == null) return list;

        SinglyLinkedList nodes = tree.getMatches();
        LocalDateTime start = t.getStartDateTime();
        for (int i = 0; i < nodes.size(); i++) {
            MatchNode node = (MatchNode) nodes.get(i);
            // the database keeps one start time per tournament: each match is scheduled 30 minutes apart
            LocalDateTime when = start == null ? null : start.plusMinutes(30L * i);
            list.add(new MatchEntry(t, node, i + 1, tree.roundName(node.getRound()), when));
        }
        return list;
    }

    /** Reloads one match so the details screen shows what is saved now; null if it no longer exists. */
    public MatchEntry reload(MatchEntry entry) throws SQLException {
        Tournament fresh = tournamentService.getById(entry.getTournament().getTournamentID());
        if (fresh == null) return null;
        SinglyLinkedList matches = getMatches(fresh);
        int index = entry.getNumber() - 1;
        return index < matches.size() ? (MatchEntry) matches.get(index) : null;
    }

    public BracketTree getBracket(Tournament t) throws SQLException {
        return bracketService.getBracket(t);
    }

    /** Winner team IDs (Integer) of the games saved for this match, game 1 first. */
    public SinglyLinkedList getGameWinners(MatchEntry entry) throws SQLException {
        if (!entry.hasTeams()) return new SinglyLinkedList();
        return gameDAO.findWinners(entry.getTournament().getTournamentID(),
                entry.getTeam1().getTeamID(), entry.getTeam2().getTeamID());
    }

    /**
     * Saves the winner of the next game. Once a team has the wins needed for the Best of N, the series
     * score is recorded and the winner advances. Returns an error message, or null on success.
     */
    public String recordGame(MatchEntry entry, Team winner) throws SQLException {
        MatchEntry fresh = reload(entry);
        if (fresh == null || !MatchEntry.ONGOING.equals(fresh.getStatus())) return "Only an ongoing match can be scored.";

        Team team1 = fresh.getTeam1();
        Team team2 = fresh.getTeam2();
        SinglyLinkedList games = getGameWinners(fresh);
        int wins1 = winner.getTeamID() == team1.getTeamID() ? 1 : 0;
        int wins2 = 1 - wins1;
        for (int i = 0; i < games.size(); i++) {
            if ((Integer) games.get(i) == team1.getTeamID()) wins1++;
            else wins2++;
        }

        int need = (fresh.getTournament().getBestOf() + 1) / 2;
        if (wins1 >= need || wins2 >= need) {
            String error = bracketService.recordResult(fresh.getTournament(), team1, team2, wins1, wins2);
            if (error != null) return error;
        }
        gameDAO.add(fresh.getTournament().getTournamentID(), team1.getTeamID(), team2.getTeamID(),
                games.size() + 1, winner.getTeamID());
        return null;
    }
}
