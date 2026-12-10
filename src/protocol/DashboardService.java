package protocol;

import dsa.SinglyLinkedList;
import database.ActivityDAO;
import database.DashboardDAO;

import java.sql.SQLException;

public class DashboardService {

    private final DashboardDAO dashboardDAO = new DashboardDAO();
    private final ActivityDAO activityDAO = new ActivityDAO();

    public int teamCount() throws SQLException { return dashboardDAO.countTeams(); }
    public int tournamentCount() throws SQLException { return dashboardDAO.countTournaments(); }
    public int matchCount() throws SQLException { return dashboardDAO.countMatches(); }

    public SinglyLinkedList tournamentSummaries(int limit) throws SQLException { return dashboardDAO.tournamentSummaries(limit); }
    public SinglyLinkedList recentActivity(int limit) throws SQLException { return activityDAO.recent(limit); }

    public int activeTournamentCount() throws SQLException { return dashboardDAO.countActiveTournaments(); }
    public java.util.List<Object[]> createdTournaments(int limit) throws SQLException { return dashboardDAO.createdTournaments(limit); }
    public java.util.List<Object[]> activityRows(int limit) throws SQLException { return dashboardDAO.recentActivity(limit); }
    public java.math.BigDecimal totalSales() throws SQLException { return dashboardDAO.totalSales(); }
    public int orderCount() throws SQLException { return dashboardDAO.countOrders(); }
}