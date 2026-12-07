package model;

import dsa.MatchNode;

import java.time.LocalDateTime;

/** One match of a tournament's bracket, as listed on the Match Management screen. */
public class MatchEntry {

    public static final String UPCOMING = "Upcoming";
    public static final String ONGOING = "Ongoing";
    public static final String COMPLETED = "Completed";

    private final Tournament tournament;
    private final MatchNode node;
    private final int number;          // 1-based position in the bracket's match list
    private final String round;
    private final LocalDateTime schedule;

    public MatchEntry(Tournament tournament, MatchNode node, int number, String round, LocalDateTime schedule) {
        this.tournament = tournament;
        this.node = node;
        this.number = number;
        this.round = round;
        this.schedule = schedule;
    }

    public Tournament getTournament() { return tournament; }
    public MatchNode getNode() { return node; }
    public int getNumber() { return number; }
    public String getRound() { return round; }
    public LocalDateTime getSchedule() { return schedule; }

    public String getMatchCode() { return String.format("M%04d", number); }
    public Team getTeam1() { return node.getTeam1(); }
    public Team getTeam2() { return node.getTeam2(); }
    public String getTeam1Name() { return node.getTeam1() == null ? "TBD" : node.getTeam1().getTeamName(); }
    public String getTeam2Name() { return node.getTeam2() == null ? "TBD" : node.getTeam2().getTeamName(); }
    public boolean hasTeams() { return node.getTeam1() != null && node.getTeam2() != null; }

    public String getScore() { return node.isPlayed() ? node.getScore1() + " - " + node.getScore2() : "VS"; }

    /** Completed once a result is saved; Ongoing when both teams are known in a running tournament. */
    public String getStatus() {
        if (node.isPlayed()) return COMPLETED;
        if (hasTeams() && tournament.getStatus() == Tournament.Status.ONGOING) return ONGOING;
        return UPCOMING;
    }

    public String getWinnerName() {
        if (!node.isPlayed()) return "-";
        return node.getScore1() > node.getScore2() ? getTeam1Name() : getTeam2Name();
    }
}