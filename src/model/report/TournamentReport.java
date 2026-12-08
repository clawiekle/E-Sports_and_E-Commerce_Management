package model.report;

import dsa.BracketTree;

import java.util.ArrayList;
import java.util.List;

public class TournamentReport {
    private String champion;
    private int totalTeams;
    private int totalMatches;
    private String tournamentFormat;
    private List<Object[]> standings;
    private List<Object[]> matchResults;
    private BracketTree bracket;   // null until the tournament has a bracket

    public TournamentReport() {
        this.champion = "—";
        this.totalTeams = 0;
        this.totalMatches = 0;
        this.tournamentFormat = "—";
        this.standings = new ArrayList<>();
        this.matchResults = new ArrayList<>();
    }

    public BracketTree getBracket() { return bracket; }
    public void setBracket(BracketTree bracket) { this.bracket = bracket; }

    public String getChampion() { return champion; }
    public void setChampion(String champion) { this.champion = champion; }

    public int getTotalTeams() { return totalTeams; }
    public void setTotalTeams(int totalTeams) { this.totalTeams = totalTeams; }

    public int getTotalMatches() { return totalMatches; }
    public void setTotalMatches(int totalMatches) { this.totalMatches = totalMatches; }

    public String getTournamentFormat() { return tournamentFormat; }
    public void setTournamentFormat(String tournamentFormat) { this.tournamentFormat = tournamentFormat; }

    public List<Object[]> getStandings() { return standings; }
    public void setStandings(List<Object[]> standings) { this.standings = standings; }

    public List<Object[]> getMatchResults() { return matchResults; }
    public void setMatchResults(List<Object[]> matchResults) { this.matchResults = matchResults; }}