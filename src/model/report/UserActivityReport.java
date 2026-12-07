package model.report;

import java.util.ArrayList;
import java.util.List;

public class UserActivityReport {
    private int registeredTeams;
    private int registeredFans;
    private int totalPurchases;
    private int tokenTransactions;
    private List<Object[]> activityLogs;

    public UserActivityReport() {
        this.registeredTeams = 0;
        this.registeredFans = 0;
        this.totalPurchases = 0;
        this.tokenTransactions = 0;
        this.activityLogs = new ArrayList<>();
    }

    public int getRegisteredTeams() { return registeredTeams; }
    public void setRegisteredTeams(int registeredTeams) { this.registeredTeams = registeredTeams; }

    public int getRegisteredFans() { return registeredFans; }
    public void setRegisteredFans(int registeredFans) { this.registeredFans = registeredFans; }

    public int getTotalPurchases() { return totalPurchases; }
    public void setTotalPurchases(int totalPurchases) { this.totalPurchases = totalPurchases; }

    public int getTokenTransactions() { return tokenTransactions; }
    public void setTokenTransactions(int tokenTransactions) { this.tokenTransactions = tokenTransactions; }

    public List<Object[]> getActivityLogs() { return activityLogs; }
    public void setActivityLogs(List<Object[]> activityLogs) { this.activityLogs = activityLogs; }
}
