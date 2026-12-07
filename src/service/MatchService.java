package service;

import dsa.BracketTree;
import dsa.MatchNode;
import dsa.SinglyLinkedList;
import model.Tournament;
import model.MatchEntry;

import java.sql.SQLException;
import java.time.LocalDateTime;

/** Match Management: lists every bracket match from the database and records results through BracketService. */
public class MatchService {

    private final TournamentService tournamentService = new TournamentService();
    private final BracketService bracketService = new BracketService();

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

    /** Saves the score of an ongoing match. Returns an error message, or null on success. */
    public String recordResult(MatchEntry entry, int score1, int score2) throws SQLException {
        if (!MatchEntry.ONGOING.equals(entry.getStatus())) return "Only an ongoing match can be scored.";
        return bracketService.recordResult(entry.getTournament(), entry.getTeam1(), entry.getTeam2(), score1, score2);
    }
}