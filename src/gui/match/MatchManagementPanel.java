package gui.match;

import dsa.BracketTree;
import dsa.SinglyLinkedList;
import gui.BracketDiagram;
import gui.Theme;
import gui.merch.ProfileBadge;
import gui.tournament.StatusCellRenderer;
import gui.tournament.TournamentPanel;
import model.Tournament;
import service.MatchService;
import model.MatchEntry;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Match Management: schedule of every bracket match, match details with score updates, and the bracket. */
public class MatchManagementPanel extends JPanel {

    private static final String LIST = "LIST";
    private static final String DETAILS = "DETAILS";
    private static final String BRACKET = "BRACKET";
    private static final String ALL = "All Matches";
    private static final int STATUS_COL = 7;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a", Locale.US);

    private final MatchService service = new MatchService();
    private final CardLayout cards = new CardLayout();
    private final JPanel stack = new JPanel(cards);
    private final MatchTableModel tableModel = new MatchTableModel();
    private final JTable table = new JTable(tableModel);
    private final JTextField searchField = new JTextField();
    private final JLabel countLabel = new JLabel();
    private final List<JButton> filterButtons = new ArrayList<>();
    private final JPanel detailsHolder = new JPanel(new BorderLayout());
    private final JPanel bracketHolder = new JPanel(new BorderLayout());

    private List<MatchEntry> allMatches = new ArrayList<>();
    private String filter = ALL;
    private MatchEntry current;
    private String showing = LIST;

    public MatchManagementPanel() {
        setLayout(new BorderLayout());
        setBackground(Theme.CREAM);
        stack.setOpaque(false);
        detailsHolder.setOpaque(false);
        bracketHolder.setOpaque(false);
        stack.add(buildListCard(), LIST);
        stack.add(detailsHolder, DETAILS);
        stack.add(bracketHolder, BRACKET);
        add(stack, BorderLayout.CENTER);

        // tournaments start on their own when their time arrives, so keep the open screen current
        new Timer(30_000, e -> {
            if (isShowing()) reloadCurrentScreen();
        }).start();
    }

    /** Called every time the section is opened from the sidebar. */
    public void refresh() {
        showList();
    }

    // ------------------------------------------------------------- list screen

