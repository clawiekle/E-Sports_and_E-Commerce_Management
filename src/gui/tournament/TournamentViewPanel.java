package gui.tournament;

import dsa.BracketTree;
import dsa.MatchNode;
import dsa.SinglyLinkedList;
import gui.BracketDiagram;
import gui.Theme;
import model.Standing;
import model.Team;
import model.Tournament;
import service.BracketService;
import service.TournamentService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

/**
 * Tournament view (opens when a tournament row is clicked).
 * Header: back arrow, tournament name, info pills (game, best of, teams, date, time).
 * Tabs: Teams / Matches / Bracket.
 */
public class TournamentViewPanel extends JPanel {

    private static final String TEAMS = "Teams";
    private static final String MATCHES = "Matches";
    private static final String BRACKET = "Bracket";
    private static final String[] TAB_NAMES = {TEAMS, MATCHES, BRACKET};

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a");
    private static final DateTimeFormatter FULL_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a");

    /** A database action that returns an error message (null = success). */
    private interface Action { String run() throws SQLException; }

    private final TournamentService service = new TournamentService();
    private final BracketService bracketService = new BracketService();
    private final Runnable onBack;

    private Tournament tournament;
    private String currentTab;

    private final JLabel title = new JLabel();
    private final JPanel pills = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
    private final JButton[] tabButtons = new JButton[TAB_NAMES.length];
    private final JPanel body = new JPanel(new BorderLayout());
    private final JButton startNowButton = new Theme.Btn("Start Now", Theme.MAROON, Color.WHITE);

    /**
     * onEdit and onDeleted are kept so TournamentPanel's call does not change;
     * editing and deleting now happen from the Actions column of the list.
     */
    public TournamentViewPanel(Tournament tournament, Runnable onBack,
                               Consumer<Tournament> onEdit, Runnable onDeleted) {
        this.tournament = tournament;
        this.onBack = onBack;

        setLayout(new BorderLayout(0, 8));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(25, 25, 25, 25));

        // ---- header: [<] title ............ Admin
        ArrowButton back = new ArrowButton();
        back.addActionListener(e -> onBack.run());
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(Color.BLACK);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        left.setOpaque(false);
        left.add(back);
        left.add(title);

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.add(left, BorderLayout.WEST);
        startNowButton.addActionListener(e -> startNow());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        right.setOpaque(false);
        right.add(new TournamentPanel.AdminBadge());
        titleRow.add(right, BorderLayout.EAST);

        // ---- info pills
        pills.setOpaque(false);
        pills.setBorder(new EmptyBorder(0, 44, 0, 0));

        // ---- tabs
        JPanel tabBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        tabBar.setOpaque(false);
        tabBar.setBorder(new EmptyBorder(0, 40, 0, 0));
        for (int i = 0; i < TAB_NAMES.length; i++) {
            String name = TAB_NAMES[i];
            JButton b = new JButton(name);
            b.setFont(Theme.BASE);
            b.setContentAreaFilled(false);
            b.setFocusPainted(false);
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.addActionListener(e -> showTab(name));
            tabButtons[i] = b;
            tabBar.add(b);
        }

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        pills.setAlignmentX(Component.LEFT_ALIGNMENT);
        tabBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(titleRow);
        top.add(Box.createVerticalStrut(14));
        top.add(pills);
        top.add(Box.createVerticalStrut(22));
        top.add(tabBar);
        JSeparator line = new JSeparator();
        line.setForeground(TournamentPanel.GRID_GRAY);
        line.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(line);
        add(top, BorderLayout.NORTH);

        body.setOpaque(false);
        add(body, BorderLayout.CENTER);

