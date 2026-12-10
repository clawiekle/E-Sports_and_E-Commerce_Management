package gui.fan.tournament;

import dsa.BracketTree;
import dsa.MatchNode;
import dsa.SinglyLinkedList;
import gui.BracketDiagram;
import gui.Theme;
import gui.merch.ProfileBadge;
import model.Fan;
import model.Standing;
import model.Team;
import model.Tournament;
import protocol.BracketService;
import protocol.TournamentService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Read-only tournament details for fans.
 * Header: back arrow, name, info pills. Tabs: Teams / Bracket / Rankings / Match Results.
 */
public class FanTournamentViewPanel extends JPanel {

    private static final String TEAMS = "Teams";
    private static final String BRACKET = "Bracket";
    private static final String RANKINGS = "Rankings";
    private static final String RESULTS = "Match Results";
    private static final String[] TAB_NAMES = {TEAMS, BRACKET, RANKINGS, RESULTS};

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM. d, yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a");
    private static final DateTimeFormatter FULL_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a");

    private final TournamentService service = new TournamentService();
    private final BracketService bracketService = new BracketService();
    private final Runnable onBack;
    private final Consumer<Team> onOpenTeam;
    private Tournament tournament;

    private final JLabel title = new JLabel();
    private final JPanel pills = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
    private final JButton[] tabButtons = new JButton[TAB_NAMES.length];
    private final JPanel body = new JPanel(new BorderLayout());

    public FanTournamentViewPanel(Fan fan, Tournament tournament, Runnable onBack, Consumer<Team> onOpenTeam) {
        this.tournament = tournament;
        this.onBack = onBack;
        this.onOpenTeam = onOpenTeam;

        setLayout(new BorderLayout(0, 8));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(25, 25, 25, 25));

        // header
        FanTournamentUI.BackArrow back = new FanTournamentUI.BackArrow();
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
        titleRow.add(new ProfileBadge(fan.getUsername()), BorderLayout.EAST);

        pills.setOpaque(false);
        pills.setBorder(new EmptyBorder(0, 44, 0, 0));

