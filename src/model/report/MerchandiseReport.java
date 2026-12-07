package model.report;

import java.util.ArrayList;
import java.util.List;

public class MerchandiseReport {
    private String bestSellingItem;
    private double totalSales;
    private int totalAvailableUnits;
    private int totalStartingUnits;
    private double totalStockValue;
    private List<Object[]> salesByTeam;
    private List<Object[]> topProductMovers;
    private List<Object[]> inventoryRows;
    private List<Object[]> recentOrders;

    public MerchandiseReport() {
        this.bestSellingItem = "—";
        this.totalSales = 0.0;
        this.totalAvailableUnits = 0;
        this.totalStartingUnits = 0;
        this.totalStockValue = 0.0;
        this.salesByTeam = new ArrayList<>();
        this.topProductMovers = new ArrayList<>();
        this.inventoryRows = new ArrayList<>();
        this.recentOrders = new ArrayList<>();
    }

    public String getBestSellingItem() { return bestSellingItem; }
    public void setBestSellingItem(String bestSellingItem) { this.bestSellingItem = bestSellingItem; }

    public double getTotalSales() { return totalSales; }
    public void setTotalSales(double totalSales) { this.totalSales = totalSales; }

    public int getTotalAvailableUnits() { return totalAvailableUnits; }
    public void setTotalAvailableUnits(int totalAvailableUnits) { this.totalAvailableUnits = totalAvailableUnits; }

    public int getTotalStartingUnits() { return totalStartingUnits; }
    public void setTotalStartingUnits(int totalStartingUnits) { this.totalStartingUnits = totalStartingUnits; }

    public double getTotalStockValue() { return totalStockValue; }
    public void setTotalStockValue(double totalStockValue) { this.totalStockValue = totalStockValue; }

    public List<Object[]> getSalesByTeam() { return salesByTeam; }
    public void setSalesByTeam(List<Object[]> salesByTeam) { this.salesByTeam = salesByTeam; }

    public List<Object[]> getTopProductMovers() { return topProductMovers; }
    public void setTopProductMovers(List<Object[]> topProductMovers) { this.topProductMovers = topProductMovers; }

    public List<Object[]> getInventoryRows() { return inventoryRows; }
    public void setInventoryRows(List<Object[]> inventoryRows) { this.inventoryRows = inventoryRows; }

    public List<Object[]> getRecentOrders() { return recentOrders; }
    public void setRecentOrders(List<Object[]> recentOrders) { this.recentOrders = recentOrders; }}