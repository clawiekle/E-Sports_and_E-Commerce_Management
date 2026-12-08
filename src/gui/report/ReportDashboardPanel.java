package gui.report;

import dsa.SinglyLinkedList;
import gui.BracketDiagram;
import gui.Theme;
import gui.merch.ProfileBadge;
import model.Tournament;
import model.report.MerchandiseReport;
import model.report.TournamentReport;
import model.report.UserActivityReport;
import service.report.ReportService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class ReportDashboardPanel extends JPanel {

    private static final Color MAROON_BG      = new Color(74, 10, 20);
    private static final Color CREAM_BG       = new Color(255, 249, 232);
    private static final Color CARD_GRAY      = new Color(230, 230, 226);
    private static final Color CARD_DARK_GRAY = new Color(216, 216, 212);
    private static final Color BUTTON_GRAY    = new Color(208, 210, 212);
    private static final Color BUTTON_BLUE    = new Color(152, 168, 214);
    private static final Color TEXT_DARK      = new Color(35, 35, 35);
    private static final Color TEXT_MUTED     = new Color(100, 100, 100);
    private static final Color LINK_BLUE      = new Color(45, 130, 210);
    private static final Color BORDER_LIGHT   = new Color(200, 200, 195);

    private static final String VIEW_DASHBOARD          = "DASHBOARD";
    private static final String VIEW_TOURNAMENT         = "TOURNAMENT";
    private static final String VIEW_TOURNAMENT_STAND   = "TOURNAMENT_STAND";
    private static final String VIEW_TOURNAMENT_MATCHES = "TOURNAMENT_MATCHES";
    private static final String VIEW_MERCH              = "MERCH";
    private static final String VIEW_MERCH_MOVERS       = "MERCH_MOVERS";
    private static final String VIEW_MERCH_INVENTORY    = "MERCH_INVENTORY";
    private static final String VIEW_USER_ACTIVITY      = "USER_ACTIVITY";

    private final ReportService reportService;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel container = new JPanel(cardLayout);

    private JLabel lblChampion, lblTotalTeams, lblTotalMatches, lblFormat;
    private DefaultTableModel standingPreviewModel, standingFullModel, matchResultsModel;
    private final JComboBox<Tournament> cmbTournament = new JComboBox<>();
    private final JPanel bracketHolder = new JPanel(new BorderLayout());
    private boolean fillingTournaments = false;

    private JLabel lblBestSelling, lblTotalSales, lblRemainingStock, lblInvTotalRemaining, lblInvStockValue;
    private DefaultTableModel recentOrdersModel, topMoversModel, inventoryModel;

    private DefaultTableModel recentActivityModel, fansModel, transactionsModel, merchPurchasesModel;
    private JComboBox<String> cmbTimeRange;
    private JTextField txtActivitySearch;
    private CardLayout userActivityTabLayout;
    private JPanel userActivityTabContent;

    public ReportDashboardPanel(ReportService reportService) {
        this.reportService = reportService;
        setLayout(new BorderLayout());
        setBackground(CREAM_BG);

        container.setBackground(CREAM_BG);
        container.add(buildDashboardView(), VIEW_DASHBOARD);
        container.add(buildTournamentOverview(), VIEW_TOURNAMENT);
        container.add(buildTournamentStandingsFull(), VIEW_TOURNAMENT_STAND);
        container.add(buildTournamentMatchesFull(), VIEW_TOURNAMENT_MATCHES);
        container.add(buildMerchandiseOverview(), VIEW_MERCH);
        container.add(buildMerchandiseMovers(), VIEW_MERCH_MOVERS);
        container.add(buildMerchandiseInventory(), VIEW_MERCH_INVENTORY);
        container.add(buildUserActivityView(), VIEW_USER_ACTIVITY);

        cmbTournament.addActionListener(e -> { if (!fillingTournaments) showSelectedTournament(); });
        add(container, BorderLayout.CENTER);
        cardLayout.show(container, VIEW_DASHBOARD);
    }

    public ReportDashboardPanel() {
        this(new ReportService());
    }

    /** Called when Reports is opened from the sidebar, so the figures are never stale. */
    public void refresh() {
        loadTournamentData();
    }

    /** Reloads the tournament list, keeping the current choice, then shows that tournament. */
    public void loadTournamentData() {
        Tournament previous = (Tournament) cmbTournament.getSelectedItem();
        SinglyLinkedList tournaments = reportService.getTournaments();
        fillingTournaments = true;
        cmbTournament.removeAllItems();
        int keep = -1;
        int started = -1;
        for (int i = 0; i < tournaments.size(); i++) {
            Tournament t = (Tournament) tournaments.get(i);
            cmbTournament.addItem(t);
            if (previous != null && previous.getTournamentID() == t.getTournamentID()) keep = i;
            if (started < 0 && (t.getStatus() == Tournament.Status.ONGOING
                    || t.getStatus() == Tournament.Status.COMPLETED)) started = i;
        }
        // first time: the newest tournament that actually has matches
        if (cmbTournament.getItemCount() > 0) cmbTournament.setSelectedIndex(keep >= 0 ? keep : Math.max(0, started));
        fillingTournaments = false;
        showSelectedTournament();
    }

    private void showSelectedTournament() {
        TournamentReport data = reportService.getTournamentReport((Tournament) cmbTournament.getSelectedItem());
        bracketHolder.removeAll();
        if (data.getBracket() == null) {
            JLabel none = new JLabel("No bracket has been created yet.", SwingConstants.CENTER);
            none.setFont(new Font("Segoe UI", Font.ITALIC, 12));
            none.setForeground(TEXT_MUTED);
            bracketHolder.add(none, BorderLayout.CENTER);
        } else {
            BracketDiagram diagram = new BracketDiagram(data.getBracket());
            diagram.setBackground(CARD_GRAY);
            JScrollPane scroll = new JScrollPane(diagram);
            scroll.setBorder(null);
            scroll.getViewport().setBackground(CARD_GRAY);
            bracketHolder.add(scroll, BorderLayout.CENTER);
        }
        bracketHolder.revalidate();
        bracketHolder.repaint();

        lblChampion.setText(data.getChampion());
        lblTotalTeams.setText(String.valueOf(data.getTotalTeams()));
        lblTotalMatches.setText(String.valueOf(data.getTotalMatches()));
        lblFormat.setText(data.getTournamentFormat());

        standingPreviewModel.setRowCount(0);
        standingFullModel.setRowCount(0);
        for (int i = 0; i < data.getStandings().size(); i++) {
            Object[] row = data.getStandings().get(i);
            standingFullModel.addRow(row);
            if (i < 5) standingPreviewModel.addRow(row);
        }

        matchResultsModel.setRowCount(0);
        for (Object[] row : data.getMatchResults()) {
            matchResultsModel.addRow(row);
        }
    }

    public void loadMerchandiseData() {
        MerchandiseReport data = reportService.getMerchandiseReport();
        lblBestSelling.setText(data.getBestSellingItem());
        lblTotalSales.setText(String.format("P%.2f", data.getTotalSales()));
        lblRemainingStock.setText(data.getTotalAvailableUnits() + " / " + data.getTotalStartingUnits() + " in Stock");
        lblInvTotalRemaining.setText("Total Remaining: " + data.getTotalAvailableUnits() + " items");
        lblInvStockValue.setText(String.format("Stock Value: P%.2f", data.getTotalStockValue()));

        inventoryModel.setRowCount(0);
        for (Object[] row : data.getInventoryRows()) {
            inventoryModel.addRow(row);
        }

        recentOrdersModel.setRowCount(0);
        for (Object[] row : data.getRecentOrders()) {
            recentOrdersModel.addRow(row);
        }

        topMoversModel.setRowCount(0);
        for (Object[] row : data.getTopProductMovers()) {
            topMoversModel.addRow(row);
        }
    }

    public void loadUserActivityData() {
        String range = (cmbTimeRange != null && cmbTimeRange.getSelectedItem() != null)
                ? cmbTimeRange.getSelectedItem().toString() : "This Week";
        String query = (txtActivitySearch != null) ? txtActivitySearch.getText() : "";

        UserActivityReport data = reportService.getUserActivityReport(range, query);

        recentActivityModel.setRowCount(0);
        for (Object[] row : data.getRecentActivities()) recentActivityModel.addRow(row);

        fansModel.setRowCount(0);
        for (Object[] row : data.getRegisteredFans()) fansModel.addRow(row);

        transactionsModel.setRowCount(0);
        for (Object[] row : data.getTransactions()) transactionsModel.addRow(row);

        merchPurchasesModel.setRowCount(0);
        for (Object[] row : data.getMerchandisePurchases()) merchPurchasesModel.addRow(row);
    }

    private JPanel buildDashboardView() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(CREAM_BG);
        panel.add(createHeader("REPORT MANAGEMENT", null), BorderLayout.NORTH);

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);

        JPanel row = new JPanel(new GridLayout(1, 3, 24, 0));
        row.setOpaque(false);
        row.setPreferredSize(new Dimension(900, 360));
        row.setMinimumSize(new Dimension(720, 340));

        row.add(createCategoryCard(
                "Tournament Report",
                "<html><center>Tournament Standing, Match Result, Tournament Bracket, and Champion History</center></html>",
                () -> { loadTournamentData(); cardLayout.show(container, VIEW_TOURNAMENT); }
        ));
        row.add(createCategoryCard(
                "Merchandise Report",
                "<html><center>Sales Report, Inventory/Stock Report, Sales by Team, and Daily/Weekly/Monthly/Yearly Sales</center></html>",
                () -> { loadMerchandiseData(); cardLayout.show(container, VIEW_MERCH); }
        ));
        row.add(createCategoryCard(
                "User Activities Report",
                "<html><center>Registered Teams, Registered Fans, Merchandises Purchases, Token Transactions</center></html>",
                () -> { loadUserActivityData(); cardLayout.show(container, VIEW_USER_ACTIVITY); }
        ));

        center.add(row);
        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildTournamentOverview() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(CREAM_BG);
        panel.add(createHeader("TOURNAMENT REPORT", VIEW_DASHBOARD), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(0, 25, 25, 25));

        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 16, 0));
        kpiRow.setOpaque(false);
        kpiRow.setPreferredSize(new Dimension(0, 95));

        lblChampion = new JLabel("—");
        lblTotalTeams = new JLabel("0");
        lblTotalMatches = new JLabel("0");
        lblFormat = new JLabel("—");

        kpiRow.add(createMaroonStatCard("Champion", lblChampion, ""));
        kpiRow.add(createMaroonStatCard("Total Teams", lblTotalTeams, "Participated"));
        kpiRow.add(createMaroonStatCard("Total Matches", lblTotalMatches, "Completed"));
        kpiRow.add(createMaroonStatCard("Tournament Format", lblFormat, ""));

        JPanel mainGrid = new JPanel(new GridLayout(1, 2, 20, 0));
        mainGrid.setOpaque(false);

        JPanel leftCol = new JPanel(new GridLayout(2, 1, 0, 18));
        leftCol.setOpaque(false);

        RoundedPanel standingCard = new RoundedPanel(18, CARD_GRAY);
        standingCard.setLayout(new BorderLayout(0, 10));
        standingCard.setBorder(new EmptyBorder(16, 18, 12, 18));
        standingCard.add(createCardTitle("Tournament Standing"), BorderLayout.NORTH);

        String[] standingCols = {"#", "Team Name", "Wins", "Losses", "Matches Done"};
        standingPreviewModel = createReadOnlyModel(standingCols);
        standingCard.add(wrapTable(standingPreviewModel, CARD_GRAY), BorderLayout.CENTER);
        standingCard.add(createLinkLabel("View Full History →", VIEW_TOURNAMENT_STAND), BorderLayout.SOUTH);

        RoundedPanel matchCard = new RoundedPanel(18, CARD_GRAY);
        matchCard.setLayout(new BorderLayout(0, 10));
        matchCard.setBorder(new EmptyBorder(16, 18, 12, 18));
        matchCard.add(createCardTitle("Match Results"), BorderLayout.NORTH);

        String[] matchCols = {"Date", "Round", "Team 1", "Score", "Team 2", "Status"};
        matchResultsModel = createReadOnlyModel(matchCols);
        matchCard.add(wrapTable(matchResultsModel, CARD_GRAY), BorderLayout.CENTER);
        matchCard.add(createLinkLabel("View All Matches →", VIEW_TOURNAMENT_MATCHES), BorderLayout.SOUTH);

        leftCol.add(standingCard);
        leftCol.add(matchCard);

        RoundedPanel bracketCard = new RoundedPanel(18, CARD_GRAY);
        bracketCard.setLayout(new BorderLayout(0, 10));
        bracketCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        bracketCard.add(createCardTitle("Tournament Bracket"), BorderLayout.NORTH);
        bracketHolder.setOpaque(false);
        bracketCard.add(bracketHolder, BorderLayout.CENTER);

        mainGrid.add(leftCol);
        mainGrid.add(bracketCard);

        JLabel pick = new JLabel("Tournament:");
        pick.setFont(new Font("Segoe UI", Font.BOLD, 12));
        cmbTournament.setPreferredSize(new Dimension(260, 30));
        JPanel picker = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        picker.setOpaque(false);
        picker.add(pick);
        picker.add(cmbTournament);

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(picker, BorderLayout.NORTH);
        top.add(kpiRow, BorderLayout.CENTER);

        body.add(top, BorderLayout.NORTH);
        body.add(mainGrid, BorderLayout.CENTER);
        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildTournamentStandingsFull() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(CREAM_BG);
        panel.add(createHeader("TOURNAMENT REPORT", VIEW_TOURNAMENT), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(0, 25, 25, 25));

        RoundedPanel card = new RoundedPanel(18, CARD_GRAY);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(20, 24, 20, 24));
        card.add(createCardTitle("Tournament Standing"), BorderLayout.NORTH);

        standingFullModel = createReadOnlyModel(new String[]{"#", "Team Name", "Wins", "Losses", "Matches Done"});
        card.add(wrapTable(standingFullModel, CARD_GRAY), BorderLayout.CENTER);

        body.add(card, BorderLayout.CENTER);
        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildTournamentMatchesFull() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(CREAM_BG);
        panel.add(createHeader("TOURNAMENT REPORT", VIEW_TOURNAMENT), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(0, 25, 25, 25));

        JTextField search = new JTextField();
        search.setPreferredSize(new Dimension(0, 36));
        search.setToolTipText("Search team or match...");
        body.add(search, BorderLayout.NORTH);

        RoundedPanel card = new RoundedPanel(18, CARD_GRAY);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(16, 18, 16, 18));
        JScrollPane allMatches = wrapTable(matchResultsModel, Color.WHITE);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(matchResultsModel);
        ((JTable) allMatches.getViewport().getView()).setRowSorter(sorter);
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            private void apply() {
                String q = search.getText().trim();
                sorter.setRowFilter(q.isEmpty() ? null
                        : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(q)));
            }
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { apply(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { apply(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { apply(); }
        });
        card.add(allMatches, BorderLayout.CENTER);
        body.add(card, BorderLayout.CENTER);

        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildMerchandiseOverview() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(CREAM_BG);
        panel.add(createHeader("MERCHANDISE REPORT", VIEW_DASHBOARD), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(0, 25, 25, 25));

        JPanel topRow = new JPanel(new GridLayout(1, 3, 18, 0));
        topRow.setOpaque(false);
        topRow.setPreferredSize(new Dimension(0, 260));

        RoundedPanel salesCard = new RoundedPanel(16, CARD_GRAY);
        salesCard.setLayout(new BorderLayout(0, 10));
        salesCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        salesCard.add(createCardTitle("Sales by Team"), BorderLayout.NORTH);

        RoundedPanel moversCard = new RoundedPanel(16, CARD_GRAY);
        moversCard.setLayout(new BorderLayout(0, 10));
        moversCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        moversCard.add(createCardTitle("TOP PRODUCT MOVERS"), BorderLayout.NORTH);
        JButton btnViewAllMerch = createActionButton("VIEW ALL MERCH", BUTTON_BLUE, Color.WHITE);
        btnViewAllMerch.addActionListener(e -> cardLayout.show(container, VIEW_MERCH_MOVERS));
        moversCard.add(btnViewAllMerch, BorderLayout.SOUTH);

        RoundedPanel invCard = new RoundedPanel(16, CARD_GRAY);
        invCard.setLayout(new BorderLayout(0, 10));
        invCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        invCard.add(createCardTitle("INVENTORY & STOCKS"), BorderLayout.NORTH);
        JButton btnRestock = createActionButton("RESTOCK ALERT", MAROON_BG, Color.WHITE);
        btnRestock.addActionListener(e -> cardLayout.show(container, VIEW_MERCH_INVENTORY));
        invCard.add(btnRestock, BorderLayout.SOUTH);

        topRow.add(salesCard);
        topRow.add(moversCard);
        topRow.add(invCard);

        RoundedPanel ordersCard = new RoundedPanel(16, CARD_GRAY);
        ordersCard.setLayout(new BorderLayout(0, 10));
        ordersCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        ordersCard.add(createCardTitle("RECENT ORDERS & TRANSACTIONS"), BorderLayout.NORTH);

        recentOrdersModel = createReadOnlyModel(new String[]{
                "ORDER ID", "DATE & TIME", "CUSTOMER USERNAME", "ITEMS ORDERED", "TOTAL AMOUNT", "ORDER STATUS"
        });
        ordersCard.add(wrapTable(recentOrdersModel, Color.WHITE), BorderLayout.CENTER);

        body.add(topRow, BorderLayout.NORTH);
        body.add(ordersCard, BorderLayout.CENTER);
        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildMerchandiseMovers() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(CREAM_BG);
        panel.add(createHeader("MERCHANDISE REPORT", VIEW_MERCH), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(0, 25, 25, 25));

        JPanel kpiRow = new JPanel(new GridLayout(1, 3, 18, 0));
        kpiRow.setOpaque(false);
        kpiRow.setPreferredSize(new Dimension(0, 110));

        lblBestSelling = new JLabel("—");
        lblTotalSales = new JLabel("P0.00");
        lblRemainingStock = new JLabel("0 / 0 in Stock");

        kpiRow.add(createWhiteStatCard("BEST SELLING ITEM", lblBestSelling));
        kpiRow.add(createWhiteStatCard("TOTAL SALES TODAY", lblTotalSales));
        kpiRow.add(createWhiteStatCard("REMAINING STOCK", lblRemainingStock));

        RoundedPanel tableCard = new RoundedPanel(16, CARD_GRAY);
        tableCard.setLayout(new BorderLayout(0, 12));
        tableCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        tableCard.add(createCardTitle("Recent Orders & Transactions"), BorderLayout.NORTH);

        topMoversModel = createReadOnlyModel(new String[]{
                "RANK", "PRODUCT", "CATEGORY", "UNIT PRICE", "UNIT SOLD", "TOTAL REVENUE"
        });
        tableCard.add(wrapTable(topMoversModel, Color.WHITE), BorderLayout.CENTER);

        body.add(kpiRow, BorderLayout.NORTH);
        body.add(tableCard, BorderLayout.CENTER);
        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildMerchandiseInventory() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(CREAM_BG);
        panel.add(createHeader("MERCHANDISE REPORT", VIEW_MERCH), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(0, 25, 25, 25));

        RoundedPanel card = new RoundedPanel(16, CARD_GRAY);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(20, 22, 20, 22));
        card.add(createCardTitle("Inventory & Stocks"), BorderLayout.NORTH);

        inventoryModel = createReadOnlyModel(new String[]{
                "ITEM & TEAM", "CATEGORY", "UNIT PRICE", "STARTING STOCK", "SOLD TODAY", "REMAINING STOCK", "STATUS"
        });
        card.add(wrapTable(inventoryModel, Color.WHITE), BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 24, 0));
        footer.setOpaque(false);
        lblInvTotalRemaining = new JLabel("Total Remaining: 0 items");
        lblInvStockValue = new JLabel("Stock Value: P0.00");
        lblInvTotalRemaining.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblInvStockValue.setFont(new Font("Segoe UI", Font.BOLD, 13));
        footer.add(lblInvTotalRemaining);
        footer.add(lblInvStockValue);
        card.add(footer, BorderLayout.SOUTH);

        body.add(card, BorderLayout.CENTER);
        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    // ------------------------------------------------------------------
    // USER ACTIVITIES REPORT (tabbed)
    // ------------------------------------------------------------------

    private JPanel buildUserActivityView() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(CREAM_BG);
        panel.add(createHeader("USER ACTIVITIES REPORT", VIEW_DASHBOARD), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(0, 25, 25, 25));

        String[] tabKeys = {"TAB_RECENT", "TAB_FANS", "TAB_TRANSACTIONS", "TAB_PURCHASES"};
        String[] tabLabels = {"Recent Activity", "Fans", "Transactions", "Merchandise Purchases"};
        JButton[] tabButtons = new JButton[tabLabels.length];

        JPanel tabBar = new JPanel(new GridLayout(1, 4, 0, 0));
        tabBar.setPreferredSize(new Dimension(0, 42));
        tabBar.setBorder(BorderFactory.createLineBorder(BORDER_LIGHT, 1));

        userActivityTabLayout = new CardLayout();
        userActivityTabContent = new JPanel(userActivityTabLayout);
        userActivityTabContent.setOpaque(false);

        for (int i = 0; i < tabLabels.length; i++) {
            final int idx = i;
            JButton btn = new JButton(tabLabels[i]);
            btn.setBackground(CARD_GRAY);
            btn.setForeground(TEXT_DARK);
            btn.setFocusPainted(false);
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            styleTabButton(btn, i == 0);

            btn.addActionListener(e -> {
                for (int j = 0; j < tabButtons.length; j++) {
                    styleTabButton(tabButtons[j], j == idx);
                }
                userActivityTabLayout.show(userActivityTabContent, tabKeys[idx]);
            });

            tabButtons[i] = btn;
            tabBar.add(btn);
        }

        userActivityTabContent.add(buildRecentActivityTab(), tabKeys[0]);
        userActivityTabContent.add(buildFansTab(), tabKeys[1]);
        userActivityTabContent.add(buildTransactionsTab(), tabKeys[2]);
        userActivityTabContent.add(buildMerchandisePurchasesTab(), tabKeys[3]);

        body.add(tabBar, BorderLayout.NORTH);
        body.add(userActivityTabContent, BorderLayout.CENTER);
        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    private void styleTabButton(JButton btn, boolean active) {
        btn.setFont(new Font("Segoe UI", active ? Font.BOLD : Font.PLAIN, 13));
        if (active) {
            btn.setBorder(BorderFactory.createMatteBorder(0, 0, 3, 1, MAROON_BG));
        } else {
            btn.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER_LIGHT));
        }
    }

    private JPanel buildRecentActivityTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setOpaque(false);

        JPanel filterRow = new JPanel(new BorderLayout(16, 0));
        filterRow.setOpaque(false);

        JPanel leftFilter = new JPanel(new BorderLayout(0, 4));
        leftFilter.setOpaque(false);
        JLabel lblRange = new JLabel("Time Range");
        lblRange.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblRange.setForeground(TEXT_MUTED);
        cmbTimeRange = new JComboBox<>(new String[]{"Today", "This Week", "This Month", "All Time"});
        cmbTimeRange.setSelectedItem("This Week");
        cmbTimeRange.setPreferredSize(new Dimension(220, 34));
        cmbTimeRange.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbTimeRange.addActionListener(e -> loadUserActivityData());
        leftFilter.add(lblRange, BorderLayout.NORTH);
        leftFilter.add(cmbTimeRange, BorderLayout.CENTER);

        JPanel rightFilter = new JPanel(new BorderLayout(8, 0));
        rightFilter.setOpaque(false);
        rightFilter.setBorder(new EmptyBorder(18, 0, 0, 0));
        txtActivitySearch = new JTextField();
        txtActivitySearch.setPreferredSize(new Dimension(0, 34));
        txtActivitySearch.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtActivitySearch.setToolTipText("Search by user, item, or reference...");
        txtActivitySearch.addActionListener(e -> loadUserActivityData());

        JButton btnRefresh = createActionButton("Filter", CARD_GRAY, TEXT_DARK);
        btnRefresh.setPreferredSize(new Dimension(80, 34));
        btnRefresh.addActionListener(e -> loadUserActivityData());

        rightFilter.add(txtActivitySearch, BorderLayout.CENTER);
        rightFilter.add(btnRefresh, BorderLayout.EAST);

        filterRow.add(leftFilter, BorderLayout.WEST);
        filterRow.add(rightFilter, BorderLayout.CENTER);

        JPanel tableSection = new JPanel(new BorderLayout(0, 8));
        tableSection.setOpaque(false);
        JLabel title = new JLabel("Recent Activity");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        tableSection.add(title, BorderLayout.NORTH);

        recentActivityModel = createReadOnlyModel(new String[]{"Time", "User", "Activity", "Details", "Type"});
        JScrollPane scroll = wrapTable(recentActivityModel, Color.WHITE);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_LIGHT, 1));
        tableSection.add(scroll, BorderLayout.CENTER);

        panel.add(filterRow, BorderLayout.NORTH);
        panel.add(tableSection, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildFansTab() {
        RoundedPanel card = new RoundedPanel(14, Color.WHITE);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_LIGHT, 1),
                new EmptyBorder(18, 20, 18, 20)
        ));

        JLabel title = new JLabel("Registered Fans");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        card.add(title, BorderLayout.NORTH);

        fansModel = createReadOnlyModel(new String[]{"Fans Profile", "Team Affinity", "Recent Purchase", "Status"});
        card.add(wrapTable(fansModel, Color.WHITE), BorderLayout.CENTER);
        return card;
    }

    private JPanel buildTransactionsTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);

        JLabel title = new JLabel("Transactions");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        panel.add(title, BorderLayout.NORTH);

        transactionsModel = createReadOnlyModel(new String[]{
                "Transaction ID", "Fan Profile", "Type", "Payment", "Details/Items", "Amount", "Status"
        });
        JScrollPane scroll = wrapTable(transactionsModel, Color.WHITE);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_LIGHT, 1));
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildMerchandisePurchasesTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);

        JLabel title = new JLabel("Merchandise Purchases");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        panel.add(title, BorderLayout.NORTH);

        merchPurchasesModel = createReadOnlyModel(new String[]{
                "ORDER ID", "Fan Profile", "Item Details", "Pickup/Delivery", "Amount", "Status"
        });
        JScrollPane scroll = wrapTable(merchPurchasesModel, Color.WHITE);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_LIGHT, 1));
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    // ------------------------------------------------------------------
    // Shared helpers
    // ------------------------------------------------------------------

    private JPanel createHeader(String titleText, String backTarget) {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(25, 25, 16, 25));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        left.setOpaque(false);

        if (backTarget != null) {
            JButton backBtn = new JButton("<");
            backBtn.setFont(new Font("SansSerif", Font.BOLD, 16));
            backBtn.setBackground(CARD_GRAY);
            backBtn.setFocusPainted(false);
            backBtn.setPreferredSize(new Dimension(36, 36));
            backBtn.setMargin(new Insets(0, 0, 0, 0));   // otherwise "<" is cut to "..."
            backBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            backBtn.addActionListener(e -> cardLayout.show(container, backTarget));
            left.add(backBtn);
        }

        JLabel title = new JLabel(titleText);
        title.setFont(Theme.TITLE);
        title.setForeground(Color.BLACK);
        left.add(title);

        header.add(left, BorderLayout.WEST);
        header.add(new ProfileBadge("Admin"), BorderLayout.EAST);
        return header;
    }

    private JPanel createCategoryCard(String title, String descHtml, Runnable onClick) {
        Theme.Card card = new Theme.Card(Theme.CARD_GRAY, 20);
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(30, 22, 24, 22));
        card.setPreferredSize(new Dimension(280, 360));
        card.setMinimumSize(new Dimension(220, 340));

        JLabel lblTitle = new JLabel(title, SwingConstants.CENTER);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblTitle.setForeground(Theme.MAROON);

        // fixed-width HTML label: it always wraps and always paints (JTextPane was hidden by the look and feel)
        String plain = descHtml.replaceAll("<[^>]*>", "").trim();
        JLabel lblDesc = new JLabel("<html><div style='text-align:center;width:200px;'>" + plain + "</div></html>",
                SwingConstants.CENTER);
        lblDesc.setFont(Theme.BASE.deriveFont(14f));
        lblDesc.setForeground(Theme.TEXT_MUTED);
        lblDesc.setVerticalAlignment(SwingConstants.TOP);
        JPanel descWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        descWrap.setOpaque(false);
        descWrap.add(lblDesc);

        JButton btn = new Theme.Btn("View All", Theme.MAROON, Theme.INK);
        btn.setPreferredSize(new Dimension(0, 40));
        btn.addActionListener(e -> onClick.run());

        card.add(lblTitle, BorderLayout.NORTH);
        card.add(descWrap, BorderLayout.CENTER);
        card.add(btn, BorderLayout.SOUTH);
        return card;
    }

    private JPanel createMaroonStatCard(String label, JLabel valueLabel, String subtext) {
        RoundedPanel card = new RoundedPanel(14, MAROON_BG);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(14, 18, 14, 18));

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lbl.setForeground(new Color(220, 200, 200));

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        valueLabel.setForeground(Color.WHITE);

        card.add(lbl);
        card.add(Box.createVerticalStrut(6));
        card.add(valueLabel);

        if (!subtext.isEmpty()) {
            JLabel sub = new JLabel(subtext);
            sub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            sub.setForeground(new Color(200, 180, 180));
            card.add(Box.createVerticalStrut(4));
            card.add(sub);
        }
        return card;
    }

    private JPanel createWhiteStatCard(String label, JLabel valueLabel) {
        RoundedPanel card = new RoundedPanel(12, Color.WHITE).outlined(MAROON_BG);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(14, 18, 14, 18));
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lbl.setForeground(TEXT_MUTED);

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        valueLabel.setForeground(TEXT_DARK);

        card.add(lbl);
        card.add(Box.createVerticalStrut(8));
        card.add(valueLabel);
        return card;
    }

    private JLabel createCardTitle(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lbl.setForeground(TEXT_DARK);
        return lbl;
    }

    private JButton createActionButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JLabel createLinkLabel(String text, String targetView) {
        JLabel link = new JLabel(text, SwingConstants.RIGHT);
        link.setFont(new Font("Segoe UI", Font.BOLD, 11));
        link.setForeground(LINK_BLUE);
        link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        link.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                cardLayout.show(container, targetView);
            }
        });
        return link;
    }

    private DefaultTableModel createReadOnlyModel(String[] cols) {
        return new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private JScrollPane wrapTable(DefaultTableModel model, Color viewportBg) {
        JTable table = new JTable(model);
        table.setRowHeight(32);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 11));
        table.getTableHeader().setBackground(CARD_DARK_GRAY);
        table.getTableHeader().setReorderingAllowed(false);   // headings cannot be dragged around
        table.getTableHeader().setResizingAllowed(false);
        table.setShowVerticalLines(false);
        table.setGridColor(BORDER_LIGHT);

        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(center);
        }

        // table blends into its rounded card: same fill, thin divider lines, no hard white box
        table.setBackground(viewportBg);
        table.setFillsViewportHeight(true);
        table.setShowHorizontalLines(true);
        table.setIntercellSpacing(new Dimension(0, 1));
        center.setOpaque(false);
        table.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_LIGHT));
        table.getTableHeader().setOpaque(true);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setViewportBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setBackground(viewportBg);
        JPanel corner = new JPanel();
        corner.setBackground(CARD_DARK_GRAY);
        scroll.setCorner(JScrollPane.UPPER_RIGHT_CORNER, corner);
        return scroll;
    }

    private static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color bgColor;
        private Color outline;   // optional rounded outline that follows the card's shape

        public RoundedPanel(int radius, Color bgColor) {
            this.radius = radius;
            this.bgColor = bgColor;
            setOpaque(false);
        }

        RoundedPanel outlined(Color c) { this.outline = c; return this; }

        @Override protected void paintBorder(Graphics g) {
            super.paintBorder(g);
            if (outline == null) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(outline);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.dispose();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bgColor);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.dispose();
        }
    }
}