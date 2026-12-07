package service.report;

import dao.ReportDAO;
import model.report.MerchandiseReport;
import model.report.TournamentReport;
import model.report.UserActivityReport;

import java.sql.SQLException;

public class ReportService {
    private final ReportDAO reportDAO;

    public ReportService() {
        this.reportDAO = new ReportDAO();
    }

    public ReportService(ReportDAO reportDAO) {
        this.reportDAO = reportDAO;
    }

    public TournamentReport getTournamentReport() {
        try {
            return reportDAO.fetchTournamentReport();
        } catch (SQLException e) {
            e.printStackTrace();
            return new TournamentReport();
        }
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
        try {
            return reportDAO.fetchUserActivityReport();
        } catch (SQLException e) {
            e.printStackTrace();
            return new UserActivityReport();
        }
    }
}