        // tabs
        JPanel tabBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 24, 0));
        tabBar.setOpaque(false);
        tabBar.setBorder(new EmptyBorder(0, 40, 0, 0));
        for (int i = 0; i < TAB_NAMES.length; i++) {
            String name = TAB_NAMES[i];
            JButton b = new JButton(name);
            b.setFont(Theme.BASE);
            b.setForeground(Color.BLACK);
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
        top.add(Box.createVerticalStrut(30));
        top.add(tabBar);
        JSeparator line = new JSeparator();
        line.setForeground(FanTournamentUI.GRID_GRAY);
        line.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(line);
        add(top, BorderLayout.NORTH);

        body.setOpaque(false);
        add(body, BorderLayout.CENTER);

        showTab(tournament.hasBegun() ? BRACKET : TEAMS);
    }

    // ------------------------------------------------------------------- tabs

    private void showTab(String name) {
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
                case TEAMS:    body.add(buildTeamsTab(), BorderLayout.CENTER); break;
                case RANKINGS: body.add(buildRankingsTab(), BorderLayout.CENTER); break;
                case RESULTS:  body.add(buildResultsTab(), BorderLayout.CENTER); break;
                default:       body.add(buildBracketTab(), BorderLayout.CENTER);
            }
        } catch (SQLException ex) {
            body.add(FanTournamentUI.message("Could not load data: " + ex.getMessage()), BorderLayout.NORTH);
        }
        for (int i = 0; i < TAB_NAMES.length; i++) {
            boolean active = TAB_NAMES[i].equals(name);
            tabButtons[i].setFont(active ? Theme.BOLD : Theme.BASE);
            tabButtons[i].setBorder(active
                    ? BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 3, 0, Theme.MAROON),
                    new EmptyBorder(4, 4, 2, 4))
                    : new EmptyBorder(4, 4, 5, 4));
        }
        body.revalidate();
        body.repaint();
    }

    private void updateHeader() {
        title.setText(tournament.getTournamentName());
        pills.removeAll();
        pills.add(new FanTournamentUI.Pill(tournament.getGameName()));
        pills.add(new FanTournamentUI.Pill("Best of " + tournament.getBestOf()));
        int teams = tournament.getRegisteredTeams();
        pills.add(new FanTournamentUI.Pill(teams + (teams == 1 ? " Team" : " Teams")));
        LocalDateTime start = tournament.getStartDateTime();
        if (start != null) {
            pills.add(new FanTournamentUI.Pill(tournament.getDateRangeText()));
            pills.add(new FanTournamentUI.Pill(start.format(TIME_FMT)));
        }
        pills.revalidate();
        pills.repaint();
    }

    // -------------------------------------------------------------- Teams tab

    private JComponent buildTeamsTab() throws SQLException {
        SinglyLinkedList registered = service.getTeams(tournament);
        if (registered.size() == 0) return padded(FanTournamentUI.message("No team has joined this tournament yet."));

        // Once the bracket exists the teams are listed by standing; before that, in registration order with 0s.
        SinglyLinkedList standings = bracketService.getStandings(tournament);
        List<Team> teams = new ArrayList<>();
        DefaultTableModel model = readOnlyModel("#", "Team", "Matches Played", "Wins", "Losses");
        if (standings != null && standings.size() > 0) {
            for (int i = 0; i < standings.size(); i++) {
                Standing s = (Standing) standings.get(i);
                Team t = findByName(registered, s.getTeamName());
                if (t == null) continue;
                teams.add(t);
                model.addRow(new Object[]{teams.size(), s.getTeamName(), s.getPlayed(), s.getWon(), s.getLost()});
            }
        } else {
            for (int i = 0; i < registered.size(); i++) {
                Team t = (Team) registered.get(i);
                teams.add(t);
                model.addRow(new Object[]{i + 1, t.getTeamName(), 0, 0, 0});
            }
        }

        JTable table = new JTable(model);
        FanTournamentUI.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(50);
        table.getColumnModel().getColumn(1).setPreferredWidth(260);
        table.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        table.setToolTipText("Click a team to view its details");
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0 && row < teams.size()) onOpenTeam.accept(teams.get(row));
            }
        });
        return FanTournamentUI.tableCard(table);
    }

    private static Team findByName(SinglyLinkedList teams, String name) {
        for (int i = 0; i < teams.size(); i++) {
            Team t = (Team) teams.get(i);
            if (t.getTeamName().equals(name)) return t;
        }
        return null;
    }

    // ------------------------------------------------------------ Bracket tab

    private JComponent buildBracketTab() throws SQLException {
        BracketTree tree = bracketService.getBracket(tournament);
        if (tree == null) return padded(FanTournamentUI.message(notCreatedText("The bracket")));
        return BracketDiagram.inScroll(tree);
    }

    // ----------------------------------------------------------- Rankings tab

    private JComponent buildRankingsTab() throws SQLException {
        SinglyLinkedList standings = bracketService.getStandings(tournament);
        if (standings == null || standings.size() == 0) {
            return padded(FanTournamentUI.message(notCreatedText("Rankings")));
        }

        DefaultTableModel model = readOnlyModel("Rank", "Team", "Matches Played", "Wins", "Losses");
        for (int i = 0; i < standings.size(); i++) {
            Standing s = (Standing) standings.get(i);
            model.addRow(new Object[]{i + 1, s.getTeamName(), s.getPlayed(), s.getWon(), s.getLost()});
        }
        boolean finished = tournament.getStatus() == Tournament.Status.COMPLETED;

        JTable table = new JTable(model);
        FanTournamentUI.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(70);
        table.getColumnModel().getColumn(1).setPreferredWidth(240);

        // first place gets a gold row with a gold edge once the tournament is completed
        DefaultTableCellRenderer rankRenderer = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                                     boolean focus, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, false, r, c);
                boolean gold = finished && r == 0;
                setOpaque(gold || sel);
                setBackground(gold ? FanTournamentUI.GOLD_ROW : FanTournamentUI.SELECT_GRAY);
                setForeground(Color.BLACK);
                setFont(gold ? Theme.BOLD.deriveFont(13f) : new Font("Segoe UI", Font.PLAIN, 13));
                setHorizontalAlignment(CENTER);
                setBorder(gold && c == 0
                        ? BorderFactory.createMatteBorder(0, 4, 0, 0, FanTournamentUI.GOLD_EDGE)
                        : new EmptyBorder(0, 8, 0, 8));
                return this;
            }
        };
        table.setDefaultRenderer(Object.class, rankRenderer);
        table.setDefaultRenderer(Integer.class, rankRenderer);

        return section("Tournament Rankings", FanTournamentUI.tableCard(table));
    }

    // ------------------------------------------------------ Match Results tab

    private JComponent buildResultsTab() throws SQLException {
        BracketTree tree = bracketService.getBracket(tournament);
        if (tree == null) return padded(FanTournamentUI.message(notCreatedText("Match results")));

        DefaultTableModel model = readOnlyModel("Match", "Round", "Team 1", "Score", "Team 2", "Winner");
        SinglyLinkedList matches = tree.getMatches();
        int played = 0;
        for (int i = 0; i < matches.size(); i++) {
            MatchNode n = (MatchNode) matches.get(i);
            if (!n.isPlayed() || n.getTeam1() == null || n.getTeam2() == null) continue;
            played++;
            String winner = n.getScore1() > n.getScore2() ? n.getTeam1().getTeamName() : n.getTeam2().getTeamName();
            model.addRow(new Object[]{String.format("M%04d", i + 1), tree.roundName(n.getRound()),
                    n.getTeam1().getTeamName(), n.getScore1() + " - " + n.getScore2(),
                    n.getTeam2().getTeamName(), winner});
        }
        if (played == 0) return padded(FanTournamentUI.message("No match has been played yet."));

        JTable table = new JTable(model);
        FanTournamentUI.styleTable(table);
        WinnerRenderer winnerCells = new WinnerRenderer();
        for (int c : new int[]{2, 4, 5}) table.getColumnModel().getColumn(c).setCellRenderer(winnerCells);
        return section("Match Results", FanTournamentUI.tableCard(table));
    }

    // ---------------------------------------------------------------- helpers

    private String notCreatedText(String subject) {
        if (tournament.getStatus() == Tournament.Status.CANCELLED) {
            return "This tournament was cancelled because not enough teams registered.";
        }
        String when = tournament.getStartDateTime() == null ? ""
                : " on " + tournament.getStartDateTime().format(FULL_FMT);
        return subject + " will be available once the tournament starts" + when + ".";
    }

    private static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    /** Bold heading above the content, like "Tournament Rankings". */
    private JComponent section(String heading, JComponent content) {
        JLabel h = new JLabel(heading);
        h.setFont(new Font("Segoe UI", Font.BOLD, 18));
        h.setForeground(Color.BLACK);
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(22, 10, 0, 10));
        p.add(h, BorderLayout.NORTH);
        p.add(content, BorderLayout.CENTER);
        return p;
    }

    private JComponent padded(JComponent c) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(22, 10, 0, 10));
        p.add(c, BorderLayout.NORTH);
        return p;
    }

    /**
     * Match Results: the team that won the row is drawn bold on a light-green pill (Team 1 / Team 2),
     * and the Winner column is bold with a small gold trophy cup, so the winner stands out at a glance.
     */
    private static class WinnerRenderer extends javax.swing.table.DefaultTableCellRenderer {
        private static final Color WIN_FILL = new Color(0xC8, 0xEB, 0xC4);
        private static final Color WIN_TEXT = new Color(0x1F, 0x6B, 0x2A);
        private static final Color GOLD = new Color(0xC9, 0xA8, 0x3A);
        private boolean pill, cup;

        /** Small gold trophy cup shown before the winner's name. */
        private static final Icon CUP = new Icon() {
            @Override public int getIconWidth() { return 16; }
            @Override public int getIconHeight() { return 15; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(GOLD);
                g2.fillRoundRect(x + 3, y, 10, 8, 4, 4);                  // bowl
                g2.fillRect(x + 7, y + 8, 2, 4);                          // stem
                g2.fillRect(x + 4, y + 12, 8, 2);                         // base
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawArc(x, y + 1, 6, 6, 90, 180);                      // handles
                g2.drawArc(x + 10, y + 1, 6, 6, -90, 180);
                g2.dispose();
            }
        };

        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                                 boolean focus, int r, int c) {
            super.getTableCellRendererComponent(t, v, sel, false, r, c);
            String text = v == null ? "" : v.toString();
            String winner = String.valueOf(t.getValueAt(r, 5));
            boolean won = c != 5 && text.equals(winner);
            pill = won;
            cup = c == 5;
            setOpaque(false);
            setHorizontalAlignment(CENTER);
            setBorder(new javax.swing.border.EmptyBorder(0, 8, 0, 8));
            setFont(new Font("Segoe UI", won || cup ? Font.BOLD : Font.PLAIN, 13));
            setForeground(won ? WIN_TEXT : cup ? new Color(0x7A, 0x5A, 0x00) : Color.BLACK);
            setText(text);
            setIcon(cup ? CUP : null);       // gold cup, with a gap before the name
            setIconTextGap(6);
            return this;
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            FontMetrics fm = g2.getFontMetrics(getFont());
            int tw = fm.stringWidth(getText());
            if (pill) {
                int w = Math.min(getWidth() - 8, tw + 26), h = 24;
                g2.setColor(WIN_FILL);
                g2.fillRoundRect((getWidth() - w) / 2, (getHeight() - h) / 2, w, h, h, h);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}