        showTab(tournament.hasBegun() ? BRACKET : TEAMS);
    }

    // ------------------------------------------------------------------- tabs

    /** Re-reads the tournament (it may have started meanwhile) and redraws the header and the tab. */
    private void showTab(String name) {
        currentTab = name;
        body.removeAll();
        try {
            Tournament fresh = service.getById(tournament.getTournamentID());
            if (fresh == null) {
                onBack.run();
                return;
            }
            tournament = fresh;
            updateHeader();
            switch (name) {
                case TEAMS: body.add(buildTeamsTab(), BorderLayout.CENTER); break;
                case MATCHES: body.add(buildMatchesTab(), BorderLayout.CENTER); break;
                default: body.add(buildBracketTab(), BorderLayout.CENTER);
            }
        } catch (SQLException ex) {
            body.add(message("Could not load data: " + ex.getMessage()), BorderLayout.NORTH);
        }
        for (int i = 0; i < TAB_NAMES.length; i++) {
            boolean active = TAB_NAMES[i].equals(name);
            tabButtons[i].setBorder(active
                    ? BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 2, 0, Theme.MAROON),
                    new EmptyBorder(4, 8, 2, 8))
                    : new EmptyBorder(4, 8, 4, 8));
        }
        body.revalidate();
        body.repaint();
    }

    private void updateHeader() {
        title.setText(tournament.getTournamentName());
        startNowButton.setVisible(tournament.getStatus() == Tournament.Status.UPCOMING);
        pills.removeAll();
        pills.add(new Pill(tournament.getGameName()));
        pills.add(new Pill("Best of " + tournament.getBestOf()));
        int teams = tournament.getRegisteredTeams();
        pills.add(new Pill(teams + (teams == 1 ? " Team" : " Teams")));
        LocalDateTime start = tournament.getStartDateTime();
        if (start != null) {
            pills.add(new Pill(start.format(DATE_FMT)));
            pills.add(new Pill(start.format(TIME_FMT)));
        }
        pills.revalidate();
        pills.repaint();
    }

    /** Asks for confirmation, starts the tournament and opens its matches. */
    private void startNow() {
        gui.ConfirmCard.show(this, "Start Tournament?",
                "Start \"" + tournament.getTournamentName() + "\" now?\n"
                        + "Teams and details can no longer be changed afterwards.",
                "Start Now", () -> run(() -> {
                    String error = service.startNow(tournament);
                    if (error == null) currentTab = MATCHES;
                    return error;
                }));
    }

    // ------------------------------------------------------------- Teams tab

    private JComponent buildTeamsTab() throws SQLException {
        SinglyLinkedList registered = service.getTeams(tournament);

        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(18, 0, 0, 0));

        JTable table = null;
        if (registered.size() == 0) {
            p.add(message("No team has been added yet."), BorderLayout.NORTH);
        } else {
            String[] cols = {"#", "Team", "Matches Played", "Wins", "Losses"};
            DefaultTableModel model = new DefaultTableModel(cols, 0) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            };
            // once the bracket exists the record comes from the standings, before that everyone is 0-0
            SinglyLinkedList standings = tournament.hasBegun() ? bracketService.getStandings(tournament) : null;
            if (standings != null && standings.size() > 0) {
                for (int i = 0; i < standings.size(); i++) {
                    Standing s = (Standing) standings.get(i);
                    model.addRow(new Object[]{i + 1, s.getTeamName(), s.getPlayed(), s.getWon(), s.getLost()});
                }
            } else {
                for (int i = 0; i < registered.size(); i++) {
                    Team t = (Team) registered.get(i);
                    model.addRow(new Object[]{i + 1, t.getTeamName(), 0, 0, 0});
                }
            }
            table = new JTable(model);
            TournamentPanel.styleTable(table);
            table.getColumnModel().getColumn(0).setPreferredWidth(50);
            table.getColumnModel().getColumn(1).setPreferredWidth(260);
            if (tournament.getStatus() == Tournament.Status.COMPLETED && standings != null && standings.size() > 0) {
                highlightChampion(table);
            }
            JComponent tableBox = TournamentPanel.tableScroll(table);
            if (tournament.getStatus() == Tournament.Status.UPCOMING) {
                p.add(withButtonInCorner(tableBox, startNowButton), BorderLayout.CENTER);   // Start Now inside the table
            } else {
                p.add(tableBox, BorderLayout.CENTER);
            }
        }

        // bottom bar of the table: Add / Remove on the left, Start Now on the lower right
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        if (tournament.canModify()) bottom.add(buildAddTeamRow(registered, table), BorderLayout.WEST);
        if (tournament.getStatus() == Tournament.Status.UPCOMING && registered.size() == 0) {   // no table yet
            JPanel startWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            startWrap.setOpaque(false);
            startWrap.add(startNowButton);
            bottom.add(startWrap, BorderLayout.EAST);
        }
        if (bottom.getComponentCount() > 0) p.add(bottom, BorderLayout.SOUTH);
        return p;
    }

    /** Lays the table out normally and floats the button over its lower-right corner. */
    private static JComponent withButtonInCorner(JComponent table, JButton button) {
        JPanel layer = new JPanel(null) {
            @Override public void doLayout() {
                table.setBounds(0, 0, getWidth(), getHeight());
                Dimension b = button.getPreferredSize();
                button.setBounds(getWidth() - b.width - 18, getHeight() - b.height - 16, b.width, b.height);
            }
            @Override public Dimension getPreferredSize() { return table.getPreferredSize(); }
            @Override public boolean isOptimizedDrawingEnabled() { return false; }   // the button overlaps the table
        };
        layer.setOpaque(false);
        layer.add(button);   // added first, so it is drawn on top
        layer.add(table);
        return layer;
    }

    /** Add / remove teams, only offered before the tournament begins. */
    private JComponent buildAddTeamRow(SinglyLinkedList registered, JTable table) throws SQLException {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);

        JButton add = new Theme.Btn("Add Team", Theme.MAROON, Color.WHITE);
        add.addActionListener(e -> {
            try {
                SinglyLinkedList available = service.getAvailableTeams(tournament);
                if (available.size() == 0) {
                    gui.CenterNotice.show(this, "No available teams. Create a team for " + tournament.getGameName()
                            + " in Team Management first.");
                    return;
                }
                JComboBox<Team> combo = new JComboBox<>();
                for (int i = 0; i < available.size(); i++) combo.addItem((Team) available.get(i));

                combo.setFont(new Font("Segoe UI", Font.PLAIN, 14));
                gui.ConfirmCard.show(this, "Add Team",
                        "Choose a team to register in \"" + tournament.getTournamentName() + "\".",
                        "Add Team", combo, () -> {
                            if (combo.getSelectedItem() != null) {
                                Team team = (Team) combo.getSelectedItem();
                                run(() -> service.addTeam(tournament, team));
                            }
                        });
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        row.add(add);

        if (table != null) {
            JButton remove = new Theme.Btn("Remove Selected", new Color(150, 40, 40), Color.WHITE);
            remove.addActionListener(e -> {
                int r = table.getSelectedRow();
                if (r < 0) {
                    gui.CenterNotice.show(this, "Select a team first.");
                    return;
                }
                Team team = (Team) registered.get(r);   // rows are in the same order as the registered list
                gui.ConfirmCard.show(this, "Remove Team?",
                        "Remove \"" + team.getTeamName() + "\" from this tournament?",
                        "Remove", () -> run(() -> service.removeTeam(tournament, team)));
            });
            row.add(remove);
        }
        return row;
    }

    // ----------------------------------------------------------- Matches tab

    private JComponent buildMatchesTab() throws SQLException {
        BracketTree tree = bracketService.getBracket(tournament);
        if (tree == null) {
            return padded(message(notCreatedText("No match has been created yet.", "Matches")));
        }

        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));

        JLabel head = new JLabel("Match Schedule");
        head.setFont(new Font("Segoe UI", Font.BOLD, 18));
        head.setAlignmentX(Component.LEFT_ALIGNMENT);
        list.add(head);
        // scores are recorded in Match Management only, so this list is read-only
        list.add(Box.createVerticalStrut(14));

        SinglyLinkedList matches = tree.getMatches();
        int lastRound = -1;
        for (int i = 0; i < matches.size(); i++) {
            MatchNode n = (MatchNode) matches.get(i);
            if (n.getRound() != lastRound) {
                lastRound = n.getRound();
                JLabel round = new JLabel("\u2022  " + tree.roundName(n.getRound()));
                round.setFont(new Font("Segoe UI", Font.BOLD, 13));
                round.setAlignmentX(Component.LEFT_ALIGNMENT);
                list.add(Box.createVerticalStrut(6));
                list.add(round);
                list.add(Box.createVerticalStrut(10));
            }
            JComponent card = matchCard(n, i);
            card.setAlignmentX(Component.LEFT_ALIGNMENT);
            list.add(card);
            list.add(Box.createVerticalStrut(14));
        }

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(list, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(holder);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return padded(scroll);
    }

    /** One row of the match schedule: Match ID, Team 1 VS Team 2, date/time and a status badge. */
    private JComponent matchCard(MatchNode n, int index) {
        boolean ready = n.getTeam1() != null && n.getTeam2() != null;

        Theme.Card card = new Theme.Card(TournamentPanel.PANEL_GRAY, 14);
        card.setLayout(new GridLayout(1, 6, 8, 0));
        card.setBorder(new EmptyBorder(12, 20, 12, 20));
        card.setPreferredSize(new Dimension(100, 64));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

        card.add(stacked("Match ID", String.format("M%04d", index + 1), SwingConstants.LEFT));
        card.add(centered(n.getTeam1() == null ? "TBD" : n.getTeam1().getTeamName()));
        card.add(centered(n.isPlayed() ? n.getScore1() + " - " + n.getScore2() : "VS"));
        card.add(centered(n.getTeam2() == null ? "TBD" : n.getTeam2().getTeamName()));

        // the database stores one start time per tournament, so the schedule is the start time + 30 min per match
        LocalDateTime start = tournament.getStartDateTime();
        LocalDateTime when = start == null ? null : start.plusMinutes(30L * index);
        card.add(stacked(when == null ? "-" : when.format(DATE_FMT),
                when == null ? "" : when.format(TIME_FMT), SwingConstants.LEFT));

        String status = n.isPlayed() ? "Completed" : ready ? "Ongoing" : "Upcoming";
        JPanel badgeCell = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        badgeCell.setOpaque(false);
        badgeCell.add(new Badge(status));
        card.add(badgeCell);

        return card;
    }

    private JPanel stacked(String top, String bottom, int align) {
        JPanel p = new JPanel(new GridLayout(2, 1));
        p.setOpaque(false);
        JLabel a = new JLabel(top, align);
        a.setFont(new Font("Segoe UI", top.startsWith("Match") ? Font.PLAIN : Font.BOLD, top.startsWith("Match") ? 11 : 13));
        JLabel b = new JLabel(bottom, align);
        b.setFont(new Font("Segoe UI", top.startsWith("Match") ? Font.BOLD : Font.PLAIN, 13));
        p.add(a);
        p.add(b);
        return p;
    }

    private JLabel centered(String text) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(new Font("Segoe UI", Font.BOLD, 13));
        return l;
    }

    // ----------------------------------------------------------- Bracket tab

    private JComponent buildBracketTab() throws SQLException {
        BracketTree tree = bracketService.getBracket(tournament);
        if (tree == null) {
            return padded(message(notCreatedText("No bracket has been created yet.", "The bracket")));
        }
        return BracketDiagram.inScroll(tree);
    }

    // ---------------------------------------------------------------- helpers

    /** Gold row + gold left edge on rank 1, same look as the fan portal's Rankings tab. */
    private static void highlightChampion(JTable table) {
        final Color goldRow = new Color(0xE3, 0xDB, 0xA8);
        final Color goldEdge = new Color(0xC9, 0xA8, 0x3A);
        javax.swing.table.DefaultTableCellRenderer r = new javax.swing.table.DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                                     boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, false, row, col);
                boolean gold = row == 0;
                setOpaque(gold || sel);
                setBackground(gold ? goldRow : TournamentPanel.SELECT_GRAY);
                setForeground(Color.BLACK);
                setFont(new Font("Segoe UI", gold ? Font.BOLD : Font.PLAIN, 13));
                setHorizontalAlignment(CENTER);
                setBorder(gold && col == 0
                        ? BorderFactory.createMatteBorder(0, 4, 0, 0, goldEdge)
                        : new EmptyBorder(0, 8, 0, 8));
                return this;
            }
        };
        table.setDefaultRenderer(Object.class, r);
        table.setDefaultRenderer(Integer.class, r);
    }

    /**
     * Text shown when there is no bracket / match yet:
     * no teams -> "No match has been created yet."
     * teams added -> it will be created when the tournament starts.
     */
    private String notCreatedText(String noneYet, String subject) {
        if (tournament.getStatus() == Tournament.Status.CANCELLED) {
            return "This tournament was cancelled because fewer than 2 teams registered before it started.";
        }
        if (tournament.getRegisteredTeams() == 0) return noneYet;
        String when = tournament.getStartDateTime() == null ? ""
                : " on " + tournament.getStartDateTime().format(FULL_FMT);
        return subject + " will be created automatically when the tournament starts" + when
                + ". At least 2 teams must be registered.";
    }

    private JComponent padded(JComponent c) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(18, 0, 0, 0));
        p.add(c, BorderLayout.CENTER);
        return p;
    }

    private JLabel message(String text) {
        JLabel l = new JLabel("<html><div style='width:560px;'>" + text + "</div></html>");
        l.setFont(Theme.BASE);
        l.setVerticalAlignment(SwingConstants.TOP);
        l.setBorder(new EmptyBorder(4, 4, 0, 0));
        return l;
    }

    /** Runs a database action, shows its error (if any) and reloads the current tab. */
    private void run(Action action) {
        try {
            String error = action.run();
            if (error != null) JOptionPane.showMessageDialog(this, error, "Notice", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
        showTab(currentTab);
    }

    // ------------------------------------------------------------------ widgets

    /** Grey rounded back button with a "<" arrow. */
    private static class ArrowButton extends JButton {
        ArrowButton() {
            setPreferredSize(new Dimension(40, 36));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(TournamentPanel.PANEL_GRAY);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            g2.setColor(new Color(0x55, 0x55, 0x55));
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int cx = getWidth() / 2, cy = getHeight() / 2;
            g2.drawLine(cx + 3, cy - 7, cx - 3, cy);
            g2.drawLine(cx - 3, cy, cx + 3, cy + 7);
            g2.dispose();
        }
    }

    /** Grey rounded label with a thin maroon outline (game, best of, teams, date, time). */
    private static class Pill extends JLabel {
        Pill(String text) {
            super(text, SwingConstants.CENTER);
            setOpaque(false);
            setFont(Theme.BASE);
            setForeground(Color.BLACK);
            setBorder(new EmptyBorder(6, 18, 6, 18));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(TournamentPanel.PANEL_GRAY);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            g2.setColor(Theme.MAROON);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Small color-coded status badge: the shared StatusPill. */
    private static class Badge extends JComponent {
        private final String text;

        Badge(String text) {
            this.text = text;
            setPreferredSize(gui.StatusPill.label(text).getPreferredSize());
        }

        @Override protected void paintComponent(Graphics g) {
            gui.StatusPill.paint(g, text, getWidth(), getHeight());
        }
    }
}