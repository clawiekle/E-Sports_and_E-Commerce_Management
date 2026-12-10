package gui.match;

import dsa.BracketTree;
import dsa.SinglyLinkedList;
import gui.BracketDiagram;
import gui.Theme;
import gui.merch.ProfileBadge;
import model.Team;
import model.Tournament;
import protocol.MatchService;
import model.MatchEntry;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.LocalDate;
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
    private static final int STATUS_COL = 4;
    private static final int ACTION_COL = 5;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM. d, yyyy", Locale.US);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a", Locale.US);
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("MMM. d", Locale.US);

    private final MatchService service = new MatchService();
    private final CardLayout cards = new CardLayout();
    private final JPanel stack = new JPanel(cards);
    private final MatchTableModel tableModel = new MatchTableModel();
    private final JTable table = new JTable(tableModel);
    private final JTextField searchField = new JTextField() {
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) {
                g.setFont(getFont());
                g.setColor(Theme.TEXT_MUTED);
                g.drawString("Search matches", getInsets().left,
                        (getHeight() + g.getFontMetrics().getAscent()) / 2 - 2);
            }
        }
    };
    private final JLabel countLabel = new JLabel();
    private final JLabel rangeLabel = new JLabel();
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

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        filters.setOpaque(false);
        for (String name : new String[]{ALL, MatchEntry.UPCOMING, MatchEntry.ONGOING, MatchEntry.COMPLETED}) {
            FilterButton b = new FilterButton(name);
            b.setSelected(name.equals(filter));
            b.addActionListener(e -> {
                filter = name;
                for (JButton other : filterButtons) other.setSelected(other.getText().equals(filter));
                applyFilter();
            });
            filterButtons.add(b);
            filters.add(b);
        }

        searchField.setPreferredSize(new Dimension(180, 34));
        searchField.setFont(Theme.SMALL);
        searchField.setBackground(Theme.CARD_GRAY);
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.MAROON_LIGHT), new EmptyBorder(0, 10, 0, 10)));
        searchField.setToolTipText("Search by tournament, team, game or round");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        JButton searchButton = new Theme.Btn("Search", Theme.MAROON, Color.WHITE);
        searchButton.setPreferredSize(new Dimension(84, 34));
        searchButton.addActionListener(e -> applyFilter());
        JPanel search = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        search.setOpaque(false);
        search.add(searchField);
        search.add(searchButton);

        JPanel tools = new JPanel(new BorderLayout());
        tools.setOpaque(false);
        tools.add(filters, BorderLayout.WEST);
        tools.add(search, BorderLayout.EAST);

        JLabel heading = new JLabel("Match Schedule");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 15));
        rangeLabel.setFont(Theme.SMALL);
        rangeLabel.setForeground(Theme.TEXT_MUTED);
        JPanel headingRow = new JPanel(new BorderLayout());
        headingRow.setOpaque(false);
        headingRow.add(heading, BorderLayout.WEST);
        headingRow.add(rangeLabel, BorderLayout.EAST);

        JPanel bar = new JPanel(new BorderLayout(0, 14));
        bar.setOpaque(false);
        bar.add(tools, BorderLayout.NORTH);
        bar.add(headingRow, BorderLayout.SOUTH);
        JPanel north = (JPanel) ((BorderLayout) card.getLayout()).getLayoutComponent(BorderLayout.NORTH);
        north.add(bar, BorderLayout.SOUTH);

        styleScheduleTable();
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0) showDetails(tableModel.getAt(row));
            }
        });
        // same look as the Team / Tournament tables: rounded grey card, maroon header
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        JViewport headerPort = new JViewport();
        headerPort.setOpaque(false);
        headerPort.setView(table.getTableHeader());
        scroll.setColumnHeader(headerPort);
        Theme.Card tableCard = new Theme.Card(TABLE_GRAY, 18);
        tableCard.setLayout(new BorderLayout());
        tableCard.setBorder(new EmptyBorder(4, 4, 4, 4));
        tableCard.add(scroll, BorderLayout.CENTER);
        card.add(tableCard, BorderLayout.CENTER);

        countLabel.setFont(Theme.SMALL);
        countLabel.setForeground(Theme.TEXT_MUTED);
        JLabel hint = new JLabel("Select View to open a match");
        hint.setFont(Theme.SMALL);
        hint.setForeground(Theme.TEXT_MUTED);
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(countLabel, BorderLayout.WEST);
        footer.add(hint, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private static final Color TABLE_GRAY = new Color(0xE2, 0xE1, 0xDD);   // same as Team / Tournament tables
    private static final Color TABLE_GRID = new Color(0xD0, 0xCF, 0xCB);
    private static final Color ROW_SELECTED = new Color(0xCE, 0xCD, 0xC8);

    private void styleScheduleTable() {
        table.setRowHeight(46);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setOpaque(false);
        table.setGridColor(TABLE_GRID);
        table.setShowVerticalLines(true);
        table.setShowHorizontalLines(false);
        table.setIntercellSpacing(new Dimension(1, 0));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        DefaultTableCellRenderer text = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, false, r, c);
                setOpaque(sel);
                setBackground(ROW_SELECTED);
                setForeground(Color.BLACK);
                setHorizontalAlignment(CENTER);
                setBorder(new EmptyBorder(0, 7, 0, 7));
                return this;
            }
        };
        table.setDefaultRenderer(Object.class, text);

        DefaultTableCellRenderer head = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
                super.getTableCellRendererComponent(t, v, false, false, r, c);
                setOpaque(true);                                  // maroon header bar, cream text
                setBackground(Theme.MAROON);
                setFont(new Font("Segoe UI", Font.BOLD, 13));
                setForeground(Theme.INK);
                setHorizontalAlignment(CENTER);
                setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.MAROON_LIGHT));
                return this;
            }
        };
        table.getTableHeader().setDefaultRenderer(head);
        table.getTableHeader().setOpaque(false);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 46));

        int[] widths = {80, 170, 210, 110, 100, 80};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        table.getColumnModel().getColumn(STATUS_COL).setCellRenderer(gui.StatusPill.renderer(ROW_SELECTED));
        table.getColumnModel().getColumn(ACTION_COL).setCellRenderer((t, v, sel, focus, r, c) -> {
            boolean live = MatchEntry.ONGOING.equals(tableModel.getAt(r).getStatus());
            return new Pill("View", live ? Theme.MAROON : new Color(0xF7, 0xF5, 0xF0), live ? Color.WHITE : Theme.TEXT_MUTED, sel);
        });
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
        LocalDate first = null;
        LocalDate last = null;
        for (MatchEntry m : allMatches) {
            Tournament t = m.getTournament();
            String text = (m.getMatchCode() + " " + t.getTournamentName() + " " + t.getGameName() + " "
                    + m.getRound() + " " + m.getTeam1Name() + " " + m.getTeam2Name()).toLowerCase(Locale.ROOT);
            if ((ALL.equals(filter) || filter.equals(m.getStatus())) && text.contains(query)) {
                shown.add(m);
                if (m.getSchedule() != null) {
                    LocalDate day = m.getSchedule().toLocalDate();
                    if (first == null || day.isBefore(first)) first = day;
                    if (last == null || day.isAfter(last)) last = day;
                }
            }
        }
        tableModel.setRows(shown);
        rangeLabel.setText(rangeText(first, last));
        countLabel.setText(allMatches.isEmpty()
                ? "No matches yet. Matches appear here once a tournament starts."
                : shown.size() == allMatches.size() ? allMatches.size() + " total tournament matches"
                : shown.size() + " of " + allMatches.size() + " matches");
    }

    /** "Oct. 17, 2026", "Oct. 17-18, 2026" or "Oct. 30 - Nov. 2, 2026". */
    private static String rangeText(LocalDate first, LocalDate last) {
        if (first == null) return " ";
        if (first.equals(last)) return first.format(DATE_FMT);
        if (first.getMonth() == last.getMonth() && first.getYear() == last.getYear()) {
            return first.format(DAY_FMT) + "-" + last.getDayOfMonth() + ", " + last.getYear();
        }
        return first.format(DAY_FMT) + " - " + last.format(DATE_FMT);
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
        JPanel card = page("MATCH DETAILS", this::showList);
        Tournament t = m.getTournament();
        JPanel north = (JPanel) ((BorderLayout) card.getLayout()).getLayoutComponent(BorderLayout.NORTH);
        north.add(tournamentHeader(t, false), BorderLayout.SOUTH);

        SinglyLinkedList games = new SinglyLinkedList();
        try {
            games = service.getGameWinners(m);
        } catch (SQLException e) {
            showError(e);
        }

        JPanel left = new JPanel(new BorderLayout(0, 14));
        left.setOpaque(false);
        left.add(scoreCard(m, games), BorderLayout.NORTH);
        left.add(gameResults(m, games), BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout(16, 0));
        body.setOpaque(false);
        body.add(left, BorderLayout.CENTER);
        body.add(infoCard(m), BorderLayout.EAST);
        card.add(body, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new BorderLayout());
        buttons.setOpaque(false);
        if (MatchEntry.ONGOING.equals(m.getStatus())) {
            JButton update = new Theme.Btn("Update Score", Theme.MAROON, Color.WHITE);
            update.addActionListener(e -> updateScore(m));
            buttons.add(update, BorderLayout.WEST);
        } else if (MatchEntry.COMPLETED.equals(m.getStatus())) {
            JButton schedule = new Theme.Btn("Match Schedule", Theme.CARD_GRAY, Theme.TEXT_DARK);
            schedule.addActionListener(e -> showList());
            buttons.add(schedule, BorderLayout.WEST);
        }
        card.add(buttons, BorderLayout.SOUTH);
        return card;
    }

    /** Wins of each team: the saved series score, or the games played so far. */
    private static int[] seriesScore(MatchEntry m, SinglyLinkedList games) {
        if (m.getNode().isPlayed()) return new int[]{m.getNode().getScore1(), m.getNode().getScore2()};
        int[] score = new int[2];
        for (int i = 0; i < games.size(); i++) {
            score[(Integer) games.get(i) == m.getTeam1().getTeamID() ? 0 : 1]++;
        }
        return score;
    }

    private JComponent scoreCard(MatchEntry m, SinglyLinkedList games) {
        Theme.Card card = new Theme.Card(Theme.CARD_GRAY, 8);
        card.setLayout(new BorderLayout(0, 6));
        card.setBorder(new EmptyBorder(12, 16, 12, 16));

        JLabel caption = new JLabel("MATCH SCORE");
        caption.setFont(Theme.SMALL);
        caption.setForeground(Theme.TEXT_MUTED);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(caption, BorderLayout.WEST);
        JPanel statusWrap = new JPanel(new GridBagLayout());
        statusWrap.setOpaque(false);
        statusWrap.add(gui.StatusPill.label(m.getStatus()));
        top.add(statusWrap, BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);

        boolean started = !MatchEntry.UPCOMING.equals(m.getStatus());
        int[] score = started ? seriesScore(m, games) : null;
        JPanel teams = new JPanel(new GridLayout(2, 3, 10, 0));
        teams.setOpaque(false);
        teams.add(big(m.getTeam1Name(), 17));
        teams.add(new JLabel());
        teams.add(big(m.getTeam2Name(), 17));
        JLabel s1 = big(started ? String.valueOf(score[0]) : "-", 36);
        JLabel s2 = big(started ? String.valueOf(score[1]) : "-", 36);
        s1.setForeground(Theme.MAROON);
        s2.setForeground(Theme.MAROON);
        teams.add(s1);
        JLabel vs = big("vs", 14);
        vs.setForeground(Theme.TEXT_MUTED);
        teams.add(vs);
        teams.add(s2);
        card.add(teams, BorderLayout.CENTER);

        String note = m.getRound() + "  \u00b7  Best of " + m.getTournament().getBestOf();
        if (m.getNode().isPlayed()) note += "  \u00b7  Winner: " + m.getWinnerName();
        else if (!m.hasTeams()) note += "  \u00b7  Waiting for the previous round";
        JLabel noteLabel = new JLabel(note);
        noteLabel.setFont(Theme.SMALL);
        noteLabel.setForeground(Theme.TEXT_MUTED);
        card.add(noteLabel, BorderLayout.SOUTH);
        return card;
    }

    private JComponent gameResults(MatchEntry m, SinglyLinkedList games) {
        DefaultTableModel model = new DefaultTableModel(new String[]{"Game", "Winner", "Result"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        boolean played = m.getNode().isPlayed();
        int wins1 = 0;
        int wins2 = 0;
        for (int i = 0; i < games.size(); i++) {
            boolean first = (Integer) games.get(i) == m.getTeam1().getTeamID();
            if (first) wins1++;
            else wins2++;
            model.addRow(new Object[]{"Game " + (i + 1), first ? m.getTeam1Name() : m.getTeam2Name(), wins1 + " - " + wins2});
        }
        if (played && (wins1 != m.getNode().getScore1() || wins2 != m.getNode().getScore2())) {
            // the score was entered as a whole series, so the single games are not known
            model.setRowCount(0);
            model.addRow(new Object[]{"Series", m.getWinnerName(), m.getScore()});
        } else if (!played) {
            model.addRow(new Object[]{"Game " + (games.size() + 1), "Not played", "-"});
        }

        // the deciding game is the last row once the match is finished
        final int decidingRow = played ? model.getRowCount() - 1 : -1;
        final Color goldRow = new Color(0xF4, 0xEC, 0xC2);
        final Color goldEdge = new Color(0xC9, 0xA8, 0x3A);

        JTable results = new JTable(model);
        results.setRowHeight(32);
        results.setFont(Theme.SMALL);
        results.setBackground(Theme.CREAM);
        results.setGridColor(Theme.LINE_GRAY);
        results.setShowVerticalLines(false);
        results.setRowSelectionAllowed(false);
        results.setFocusable(false);
        results.setFillsViewportHeight(true);
        results.getTableHeader().setReorderingAllowed(false);
        // header and cells use the same centred alignment, so each value sits under its heading
        results.getTableHeader().setDefaultRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, false, false, r, c);
                setOpaque(true);
                setBackground(Theme.CARD_GRAY);
                setForeground(Theme.TEXT_DARK);
                setFont(new Font("Segoe UI", Font.BOLD, 12));
                setHorizontalAlignment(CENTER);
                setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE_GRAY));
                return this;
            }
        });
        results.getTableHeader().setPreferredSize(new Dimension(0, 30));
        results.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, false, false, r, c);
                boolean deciding = r == decidingRow;
                setOpaque(true);
                setBackground(deciding ? goldRow : Theme.CREAM);
                setForeground(Theme.TEXT_DARK);
                setFont(new Font("Segoe UI", deciding ? Font.BOLD : Font.PLAIN, 12));
                setHorizontalAlignment(CENTER);
                String text = v == null ? "" : v.toString();
                if (deciding && c == 0) text = text + "  \u2605";          // star on the deciding game
                setText(text);
                setToolTipText(deciding ? "Deciding game: this win decided the match" : null);
                setBorder(deciding && c == 0 ? BorderFactory.createMatteBorder(0, 4, 0, 0, goldEdge)
                        : new EmptyBorder(0, 4, 0, 4));
                return this;
            }
        });
        JScrollPane scroll = new JScrollPane(results);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.LINE_GRAY));
        scroll.getViewport().setBackground(Theme.CREAM);

        JLabel heading = new JLabel("GAME RESULTS");
        heading.setFont(Theme.BOLD);
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        panel.add(heading, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JComponent infoCard(MatchEntry m) {
        Tournament t = m.getTournament();
        JPanel card = new JPanel();
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE_GRAY), new EmptyBorder(10, 14, 10, 14)));
        card.setPreferredSize(new Dimension(230, 0));

        JLabel head = new JLabel("MATCH INFORMATION");
        head.setFont(Theme.BOLD);
        card.add(head);
        String date = m.getSchedule() == null ? "-"
                : m.getSchedule().format(DATE_FMT) + "  \u00b7  " + m.getSchedule().format(TIME_FMT);
        String[][] facts = {
                {"Date & Time", date},
                {"Tournament", t.getTournamentName()},
                {"Game", t.getGameName()},
                {"Format", "Best of " + t.getBestOf()},
                {"Round", m.getRound()},
                {"Status", m.getStatus()}};
        for (String[] f : facts) {
            JLabel label = new JLabel("<html><span style='color:#787672'>" + f[0] + "</span><br>"
                    + escape(f[1]) + "</html>");
            label.setFont(Theme.SMALL);
            card.add(Box.createVerticalStrut(8));
            card.add(label);
        }
        return card;
    }

    /**
     * Matches are played in schedule order: the earliest unfinished match (with both teams set)
     * in the same tournament must be completed first. Returns that match, or null if m may be scored.
     */
    private MatchEntry earlierUnfinished(MatchEntry m) throws SQLException {
        SinglyLinkedList list = service.getMatches(m.getTournament());
        for (int i = 0; i < list.size(); i++) {
            MatchEntry other = (MatchEntry) list.get(i);
            if (other.getNumber() == m.getNumber()) continue;
            boolean earlier = (other.getSchedule() != null && m.getSchedule() != null)
                    ? other.getSchedule().isBefore(m.getSchedule())
                    : other.getNumber() < m.getNumber();
            if (earlier && other.hasTeams() && !other.getNode().isPlayed()) return other;
        }
        return null;
    }

    /** The "who won this game?" dialog over a dimmed window. */
    private void updateScore(MatchEntry m) {
        try {
            MatchEntry first = earlierUnfinished(m);
            if (first != null) {
                String when = first.getSchedule() == null ? "" : " (scheduled " + first.getSchedule()
                        .format(DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.US)) + ")";
                gui.CenterNotice.show(this, "Complete " + first.getMatchCode() + " " + first.getTeam1Name()
                        + " vs " + first.getTeam2Name() + when + " before updating this match.");
                return;
            }
            int gameNo = service.getGameWinners(m).size() + 1;
            Team winner = UpdateScoreDialog.ask(this, m, gameNo);
            if (winner == null) return;
            String error = service.recordGame(m, winner);
            if (error != null) {
                JOptionPane.showMessageDialog(this, error, "Update Score", JOptionPane.WARNING_MESSAGE);
            }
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
        JPanel north = (JPanel) ((BorderLayout) card.getLayout()).getLayoutComponent(BorderLayout.NORTH);
        north.add(tournamentHeader(t, true), BorderLayout.SOUTH);

        String footnote = " ";
        try {
            BracketTree tree = service.getBracket(t);
            if (tree == null) {
                card.add(new JLabel("No bracket has been created yet."), BorderLayout.CENTER);
            } else {
                JScrollPane scroll = new JScrollPane(new BracketDiagram(tree));
                scroll.setBorder(null);
                scroll.getViewport().setBackground(Theme.CREAM);
                card.add(scroll, BorderLayout.CENTER);
                footnote = roundDates(t, tree);
            }
        } catch (SQLException e) {
            showError(e);
        }

        JLabel note = new JLabel(footnote);
        note.setFont(Theme.SMALL);
        note.setForeground(Theme.TEXT_MUTED);
        JButton schedule = new Theme.Btn("Match Schedule", Theme.CARD_GRAY, Theme.TEXT_DARK);
        schedule.addActionListener(e -> showList());
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(note, BorderLayout.WEST);
        footer.add(schedule, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);

        bracketHolder.removeAll();
        bracketHolder.add(card, BorderLayout.CENTER);
        bracketHolder.revalidate();
        bracketHolder.repaint();
        cards.show(stack, BRACKET);
    }

    /** Tournament name, info tags and the "Match Details | Bracket" tabs. */
    private JComponent tournamentHeader(Tournament t, boolean bracketTab) {
        JLabel name = new JLabel(t.getTournamentName());
        name.setFont(new Font("Segoe UI", Font.BOLD, 18));

        JPanel tags = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        tags.setOpaque(false);
        tags.setBorder(new EmptyBorder(0, -8, 0, 0));   // lines the first tag up with the title
        tags.add(tag(t.getGameName()));
        tags.add(tag("Best of " + t.getBestOf()));
        tags.add(tag(t.getRegisteredTeams() + " Teams"));
        tags.add(tag(t.getDateRangeText()));
        if (t.getStartDateTime() != null) tags.add(tag(t.getStartDateTime().format(TIME_FMT)));

        JButton details = tab("Match Details", !bracketTab);
        JButton bracket = tab("Bracket", bracketTab);
        if (bracketTab) details.addActionListener(e -> reloadDetails());
        else bracket.addActionListener(e -> showBracket(t));
        JPanel tabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        tabs.setOpaque(false);
        tabs.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE_GRAY),
                new EmptyBorder(0, -16, 0, 0)));
        tabs.add(details);
        tabs.add(bracket);

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        for (JComponent c : new JComponent[]{name, tags, tabs}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        header.add(name);
        header.add(Box.createVerticalStrut(8));
        header.add(tags);
        header.add(Box.createVerticalStrut(14));
        header.add(tabs);
        return header;
    }

    private JLabel tag(String text) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(Theme.SMALL);
        l.setForeground(Theme.TEXT_DARK);
        l.setOpaque(true);
        l.setBackground(Theme.CARD_GRAY);
        l.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.MAROON_LIGHT), new EmptyBorder(4, 18, 4, 18)));
        return l;
    }

    private JButton tab(String text, boolean active) {
        JButton b = new JButton(text);
        b.setFont(active ? Theme.BOLD : Theme.BASE);
        b.setForeground(active ? Theme.TEXT_DARK : Theme.TEXT_MUTED);
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(active
                ? BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, Theme.MAROON), new EmptyBorder(4, 8, 4, 8))
                : new EmptyBorder(4, 8, 6, 8));
        return b;
    }

    /** Footnote such as "QF & SF: Oct. 17  \u00b7  Final: Oct. 18  \u00b7  Best of 1", from the match schedule. */
    private String roundDates(Tournament t, BracketTree tree) throws SQLException {
        DateTimeFormatter day = DateTimeFormatter.ofPattern("MMM. d", Locale.US);
        SinglyLinkedList matches = service.getMatches(t);
        StringBuilder text = new StringBuilder();
        String rounds = "";
        String date = null;
        int lastRound = 0;
        for (int i = 0; i < matches.size(); i++) {
            MatchEntry m = (MatchEntry) matches.get(i);   // listed earliest round first
            int round = m.getNode().getRound();
            if (round == lastRound || m.getSchedule() == null) continue;
            lastRound = round;
            int fromFinal = tree.getRounds() - round;
            String shortName = fromFinal == 0 ? "Final" : fromFinal == 1 ? "SF" : fromFinal == 2 ? "QF" : "R" + (2 << fromFinal);
            String when = m.getSchedule().format(day);
            if (date != null && !date.equals(when)) {
                text.append(rounds).append(": ").append(date).append("  \u00b7  ");
                rounds = "";
            }
            rounds = rounds.isEmpty() ? shortName : rounds + " & " + shortName;
            date = when;
        }
        if (date != null) text.append(rounds).append(": ").append(date).append("  \u00b7  ");
        return text.append("Best of ").append(t.getBestOf()).toString();
    }

    // ---------------------------------------------------------------- helpers

    private void reloadCurrentScreen() {
        if (LIST.equals(showing)) reloadList();
        else if (DETAILS.equals(showing) && current != null) reloadDetails();
    }

    /** Same page frame as the other management screens: 25px padding, title left, admin badge right. */
    private JPanel page(String titleText) { return page(titleText, null); }

    /** Page with a title row; when onBack is given a grey "<" button sits at the upper left, like the other managements. */
    private JPanel page(String titleText, Runnable onBack) {
        JPanel card = new JPanel(new BorderLayout(0, 16));
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(25, 25, 25, 25));

        JLabel title = new JLabel(titleText);
        title.setFont(Theme.TITLE);
        title.setForeground(Color.BLACK);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        left.setOpaque(false);
        if (onBack != null) {
            ArrowButton back = new ArrowButton();
            back.setToolTipText("Back");
            back.addActionListener(e -> onBack.run());
            left.add(back);
        }
        left.add(title);
        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.add(left, BorderLayout.WEST);
        titleRow.add(new ProfileBadge("Admin"), BorderLayout.EAST);

        JPanel north = new JPanel(new BorderLayout(0, 18));
        north.setOpaque(false);
        north.add(titleRow, BorderLayout.NORTH);
        card.add(north, BorderLayout.NORTH);
        return card;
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

    // ------------------------------------------------------------------ widgets

    /** Filter tab: underlined when selected, a grey pill otherwise. */
    private static class FilterButton extends JButton {
        FilterButton(String text) {
            super(text);
            setFont(Theme.SMALL);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(text.length() > 10 ? 100 : 88, 34));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (isSelected()) {
                g2.setColor(Theme.MAROON);
                g2.fillRect(0, getHeight() - 2, getWidth(), 2);
            } else {
                g2.setColor(Theme.CARD_GRAY);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 22, 22);
            }
            g2.setColor(Theme.TEXT_DARK);
            g2.setFont(isSelected() ? getFont().deriveFont(Font.BOLD) : getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                    (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    /** Rounded label used for the status badges and the View buttons. */
    private static class Pill extends JComponent {
        private final String text;
        private final Color fill;
        private final Color ink;
        private final boolean selected;

        Pill(String text, Color fill, Color ink, boolean selected) {
            this.text = text;
            this.fill = fill;
            this.ink = ink;
            this.selected = selected;
            setPreferredSize(new Dimension(84, 22));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (selected) {
                g2.setColor(ROW_SELECTED);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
            int w = Math.min(84, getWidth() - 8);
            int h = Math.min(22, getHeight());
            int x = (getWidth() - w) / 2;
            int y = (getHeight() - h) / 2;
            g2.setColor(fill);
            g2.fillRoundRect(x, y, w, h, 10, 10);
            g2.setColor(ink);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, x + (w - fm.stringWidth(text)) / 2, y + (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    // ------------------------------------------------------------- table model

    private static class MatchTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"Time", "Tournament", "Teams", "Game", "Status", "Action"};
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
                case 0: return m.getSchedule() == null ? "-"
                        : "<html>" + m.getSchedule().format(DAY_FMT) + "<br>" + m.getSchedule().format(TIME_FMT) + "</html>";
                case 1: return m.getTournament().getTournamentName();
                case 2: return m.getTeam1Name() + " vs " + m.getTeam2Name();
                case 3: return m.getTournament().getGameName();
                case STATUS_COL: return m.getStatus();
                default: return "View";
            }
        }
    }

    /** Grey rounded back button with a "<" arrow (same as Tournament / Team Management). */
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
            g2.setColor(getModel().isRollover() ? new Color(0xC4, 0xC3, 0xBE) : Theme.CARD_GRAY);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            g2.setColor(new Color(0x55, 0x55, 0x55));
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int cx = getWidth() / 2, cy = getHeight() / 2;
            g2.drawLine(cx + 3, cy - 7, cx - 3, cy);
            g2.drawLine(cx - 3, cy, cx + 3, cy + 7);
            g2.dispose();
        }
    }
}