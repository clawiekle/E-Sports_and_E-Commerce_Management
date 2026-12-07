package model;

import java.time.LocalDateTime;

/** A tournament row from tournament_table (game name and team count are joined in). */
public class Tournament {

    public enum Status {
        UPCOMING("Upcoming"), ONGOING("Ongoing"), COMPLETED("Completed"), CANCELLED("Cancelled");

        private final String label;
        Status(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public static final int[] TEAM_OPTIONS = {4, 8, 16};
    public static final int[] BEST_OF_OPTIONS = {1, 3, 5};

    private int tournamentID;
    private String tournamentName;
    private int gameID;
    private String gameName;
    private int maxTeams;
    private int bestOf = 3;
    private LocalDateTime startDateTime;
    private java.time.LocalDate endDate;
    private Status status = Status.UPCOMING;
    private int registeredTeams;
    private String description;

    public Tournament() {
    }

    public Tournament(String tournamentName, int gameID, int maxTeams, int bestOf, LocalDateTime startDateTime) {
        this.tournamentName = tournamentName;
        this.gameID = gameID;
        this.maxTeams = maxTeams;
        this.bestOf = bestOf;
        this.startDateTime = startDateTime;
    }

    public int getTournamentID() { return tournamentID; }
    public void setTournamentID(int tournamentID) { this.tournamentID = tournamentID; }

    public String getTournamentName() { return tournamentName; }
    public void setTournamentName(String tournamentName) { this.tournamentName = tournamentName; }

    public int getGameID() { return gameID; }
    public void setGameID(int gameID) { this.gameID = gameID; }

    public String getGameName() { return gameName; }
    public void setGameName(String gameName) { this.gameName = gameName; }

    public int getMaxTeams() { return maxTeams; }
    public void setMaxTeams(int maxTeams) { this.maxTeams = maxTeams; }

    public int getBestOf() { return bestOf; }
    public void setBestOf(int bestOf) { this.bestOf = bestOf; }

    public LocalDateTime getStartDateTime() { return startDateTime; }

    /** Last day of the tournament (same as the start day when it is a one-day event). */
    public java.time.LocalDate getEndDate() {
        if (endDate != null) return endDate;
        return startDateTime == null ? null : startDateTime.toLocalDate();
    }
    public void setEndDate(java.time.LocalDate endDate) { this.endDate = endDate; }

    /** Number of days the tournament runs (1 for a one-day event). */
    public int getDayCount() {
        if (startDateTime == null || getEndDate() == null) return 1;
        long days = java.time.temporal.ChronoUnit.DAYS.between(startDateTime.toLocalDate(), getEndDate()) + 1;
        return (int) Math.max(1, days);
    }

    /** "Oct 17, 2026", "Oct 17-18, 2026", "Oct 30 - Nov 2, 2026" or "Dec 30, 2026 - Jan 2, 2027". */
    public String getDateRangeText() {
        if (startDateTime == null) return "-";
        java.time.LocalDate s = startDateTime.toLocalDate();
        java.time.LocalDate e = getEndDate();
        java.time.format.DateTimeFormatter full = java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy");
        if (e == null || !e.isAfter(s)) return s.format(full);
        if (s.getYear() != e.getYear()) return s.format(full) + " - " + e.format(full);
        java.time.format.DateTimeFormatter md = java.time.format.DateTimeFormatter.ofPattern("MMM d");
        if (s.getMonth() == e.getMonth()) return s.format(md) + "-" + e.getDayOfMonth() + ", " + e.getYear();
        return s.format(md) + " - " + e.format(md) + ", " + e.getYear();
    }
    public void setStartDateTime(LocalDateTime startDateTime) { this.startDateTime = startDateTime; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public int getRegisteredTeams() { return registeredTeams; }
    public void setRegisteredTeams(int registeredTeams) { this.registeredTeams = registeredTeams; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    /** Matches are created, and teams and details locked, this many hours before the start. */
    public static final int MATCH_LEAD_HOURS = 24;

    public boolean hasBegun() {
        return status != Status.UPCOMING
                || (startDateTime != null
                && !LocalDateTime.now().isBefore(startDateTime.minusHours(MATCH_LEAD_HOURS)));
    }

    /** Game, teams, time and date can only be edited / deleted before the tournament begins. */
    public boolean canModify() { return !hasBegun(); }

    @Override public String toString() { return tournamentName; }
}