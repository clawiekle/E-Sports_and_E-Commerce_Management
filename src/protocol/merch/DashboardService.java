package protocol.merch;

import database.ActivityDAO;
import database.merchandise.*;
import dsa.SinglyLinkedList;

import java.sql.SQLException;

public class DashboardService {

    private final DashboardDAO dashboardDAO = new DashboardDAO();
    private final ActivityDAO activityDAO = new ActivityDAO();

    public int teamCount() throws SQLException { return dashboardDAO.countTeams(); }
    public int tournamentCount() throws SQLException { return dashboardDAO.countTournaments(); }
    public int matchCount() throws SQLException { return dashboardDAO.countMatches(); }

    /** ADDED (Merchandise): total sales from all orders. */
    public java.math.BigDecimal merchandiseSales() throws SQLException { return dashboardDAO.totalSales(); }

    public SinglyLinkedList tournamentSummaries(int limit) throws SQLException { return dashboardDAO.tournamentSummaries(limit); }
    public SinglyLinkedList recentActivity(int limit) throws SQLException { return activityDAO.recent(limit); }
}