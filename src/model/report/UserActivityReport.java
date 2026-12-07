package model.report;

import java.util.ArrayList;
import java.util.List;

public class UserActivityReport {
    private List<Object[]> recentActivities;
    private List<Object[]> registeredFans;
    private List<Object[]> transactions;
    private List<Object[]> merchandisePurchases;

    public UserActivityReport() {
        this.recentActivities = new ArrayList<>();
        this.registeredFans = new ArrayList<>();
        this.transactions = new ArrayList<>();
        this.merchandisePurchases = new ArrayList<>();
    }

    public List<Object[]> getRecentActivities() { return recentActivities; }
    public void setRecentActivities(List<Object[]> recentActivities) { this.recentActivities = recentActivities; }

    public List<Object[]> getRegisteredFans() { return registeredFans; }
    public void setRegisteredFans(List<Object[]> registeredFans) { this.registeredFans = registeredFans; }

    public List<Object[]> getTransactions() { return transactions; }
    public void setTransactions(List<Object[]> transactions) { this.transactions = transactions; }

    public List<Object[]> getMerchandisePurchases() { return merchandisePurchases; }
    public void setMerchandisePurchases(List<Object[]> merchandisePurchases) { this.merchandisePurchases = merchandisePurchases; }}