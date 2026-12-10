package gui.report;

import dsa.SinglyLinkedList;
import gui.Theme;
import gui.merch.ProfileBadge;
import model.Tournament;
import model.report.MerchandiseReport;
import model.report.TournamentReport;
import model.report.UserActivityReport;
import protocol.report.ReportService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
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
    private boolean highlightChampion = false;           // rank 1 gold once a champion exists
    private JLabel lblChampion2, lblTotalMatches2, lblFormat2;   // KPI copies on the matches page
    private JPanel matchListPanel;
    private JTextField matchSearch;
    private JPanel salesByTeamList, moversMiniList, stockMiniList;

    private JLabel lblBestSelling, lblTotalSales, lblRemainingStock, lblInvTotalRemaining, lblInvStockValue;
    private DefaultTableModel recentOrdersModel, topMoversModel, inventoryModel;

    private DefaultTableModel recentActivityModel, fansModel, transactionsModel, merchPurchasesModel;
    private JComboBox<String> cmbTimeRange;
    private JTextField txtActivitySearch;
    private JComboBox<String> cmbFansRange;           // own time range for the Fans tab
    private JTextField txtFansSearch, txtTransactionsSearch, txtPurchasesSearch;   // each tab searches on its own
    private JComboBox<String> cmbTransactionsRange;   // own time range for the Transactions tab
    private JComboBox<String> cmbPurchasesRange;      // own time range for the Merchandise Purchases tab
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
        cardLayout.show(container, VIEW_DASHBOARD);   // opening Reports always starts on the three cards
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
            // compact report-style bracket, centred in the card
            JPanel center = new JPanel(new GridBagLayout());
            center.setOpaque(false);
            center.add(new ReportBracketDiagram(data.getBracket()));
            JScrollPane scroll = new JScrollPane(center);
            scroll.setBorder(null);
            scroll.setOpaque(false);
            scroll.getViewport().setOpaque(false);
            scroll.getVerticalScrollBar().setUnitIncrement(16);
            bracketHolder.add(scroll, BorderLayout.CENTER);
        }
        bracketHolder.revalidate();
        bracketHolder.repaint();

        lblChampion.setText(data.getChampion());
        lblTotalTeams.setText(String.valueOf(data.getTotalTeams()));
        lblTotalMatches.setText(String.valueOf(data.getTotalMatches()));
        lblFormat.setText(data.getTournamentFormat());
        lblChampion2.setText(data.getChampion());
        lblTotalMatches2.setText(String.valueOf(data.getTotalMatches()));
        lblFormat2.setText(data.getTournamentFormat());
        String champ = data.getChampion();
        highlightChampion = champ != null && !champ.isEmpty() && !"—".equals(champ) && !"TBD".equalsIgnoreCase(champ)
                && !"-".equals(champ);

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
        rebuildMatchList();
    }

    public void loadMerchandiseData() {
        MerchandiseReport data = reportService.getMerchandiseReport();
        lblBestSelling.setText(data.getBestSellingItem());
        lblTotalSales.setText(String.format("P%.2f", data.getTotalSales()));
        lblRemainingStock.setText(data.getTotalAvailableUnits() + " / " + data.getTotalStartingUnits() + " in Stock");
        lblInvTotalRemaining.setText(data.getTotalAvailableUnits() + " items");
        lblInvStockValue.setText(String.format("P%,.2f", data.getTotalStockValue()));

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
        fillMerchCards(data);
    }

    /** Reloads every User Activities tab (each with its own search and time range). */
    public void loadUserActivityData() {
        loadRecentActivity();
        loadFans();
        loadTransactions();
        loadMerchandisePurchases();
    }

    private static String rangeOf(JComboBox<String> box) {
        return box != null && box.getSelectedItem() != null ? box.getSelectedItem().toString() : "Last 7 Days";
    }

    private static String textOf(JTextField field) {
        return field != null ? field.getText() : "";
    }

    /** Recent Activity tab: its search only filters this table. */
    private void loadRecentActivity() {
        UserActivityReport data = reportService.getUserActivityReport(rangeOf(cmbTimeRange), textOf(txtActivitySearch));
        recentActivityModel.setRowCount(0);
        for (Object[] row : data.getRecentActivities()) recentActivityModel.addRow(row);
    }

    /** Fans tab: fans who were active in its time range, filtered by its own search. */
    private void loadFans() {
        UserActivityReport data = reportService.getUserActivityReport(rangeOf(cmbFansRange), textOf(txtFansSearch));
        fansModel.setRowCount(0);
        for (Object[] row : data.getRegisteredFans()) fansModel.addRow(row);
    }

    /** Orders and token earn / spend made by fans, with the Transactions tab's own search and time range. */
    private void loadTransactions() {
        UserActivityReport data = reportService.getUserActivityReport(rangeOf(cmbTransactionsRange), textOf(txtTransactionsSearch));
        transactionsModel.setRowCount(0);
        for (Object[] row : data.getTransactions()) transactionsModel.addRow(row);
    }

    /** Merchandise orders placed by fans, with the Merchandise Purchases tab's own search and time range. */
    private void loadMerchandisePurchases() {
        UserActivityReport data = reportService.getUserActivityReport(rangeOf(cmbPurchasesRange), textOf(txtPurchasesSearch));
        merchPurchasesModel.setRowCount(0);
        for (Object[] row : data.getMerchandisePurchases()) merchPurchasesModel.addRow(row);
    }

    /**
     * Title on the left and a "Time Range" dropdown on the right, above a tab's table
     * (the table sits below this row).
     */
    private JPanel tabHeader(String titleText, JTextField search, Runnable reload, JComboBox<String> range) {
        // time range on the left (label above it)
        JLabel lbl = new JLabel("Time Range");
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lbl.setForeground(TEXT_MUTED);
        range.setPreferredSize(new Dimension(220, 34));
        range.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        range.addActionListener(e -> reload.run());
        JPanel left = new JPanel(new BorderLayout(0, 4));
        left.setOpaque(false);
        left.add(lbl, BorderLayout.NORTH);
        left.add(range, BorderLayout.CENTER);

        // search bar + funnel button filling the rest of the row
        search.setPreferredSize(new Dimension(0, 34));
        search.addActionListener(e -> reload.run());
        // filter while typing: waits 250 ms after the last key so the database isn't hit on every letter
        javax.swing.Timer typing = new javax.swing.Timer(250, e -> reload.run());
        typing.setRepeats(false);
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { typing.restart(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { typing.restart(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { typing.restart(); }
        });
        JButton filter = ReportWidgets.filterButton();
        filter.addActionListener(e -> reload.run());
        JPanel right = new JPanel(new BorderLayout(8, 0));
        right.setOpaque(false);
        right.setBorder(new EmptyBorder(18, 0, 0, 0));
        right.add(search, BorderLayout.CENTER);
        right.add(filter, BorderLayout.EAST);

        JPanel filterRow = new JPanel(new BorderLayout(16, 0));
        filterRow.setOpaque(false);
        filterRow.add(left, BorderLayout.WEST);
        filterRow.add(right, BorderLayout.CENTER);

        // tab title under the filters, just above the table
        JLabel title = new JLabel(titleText);
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));

        JPanel header = new JPanel(new BorderLayout(0, 14));
        header.setOpaque(false);
        header.add(filterRow, BorderLayout.NORTH);
        header.add(title, BorderLayout.SOUTH);
        return header;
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
        JScrollPane previewScroll = wrapTable(standingPreviewModel, CARD_GRAY);
        goldFirstRow(tableOf(previewScroll));
        standingCard.add(previewScroll, BorderLayout.CENTER);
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
        JScrollPane fullScroll = wrapTable(standingFullModel, CARD_GRAY);
        goldFirstRow(tableOf(fullScroll));
        card.add(fullScroll, BorderLayout.CENTER);

        body.add(card, BorderLayout.CENTER);
        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    /** All matches of the tournament: KPI cards, search, then one card per round (mockup layout). */
    private JPanel buildTournamentMatchesFull() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(CREAM_BG);
        panel.add(createHeader("TOURNAMENT REPORT", VIEW_TOURNAMENT), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(0, 25, 25, 25));

        lblChampion2 = new JLabel("—");
        lblTotalMatches2 = new JLabel("0");
        lblFormat2 = new JLabel("—");
        JPanel kpi = new JPanel(new GridLayout(1, 3, 16, 0));
        kpi.setOpaque(false);
        kpi.setPreferredSize(new Dimension(0, 80));
        kpi.add(createMaroonStatCard("Champion", lblChampion2, ""));
        kpi.add(createMaroonStatCard("Total Matches", lblTotalMatches2, "Completed"));
        kpi.add(createMaroonStatCard("Tournament Format", lblFormat2, "Best of 1"));

        matchSearch = ReportWidgets.searchField("Search team or match...");
        matchSearch.setPreferredSize(new Dimension(0, 36));
        matchSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { rebuildMatchList(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { rebuildMatchList(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { rebuildMatchList(); }
        });

        JPanel top = new JPanel(new BorderLayout(0, 14));
        top.setOpaque(false);
        top.add(kpi, BorderLayout.NORTH);
        top.add(matchSearch, BorderLayout.SOUTH);

        matchListPanel = new JPanel();
        matchListPanel.setOpaque(false);
        matchListPanel.setLayout(new BoxLayout(matchListPanel, BoxLayout.Y_AXIS));
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(matchListPanel, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(holder);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        body.add(top, BorderLayout.NORTH);
        body.add(scroll, BorderLayout.CENTER);
        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    /** Groups the match rows {date, round, team1, score, team2, status} by round, final first. */
    private void rebuildMatchList() {
        if (matchListPanel == null) return;
        matchListPanel.removeAll();
        String q = matchSearch == null ? "" : matchSearch.getText().trim().toLowerCase();
        java.util.LinkedHashMap<String, java.util.List<Object[]>> rounds = new java.util.LinkedHashMap<>();
        for (int r = 0; r < matchResultsModel.getRowCount(); r++) {
            Object[] row = new Object[6];
            for (int c = 0; c < 6; c++) row[c] = matchResultsModel.getValueAt(r, c);
            String hay = (row[1] + " " + row[2] + " " + row[4]).toLowerCase();
            if (!q.isEmpty() && !hay.contains(q)) continue;
            rounds.computeIfAbsent(String.valueOf(row[1]), k -> new java.util.ArrayList<>()).add(row);
        }
        java.util.List<String> order = new java.util.ArrayList<>(rounds.keySet());
        java.util.Collections.reverse(order);   // Grand Final at the top, like the mockup
        for (String round : order) {
            matchListPanel.add(roundCard(round, rounds.get(round)));
            matchListPanel.add(Box.createVerticalStrut(14));
        }
        if (order.isEmpty()) {
            JLabel none = new JLabel(q.isEmpty() ? "No matches yet." : "No match found.");
            none.setFont(new Font("Arial", Font.ITALIC, 13));
            none.setForeground(TEXT_MUTED);
            matchListPanel.add(none);
        }
        matchListPanel.revalidate();
        matchListPanel.repaint();
    }

    private JComponent roundCard(String round, java.util.List<Object[]> rows) {
        RoundedPanel card = new RoundedPanel(12, Color.WHITE).outlined(BORDER_LIGHT);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(0, 0, 6, 0));
        card.setAlignmentX(LEFT_ALIGNMENT);

        String title = round;
        if (title.equalsIgnoreCase("Final") || title.equalsIgnoreCase("Finals")) title = "Grand Final";
        JPanel head = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD_GRAY);
                g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() + 10, 12, 12);
                g2.dispose();
            }
        };
        head.setOpaque(false);
        head.setBorder(new EmptyBorder(9, 16, 9, 16));
        JLabel t = new JLabel(title + " (BO1)");
        t.setFont(new Font("Arial", Font.BOLD, 13));
        JLabel d = new JLabel(String.valueOf(rows.get(0)[0]));
        d.setFont(new Font("Arial", Font.PLAIN, 11));
        d.setForeground(TEXT_MUTED);
        head.add(t, BorderLayout.WEST);
        head.add(d, BorderLayout.EAST);
        head.setAlignmentX(LEFT_ALIGNMENT);
        head.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        card.add(head);

        for (Object[] r : rows) card.add(matchRow(r));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
        return card;
    }

    private JComponent matchRow(Object[] r) {
        String t1 = String.valueOf(r[2]), t2 = String.valueOf(r[4]);
        String score = r[3] == null ? "-" : String.valueOf(r[3]);
        String status = String.valueOf(r[5]);
        int s1 = -1, s2 = -1;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)\\s*[-:]\\s*(\\d+)").matcher(score);
        if (m.find()) { s1 = Integer.parseInt(m.group(1)); s2 = Integer.parseInt(m.group(2)); }
        boolean played = s1 >= 0 && s1 != s2;
        String winner = !played ? null : (s1 > s2 ? t1 : t2);

        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xEC, 0xEA, 0xE5)), new EmptyBorder(8, 16, 8, 16)));
        GridBagConstraints g = new GridBagConstraints();
        g.gridy = 0;
        g.insets = new Insets(0, 6, 0, 6);
        g.anchor = GridBagConstraints.WEST;

        JLabel a = new JLabel(t1);
        a.setFont(new Font("Arial", t1.equals(winner) ? Font.BOLD : Font.PLAIN, 13));
        a.setPreferredSize(new Dimension(130, 22));
        JLabel sc = new JLabel(played ? s1 + "-" + s2 : "vs", SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics gr) {
                Graphics2D g2 = (Graphics2D) gr.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD_DARK_GRAY);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 6, 6);
                g2.dispose();
                super.paintComponent(gr);
            }
        };
        sc.setFont(new Font("Arial", Font.BOLD, 12));
        sc.setPreferredSize(new Dimension(48, 22));
        JLabel b = new JLabel(t2);
        b.setFont(new Font("Arial", t2.equals(winner) ? Font.BOLD : Font.PLAIN, 13));
        b.setPreferredSize(new Dimension(130, 22));
        JLabel info = new JLabel(winner == null ? "Not played yet" : "Winner: " + winner);
        info.setFont(new Font("Arial", Font.PLAIN, 11));
        info.setForeground(TEXT_MUTED);

        g.gridx = 0; row.add(a, g);
        g.gridx = 1; row.add(sc, g);
        g.gridx = 2; row.add(b, g);
        g.gridx = 3; g.weightx = 1; row.add(info, g);
        g.gridx = 4; g.weightx = 0; g.anchor = GridBagConstraints.EAST;
        row.add(ReportWidgets.pill("COMPLETED".equalsIgnoreCase(status) ? "Match Completed" : capital(status)), g);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        return row;
    }

    private static String capital(String s) {
        if (s == null || s.isEmpty()) return "";
        return s.substring(0, 1).toUpperCase() + s.substring(1).toLowerCase();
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
        salesCard.add(createCardTitle("SALES BY TEAM"), BorderLayout.NORTH);
        salesByTeamList = miniList();
        salesCard.add(salesByTeamList, BorderLayout.CENTER);

        RoundedPanel moversCard = new RoundedPanel(16, CARD_GRAY);
        moversCard.setLayout(new BorderLayout(0, 10));
        moversCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        moversCard.add(createCardTitle("TOP PRODUCT MOVERS"), BorderLayout.NORTH);
        moversMiniList = miniList();
        moversCard.add(moversMiniList, BorderLayout.CENTER);
        JButton btnViewAllMerch = createActionButton("VIEW RECENT ORDERS", BUTTON_BLUE, Color.WHITE);
        btnViewAllMerch.addActionListener(e -> cardLayout.show(container, VIEW_MERCH_MOVERS));
        moversCard.add(btnViewAllMerch, BorderLayout.SOUTH);

        RoundedPanel invCard = new RoundedPanel(16, CARD_GRAY);
        invCard.setLayout(new BorderLayout(0, 10));
        invCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        invCard.add(createCardTitle("INVENTORY & STOCKS"), BorderLayout.NORTH);
        stockMiniList = miniList();
        invCard.add(stockMiniList, BorderLayout.CENTER);
        JButton btnRestock = createActionButton("VIEW STOCKS", MAROON_BG, Color.WHITE);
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
        JScrollPane ordersScroll = wrapTable(recentOrdersModel, Color.WHITE);
        pills(ordersScroll, 5);
        ordersCard.add(ordersScroll, BorderLayout.CENTER);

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
        JScrollPane moversScroll = wrapTable(topMoversModel, Color.WHITE);
        pills(moversScroll, 2);
        tableCard.add(moversScroll, BorderLayout.CENTER);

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
        JScrollPane invScroll = wrapTable(inventoryModel, Color.WHITE);
        pills(invScroll, 1, 6);
        card.add(invScroll, BorderLayout.CENTER);

        // footer: two summary boxes instead of plain text
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        footer.setOpaque(false);
        lblInvTotalRemaining = new JLabel("0 items");
        lblInvStockValue = new JLabel("P0.00");
        footer.add(summaryBox("TOTAL REMAINING", lblInvTotalRemaining, Color.WHITE, MAROON_BG));
        footer.add(summaryBox("STOCK VALUE", lblInvStockValue, MAROON_BG, Color.WHITE));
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
                // reload the tab so the newest fan actions show right away
                if (idx == 2) loadTransactions();
                else if (idx == 3) loadMerchandisePurchases();
                else if (idx == 1) loadFans();
                else loadRecentActivity();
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

        // same header as the other tabs: title, search bar + funnel, time range on the right
        cmbTimeRange = new JComboBox<>(gui.TimeRanges.OPTIONS);
        cmbTimeRange.setSelectedItem("Last 7 Days");
        txtActivitySearch = ReportWidgets.searchField("Search by user, item, or reference...");
        panel.add(tabHeader("Recent Activity", txtActivitySearch, this::loadRecentActivity, cmbTimeRange), BorderLayout.NORTH);

        recentActivityModel = createReadOnlyModel(new String[]{"Time", "User", "Activity", "Details", "Type"});
        JScrollPane scroll = wrapTable(recentActivityModel, Color.WHITE);
        pills(scroll, 4);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_LIGHT, 1));
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildFansTab() {
        RoundedPanel card = new RoundedPanel(14, Color.WHITE);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_LIGHT, 1),
                new EmptyBorder(18, 20, 18, 20)
        ));


        fansModel = createReadOnlyModel(new String[]{"Fans Profile", "Team Affinity", "Recent Purchase", "Status"});
        JScrollPane fansScroll = wrapTable(fansModel, Color.WHITE);
        JTable fansTable = tableOf(fansScroll);
        fansTable.setRowHeight(46);
        fansTable.getColumnModel().getColumn(0).setCellRenderer(new ReportWidgets.FanProfileRenderer());
        fansTable.getColumnModel().getColumn(0).setPreferredWidth(230);
        pills(fansScroll, 1, 3);
        card.add(fansScroll, BorderLayout.CENTER);

        // own search bar and time range (Recent Activity's search no longer affects this tab)
        cmbFansRange = new JComboBox<>(gui.TimeRanges.OPTIONS);
        cmbFansRange.setSelectedItem("All Time");
        txtFansSearch = ReportWidgets.searchField("Search fans by username...");
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setOpaque(false);
        panel.add(tabHeader("Registered Fans", txtFansSearch, this::loadFans, cmbFansRange), BorderLayout.NORTH);
        panel.add(card, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildTransactionsTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setOpaque(false);

        cmbTransactionsRange = new JComboBox<>(gui.TimeRanges.OPTIONS);
        cmbTransactionsRange.setSelectedItem("Last 7 Days");
        txtTransactionsSearch = ReportWidgets.searchField("Search by fan, item, or transaction...");
        panel.add(tabHeader("Transactions", txtTransactionsSearch, this::loadTransactions, cmbTransactionsRange), BorderLayout.NORTH);

        transactionsModel = createReadOnlyModel(new String[]{
                "Transaction ID", "Date & Time", "Fan Profile", "Type", "Payment", "Details/Items", "Amount", "Status"
        });
        JScrollPane scroll = wrapTable(transactionsModel, Color.WHITE);
        pills(scroll, 3, 7);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_LIGHT, 1));
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildMerchandisePurchasesTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setOpaque(false);

        cmbPurchasesRange = new JComboBox<>(gui.TimeRanges.OPTIONS);
        cmbPurchasesRange.setSelectedItem("Last 7 Days");
        txtPurchasesSearch = ReportWidgets.searchField("Search by fan, item, or address...");
        panel.add(tabHeader("Merchandise Purchases", txtPurchasesSearch, this::loadMerchandisePurchases, cmbPurchasesRange), BorderLayout.NORTH);

        merchPurchasesModel = createReadOnlyModel(new String[]{
                "ORDER ID", "Date & Time", "Fan Profile", "Item Details", "Delivery Address", "Amount", "Status"
        });
        JScrollPane scroll = wrapTable(merchPurchasesModel, Color.WHITE);
        pills(scroll, 6);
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
            JButton backBtn = new JButton() {   // grey "<" button, same as the other managements
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(getModel().isRollover() ? new Color(0xC4, 0xC3, 0xBE) : CARD_GRAY);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                    g2.setColor(new Color(0x55, 0x55, 0x55));
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    int cx = getWidth() / 2, cy = getHeight() / 2;
                    g2.drawLine(cx + 3, cy - 7, cx - 3, cy);
                    g2.drawLine(cx - 3, cy, cx + 3, cy + 7);
                    g2.dispose();
                }
            };
            backBtn.setPreferredSize(new Dimension(40, 36));
            backBtn.setContentAreaFilled(false);
            backBtn.setBorderPainted(false);
            backBtn.setFocusPainted(false);
            backBtn.setRolloverEnabled(true);
            backBtn.setToolTipText("Back");
            backBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            backBtn.addActionListener(e -> {
                cardLayout.show(container, backTarget);
                if (VIEW_MERCH.equals(backTarget)) loadMerchandiseData();
            });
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

        // the description measures and wraps its own lines to the card's real width when painted,
        // so no word or line is ever cut off, whatever the window size or screen scaling
        String plain = descHtml.replaceAll("<br\\s*/?>", " ").replaceAll("<[^>]*>", "")
                .replaceAll("\\s+", " ").trim();
        JComponent descWrap = new WrappedText(plain, new Font("Arial", Font.PLAIN, 14), Theme.TEXT_MUTED);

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

    private static JTable tableOf(JScrollPane scroll) {
        return (JTable) scroll.getViewport().getView();
    }

    /** Draws the given columns as colour-coded pills. */
    private static void pills(JScrollPane scroll, int... cols) {
        JTable t = tableOf(scroll);
        for (int c : cols) t.getColumnModel().getColumn(c).setCellRenderer(new ReportWidgets.PillRenderer());
    }

    /** Rank 1 in gold with a gold left edge (same as the fan portal's Rankings) once there is a champion. */
    private void goldFirstRow(JTable table) {
        final Color goldRow = new Color(0xE3, 0xDB, 0xA8);
        final Color goldEdge = new Color(0xC9, 0xA8, 0x3A);
        DefaultTableCellRenderer r = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                                     boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, false, row, col);
                boolean gold = highlightChampion && row == 0;
                setOpaque(gold);
                setBackground(goldRow);
                setForeground(Color.BLACK);
                setFont(new Font("Arial", gold ? Font.BOLD : Font.PLAIN, 12));
                setHorizontalAlignment(CENTER);
                setBorder(gold && col == 0 ? BorderFactory.createMatteBorder(0, 4, 0, 0, goldEdge)
                        : new EmptyBorder(0, 4, 0, 4));
                return this;
            }
        };
        for (int i = 0; i < table.getColumnCount(); i++) table.getColumnModel().getColumn(i).setCellRenderer(r);
    }

    private static JPanel miniList() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    /** Fills the three small cards on the merchandise overview. */
    private void fillMerchCards(MerchandiseReport data) {
        // sales by team: name, amount, and a bar sized against the best team
        salesByTeamList.removeAll();
        double max = 0;
        for (Object[] r : data.getSalesByTeam()) max = Math.max(max, ((Number) r[1]).doubleValue());
        int shown = 0;
        for (Object[] r : data.getSalesByTeam()) {
            if (shown++ == 4) break;
            double v = ((Number) r[1]).doubleValue();
            salesByTeamList.add(barRow(String.valueOf(r[0]), String.format("P%,.2f", v), max <= 0 ? 0 : v / max));
            salesByTeamList.add(Box.createVerticalStrut(8));
        }
        if (shown == 0) salesByTeamList.add(mutedLine("No sales yet."));

        // top movers: the three best sellers
        moversMiniList.removeAll();
        shown = 0;
        for (Object[] r : data.getTopProductMovers()) {
            if (shown++ == 3) break;
            moversMiniList.add(miniRow("#" + r[0] + "  " + r[1], r[4] + " sold", null));
        }
        if (shown == 0) moversMiniList.add(mutedLine("No orders yet."));

        // inventory: the products closest to running out
        stockMiniList.removeAll();
        java.util.List<Object[]> inv = new java.util.ArrayList<>(data.getInventoryRows());
        inv.sort((x, y) -> Integer.compare(leftOf(x[5]), leftOf(y[5])));
        shown = 0;
        for (Object[] r : inv) {
            if (shown++ == 3) break;
            String name = String.valueOf(r[0]);
            if (name.contains(" (")) name = name.substring(0, name.indexOf(" ("));
            stockMiniList.add(miniRow(name, String.valueOf(r[5]), String.valueOf(r[6])));
        }
        if (shown == 0) stockMiniList.add(mutedLine("No products yet."));

        for (JPanel p : new JPanel[]{salesByTeamList, moversMiniList, stockMiniList}) { p.revalidate(); p.repaint(); }
    }

    private static int leftOf(Object v) {
        try { return Integer.parseInt(String.valueOf(v).replaceAll("\\D.*", "")); } catch (Exception e) { return 0; }
    }

    private static JComponent barRow(String team, String amount, double ratio) {
        JPanel row = new JPanel(new BorderLayout(0, 3));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        JLabel n = new JLabel(team);
        n.setFont(new Font("Arial", Font.BOLD, 11));
        JLabel a = new JLabel(amount);
        a.setFont(new Font("Arial", Font.PLAIN, 11));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(n, BorderLayout.WEST);
        top.add(a, BorderLayout.EAST);
        JComponent bar = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0xD0, 0xCE, 0xC9));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.setColor(new Color(0xB0, 0x1E, 0x36));
                g2.fillRoundRect(0, 0, Math.max(getHeight(), (int) (getWidth() * ratio)), getHeight(), getHeight(), getHeight());
                g2.dispose();
            }
        };
        bar.setPreferredSize(new Dimension(10, 8));
        row.add(top, BorderLayout.NORTH);
        row.add(bar, BorderLayout.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        return row;
    }

    private static JComponent miniRow(String left, String right, String pillText) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(true);
        row.setBackground(Color.WHITE);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_LIGHT), new EmptyBorder(6, 10, 6, 10)));
        JLabel l = new JLabel(left);
        l.setFont(new Font("Arial", Font.BOLD, 11));
        JLabel r = new JLabel(right);
        r.setFont(new Font("Arial", Font.PLAIN, 11));
        r.setForeground(TEXT_MUTED);
        JPanel east = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        east.setOpaque(false);
        east.add(r);
        if (pillText != null) east.add(ReportWidgets.pill(pillText));
        row.add(l, BorderLayout.CENTER);
        row.add(east, BorderLayout.EAST);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.setBorder(new EmptyBorder(0, 0, 6, 0));
        wrap.add(row);
        wrap.setAlignmentX(LEFT_ALIGNMENT);
        wrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        return wrap;
    }

    private static JLabel mutedLine(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Arial", Font.ITALIC, 12));
        l.setForeground(TEXT_MUTED);
        return l;
    }

    /** Rounded box with a small caption and a big value (inventory footer). */
    private static JComponent summaryBox(String caption, JLabel value, Color bg, Color fg) {
        RoundedPanel box = new RoundedPanel(10, bg).outlined(MAROON_BG);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBorder(new EmptyBorder(8, 16, 8, 16));
        JLabel c = new JLabel(caption);
        c.setFont(new Font("Arial", Font.BOLD, 10));
        c.setForeground(fg == Color.WHITE ? new Color(0xE8, 0xD8, 0xD8) : TEXT_MUTED);
        value.setFont(new Font("Arial", Font.BOLD, 16));
        value.setForeground(fg);
        box.add(c);
        box.add(value);
        return box;
    }

    private DefaultTableModel createReadOnlyModel(String[] cols) {
        return new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private JScrollPane wrapTable(DefaultTableModel model, Color viewportBg) {
        JTable table = new JTable(model);
        table.setRowHeight(32);
        table.setFont(new Font("Arial", Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 11));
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

    /** Centred multi-line text that wraps word by word to its current width (never clipped). */
    private static class WrappedText extends JComponent {
        private final String text;

        WrappedText(String text, Font font, Color color) {
            this.text = text;
            setFont(font);
            setForeground(color);
        }

        private java.util.List<String> lines(FontMetrics fm, int width) {
            java.util.List<String> out = new java.util.ArrayList<>();
            StringBuilder line = new StringBuilder();
            for (String word : text.split(" ")) {
                String next = line.length() == 0 ? word : line + " " + word;
                if (fm.stringWidth(next) <= width || line.length() == 0) {
                    line.setLength(0);
                    line.append(next);
                } else {
                    out.add(line.toString());
                    line.setLength(0);
                    line.append(word);
                }
            }
            if (line.length() > 0) out.add(line.toString());
            return out;
        }

        @Override public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            int w = getWidth() > 0 ? getWidth() : 220;
            int n = lines(fm, w).size();
            return new Dimension(w, n * (fm.getHeight() + 4));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(getFont());
            g2.setColor(getForeground());
            FontMetrics fm = g2.getFontMetrics();
            int y = fm.getAscent();
            for (String line : lines(fm, getWidth())) {
                g2.drawString(line, (getWidth() - fm.stringWidth(line)) / 2, y);
                y += fm.getHeight() + 4;
            }
            g2.dispose();
        }
    }
}