    private JPanel buildListCard() {
        JPanel card = page("MATCH MANAGEMENT");

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filters.setOpaque(false);
        for (String name : new String[]{ALL, MatchEntry.UPCOMING, MatchEntry.ONGOING, MatchEntry.COMPLETED}) {
            JButton b = new JButton(name);
            styleFilter(b, name.equals(filter));
            b.addActionListener(e -> {
                filter = name;
                for (JButton other : filterButtons) styleFilter(other, other.getText().equals(filter));
                applyFilter();
            });
            filterButtons.add(b);
            filters.add(b);
        }

        searchField.setPreferredSize(new Dimension(230, 38));
        searchField.setFont(Theme.BASE);
        searchField.setToolTipText("Search by tournament, team, game or round");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        JPanel search = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        search.setOpaque(false);
        JLabel searchLabel = new JLabel("Search:");
        searchLabel.setFont(Theme.BASE);
        search.add(searchLabel);
        search.add(searchField);

        JPanel tools = new JPanel(new BorderLayout());
        tools.setOpaque(false);
        tools.add(filters, BorderLayout.WEST);
        tools.add(search, BorderLayout.EAST);

        JPanel north = (JPanel) ((BorderLayout) card.getLayout()).getLayoutComponent(BorderLayout.NORTH);
        north.add(tools, BorderLayout.SOUTH);

        TournamentPanel.styleTable(table);
        int[] widths = {80, 200, 110, 150, 80, 150, 160, 110};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        table.getColumnModel().getColumn(STATUS_COL).setCellRenderer(new StatusCellRenderer());
        table.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        table.setToolTipText("Click a match to open its details");
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0) showDetails(tableModel.getAt(row));
            }
        });
        card.add(TournamentPanel.tableScroll(table), BorderLayout.CENTER);

        countLabel.setFont(Theme.SMALL);
        countLabel.setForeground(Theme.TEXT_MUTED);
        card.add(countLabel, BorderLayout.SOUTH);
        return card;
    }

    private void styleFilter(JButton b, boolean selected) {
        b.setFont(selected ? Theme.BOLD : Theme.BASE);
        b.setForeground(selected ? Theme.INK : Theme.TEXT_DARK);
        b.setBackground(selected ? Theme.MAROON : Theme.CARD_GRAY);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(130, 36));
    }

    private void showList() {
        showing = LIST;
        reloadList();
        cards.show(stack, LIST);
    }

    private void reloadList() {
        try {
            SinglyLinkedList list = service.getAllMatches();
            List<MatchEntry> matches = new ArrayList<>();
            for (int i = 0; i < list.size(); i++) matches.add((MatchEntry) list.get(i));
            allMatches = matches;
        } catch (SQLException e) {
            allMatches = new ArrayList<>();
            showError(e);
        }
        applyFilter();
    }

    private void applyFilter() {
        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
        List<MatchEntry> shown = new ArrayList<>();
        for (MatchEntry m : allMatches) {
            Tournament t = m.getTournament();
            String text = (m.getMatchCode() + " " + t.getTournamentName() + " " + t.getGameName() + " "
                    + m.getRound() + " " + m.getTeam1Name() + " " + m.getTeam2Name()).toLowerCase(Locale.ROOT);
            if ((ALL.equals(filter) || filter.equals(m.getStatus())) && text.contains(query)) shown.add(m);
        }
        tableModel.setRows(shown);
        countLabel.setText(allMatches.isEmpty()
                ? "No matches yet. Matches appear here once a tournament starts."
                : shown.size() + " of " + allMatches.size() + " matches");
    }

    // ---------------------------------------------------------- details screen

    private void showDetails(MatchEntry entry) {
        current = entry;
        showing = DETAILS;
        detailsHolder.removeAll();
        detailsHolder.add(buildDetails(entry), BorderLayout.CENTER);
        detailsHolder.revalidate();
        detailsHolder.repaint();
        cards.show(stack, DETAILS);
    }

    private JPanel buildDetails(MatchEntry m) {
        JPanel card = page("MATCH DETAILS");
        Tournament t = m.getTournament();

        JLabel name = new JLabel(t.getTournamentName());
        name.setFont(new Font("Segoe UI", Font.BOLD, 20));
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        heading.add(name, BorderLayout.WEST);
        JPanel north = (JPanel) ((BorderLayout) card.getLayout()).getLayoutComponent(BorderLayout.NORTH);
        north.add(heading, BorderLayout.SOUTH);

        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.gridy = 0;
        c.weighty = 1;
        c.gridx = 0;
        c.weightx = 0.62;
        c.insets = new Insets(0, 0, 0, 16);
        body.add(scoreCard(m), c);
        c.gridx = 1;
        c.weightx = 0.38;
        c.insets = new Insets(0, 0, 0, 0);
        body.add(infoCard(m), c);
        card.add(body, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        buttons.setOpaque(false);
        if (MatchEntry.ONGOING.equals(m.getStatus())) {
            JButton update = new Theme.Btn("Update Score", Theme.MAROON, Theme.INK);
            update.addActionListener(e -> updateScore(m));
            buttons.add(update);
        }
        JButton bracket = new Theme.Btn("View Bracket", Theme.MAROON, Theme.INK);
        bracket.addActionListener(e -> showBracket(t));
        buttons.add(bracket);
        JButton back = new Theme.Btn("Back", Theme.CARD_GRAY, Theme.TEXT_DARK);
        back.addActionListener(e -> showList());
        buttons.add(back);
        card.add(buttons, BorderLayout.SOUTH);
        return card;
    }

    private JComponent scoreCard(MatchEntry m) {
        Theme.Card card = new Theme.Card(Theme.CARD_GRAY, 16);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel caption = new JLabel("MATCH SCORE");
        caption.setFont(Theme.SMALL);
        caption.setForeground(Theme.TEXT_MUTED);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(caption, BorderLayout.WEST);
        top.add(statusBadge(m.getStatus()), BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);

        boolean played = m.getNode().isPlayed();
        JPanel teams = new JPanel(new GridLayout(2, 3, 10, 6));
        teams.setOpaque(false);
        teams.add(big(m.getTeam1Name(), 20));
        teams.add(big("vs", 16));
        teams.add(big(m.getTeam2Name(), 20));
        JLabel s1 = big(played ? String.valueOf(m.getNode().getScore1()) : "-", 44);
        JLabel s2 = big(played ? String.valueOf(m.getNode().getScore2()) : "-", 44);
        s1.setForeground(Theme.MAROON);
        s2.setForeground(Theme.MAROON);
        teams.add(s1);
        teams.add(new JLabel());
        teams.add(s2);
        card.add(teams, BorderLayout.CENTER);

        String note = m.getRound() + "  ·  Best of " + m.getTournament().getBestOf();
        if (played) note += "  ·  Winner: " + m.getWinnerName();
        else if (!m.hasTeams()) note += "  ·  Waiting for the previous round";
        JLabel noteLabel = new JLabel(note);
        noteLabel.setFont(Theme.BASE);
        noteLabel.setForeground(Theme.TEXT_MUTED);
        card.add(noteLabel, BorderLayout.SOUTH);
        return card;
    }

    private JComponent infoCard(MatchEntry m) {
        Tournament t = m.getTournament();
        Theme.Card card = new Theme.Card(Theme.CARD_GRAY, 16);
        card.setLayout(new GridLayout(0, 1, 0, 2));
        card.setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel head = new JLabel("MATCH INFORMATION");
        head.setFont(Theme.BOLD);
        card.add(head);
        String date = m.getSchedule() == null ? "-"
                : m.getSchedule().format(DATE_FMT) + "  ·  " + m.getSchedule().format(TIME_FMT);
        String[][] facts = {
                {"Match ID", m.getMatchCode()},
                {"Date & Time", date},
                {"Game", t.getGameName()},
                {"Format", "Best of " + t.getBestOf()},
                {"Round", m.getRound()},
                {"Status", m.getStatus()}};
        for (String[] f : facts) {
            JLabel label = new JLabel("<html><span style='color:#787672'>" + f[0] + "</span><br><b>"
                    + escape(f[1]) + "</b></html>");
            label.setFont(Theme.BASE);
            card.add(label);
        }
        return card;
    }

    private void updateScore(MatchEntry m) {
        int bestOf = m.getTournament().getBestOf();
        int need = (bestOf + 1) / 2;
        JSpinner s1 = new JSpinner(new SpinnerNumberModel(0, 0, need, 1));
        JSpinner s2 = new JSpinner(new SpinnerNumberModel(0, 0, need, 1));
        JPanel form = new JPanel(new GridLayout(2, 2, 10, 8));
        form.add(new JLabel(m.getTeam1Name()));
        form.add(s1);
        form.add(new JLabel(m.getTeam2Name()));
        form.add(s2);

        int choice = JOptionPane.showConfirmDialog(this, form,
                "Update Score - Best of " + bestOf + " (first to " + need + ")",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) return;

        try {
            String error = service.recordResult(m, (Integer) s1.getValue(), (Integer) s2.getValue());
            if (error != null) {
                JOptionPane.showMessageDialog(this, error, "Update Score", JOptionPane.WARNING_MESSAGE);
                return;
            }
            JOptionPane.showMessageDialog(this, "Result saved.", "Update Score", JOptionPane.INFORMATION_MESSAGE);
            reloadDetails();
        } catch (SQLException e) {
            showError(e);
        }
    }

    private void reloadDetails() {
        try {
            MatchEntry fresh = service.reload(current);
            if (fresh == null) showList();
            else showDetails(fresh);
        } catch (SQLException e) {
            showError(e);
        }
    }

    // ---------------------------------------------------------- bracket screen

    private void showBracket(Tournament t) {
        showing = BRACKET;
        JPanel card = page("TOURNAMENT BRACKET");
        JLabel name = new JLabel(t.getTournamentName());
        name.setFont(new Font("Segoe UI", Font.BOLD, 20));
        JPanel north = (JPanel) ((BorderLayout) card.getLayout()).getLayoutComponent(BorderLayout.NORTH);
        north.add(name, BorderLayout.SOUTH);

        try {
            BracketTree tree = service.getBracket(t);
            if (tree == null) {
                card.add(new JLabel("No bracket has been created yet."), BorderLayout.CENTER);
            } else {
                JScrollPane scroll = new JScrollPane(new BracketDiagram(tree));
                scroll.setBorder(null);
                scroll.getViewport().setBackground(Theme.CREAM);
                card.add(scroll, BorderLayout.CENTER);
            }
        } catch (SQLException e) {
            showError(e);
        }

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        buttons.setOpaque(false);
        JButton back = new Theme.Btn("Back to Match", Theme.CARD_GRAY, Theme.TEXT_DARK);
        back.addActionListener(e -> reloadDetails());
        JButton schedule = new Theme.Btn("Match Schedule", Theme.MAROON, Theme.INK);
        schedule.addActionListener(e -> showList());
        buttons.add(back);
        buttons.add(schedule);
        card.add(buttons, BorderLayout.SOUTH);

        bracketHolder.removeAll();
        bracketHolder.add(card, BorderLayout.CENTER);
        bracketHolder.revalidate();
        bracketHolder.repaint();
        cards.show(stack, BRACKET);
    }

    // ---------------------------------------------------------------- helpers

    private void reloadCurrentScreen() {
        if (LIST.equals(showing)) reloadList();
        else if (DETAILS.equals(showing) && current != null) reloadDetails();
    }

    /** Same page frame as the other management screens: 25px padding, title left, admin badge right. */
    private JPanel page(String titleText) {
        JPanel card = new JPanel(new BorderLayout(0, 16));
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(25, 25, 25, 25));

        JLabel title = new JLabel(titleText);
        title.setFont(Theme.TITLE);
        title.setForeground(Color.BLACK);
        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.add(title, BorderLayout.WEST);
        titleRow.add(new ProfileBadge("Admin"), BorderLayout.EAST);

        JPanel north = new JPanel(new BorderLayout(0, 18));
        north.setOpaque(false);
        north.add(titleRow, BorderLayout.NORTH);
        card.add(north, BorderLayout.NORTH);
        return card;
    }

    private JComponent statusBadge(String status) {
        JTable dummy = new JTable();
        Component badge = new StatusCellRenderer().getTableCellRendererComponent(dummy, status, false, false, 0, 0);
        return (JComponent) badge;
    }

    private JLabel big(String text, int size) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(new Font("Segoe UI", Font.BOLD, size));
        l.setForeground(Theme.TEXT_DARK);
        return l;
    }

    private static String escape(String s) {
        return s == null ? "-" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void showError(SQLException e) {
        JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage(), "Match Management",
                JOptionPane.ERROR_MESSAGE);
    }

    // ------------------------------------------------------------- table model

    private static class MatchTableModel extends AbstractTableModel {
        private static final String[] COLUMNS =
                {"Match ID", "Tournament", "Round", "Team 1", "Score", "Team 2", "Date & Time", "Status"};
        private List<MatchEntry> rows = new ArrayList<>();

        void setRows(List<MatchEntry> rows) {
            this.rows = rows;
            fireTableDataChanged();
        }

        MatchEntry getAt(int row) { return rows.get(row); }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLUMNS.length; }
        @Override public String getColumnName(int c) { return COLUMNS[c]; }
        @Override public boolean isCellEditable(int r, int c) { return false; }

        @Override public Object getValueAt(int r, int c) {
            MatchEntry m = rows.get(r);
            switch (c) {
                case 0: return m.getMatchCode();
                case 1: return m.getTournament().getTournamentName();
                case 2: return m.getRound();
                case 3: return m.getTeam1Name();
                case 4: return m.getScore();
                case 5: return m.getTeam2Name();
                case 6: return m.getSchedule() == null ? "-"
                        : m.getSchedule().format(DATE_FMT) + " " + m.getSchedule().format(TIME_FMT);
                default: return m.getStatus();
            }
        }
    }
}