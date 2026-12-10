package protocol.report;

import database.ReportDAO;
import dsa.BracketTree;
import dsa.SinglyLinkedList;
import model.MatchEntry;
import model.Standing;
import model.Tournament;
import model.report.MerchandiseReport;
import model.report.TournamentReport;
import model.report.UserActivityReport;
import protocol.BracketService;
import protocol.MatchService;
import protocol.TournamentService;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class ReportService {
    private final ReportDAO reportDAO;

    public ReportService() {
        this.reportDAO = new ReportDAO();
    }

    public ReportService(ReportDAO reportDAO) {
        this.reportDAO = reportDAO;
    }

    /** Every tournament (Tournament objects), newest first, for the report's selector. */
    public SinglyLinkedList getTournaments() {
        try {
            return new TournamentService().getAll("");
        } catch (SQLException e) {
            e.printStackTrace();
            return new SinglyLinkedList();
        }
    }

    /**
     * Report of one tournament, built with the same bracket and match logic as Tournament and Match
     * Management so the numbers always agree.
     */
    public TournamentReport getTournamentReport(Tournament selected) {
        TournamentReport report = new TournamentReport();
        if (selected == null) return report;
        try {
            Tournament t = new TournamentService().getById(selected.getTournamentID());
            if (t == null) return report;
            report.setTotalTeams(t.getRegisteredTeams());
            report.setTournamentFormat("Best of " + t.getBestOf());

            BracketService bracketService = new BracketService();
            BracketTree tree = bracketService.getBracket(t);
            if (tree == null) return report;
            report.setBracket(tree);
            if (tree.getChampion() != null) report.setChampion(tree.getChampion().getTeamName());

            SinglyLinkedList standings = bracketService.getStandings(t);
            for (int i = 0; standings != null && i < standings.size(); i++) {
                Standing s = (Standing) standings.get(i);
                report.getStandings().add(new Object[]{i + 1, s.getTeamName(), s.getWon(), s.getLost(), s.getPlayed()});
            }

            DateTimeFormatter date = DateTimeFormatter.ofPattern("MMM d", Locale.US);
            SinglyLinkedList matches = new MatchService().getMatches(t);
            int completed = 0;
            for (int i = 0; i < matches.size(); i++) {
                MatchEntry m = (MatchEntry) matches.get(i);
                if (MatchEntry.COMPLETED.equals(m.getStatus())) completed++;
                report.getMatchResults().add(new Object[]{
                        m.getSchedule() == null ? "-" : m.getSchedule().format(date),
                        m.getRound(), m.getTeam1Name(), m.getScore(), m.getTeam2Name(), m.getStatus()});
            }
            report.setTotalMatches(completed);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return report;
    }

    public MerchandiseReport getMerchandiseReport() {
        try {
            return reportDAO.fetchMerchandiseReport();
        } catch (SQLException e) {
            e.printStackTrace();
            return new MerchandiseReport();
        }
    }

    public UserActivityReport getUserActivityReport() {
        return getUserActivityReport("Last 7 Days", "");
    }

    public UserActivityReport getUserActivityReport(String timeRange, String searchQuery) {
        try {
            return reportDAO.fetchUserActivityReport(timeRange, searchQuery);
        } catch (SQLException e) {
            e.printStackTrace();
            return new UserActivityReport();
        }
    }
}