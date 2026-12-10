package gui.fan.tournament;

import dsa.SinglyLinkedList;
import gui.Theme;
import gui.merch.ProfileBadge;
import gui.merch.SearchBox;
import model.Fan;
import model.Team;
import model.Tournament;
import protocol.TournamentService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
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
 * Fan "Tournament" section.
 * List screen: Ongoing / Upcoming / Completed filter, search box and a read-only table.
 * Clicking a row opens FanTournamentViewPanel (Teams / Bracket / Rankings / Match Results).
 */
public class FanTournamentPanel extends JPanel {

    private static final String LIST = "LIST";
    private static final String VIEW = "VIEW";
    private static final String TEAM = "TEAM";
    private static final Tournament.Status[] FILTERS = {
            Tournament.Status.ONGOING, Tournament.Status.UPCOMING, Tournament.Status.COMPLETED};

    private final Fan fan;
    private final TournamentService service = new TournamentService();

    private final CardLayout cards = new CardLayout();
    private final JPanel stack = new JPanel(cards);
    private final TournamentTableModel model = new TournamentTableModel();
    private final JTable table = new JTable(model);
    private final JLabel emptyLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JToggleButton[] filterButtons = new JToggleButton[FILTERS.length];
    private SearchBox searchBox;
    private Tournament.Status filter = Tournament.Status.ONGOING;
    private Component viewCard;
    private Component teamCard;
    private Consumer<Team> onSupportTeam = t -> { };

    public FanTournamentPanel(Fan fan) {
        this.fan = fan;
        setLayout(new BorderLayout());
        setBackground(Theme.CREAM);
        stack.setOpaque(false);
        stack.add(buildList(), LIST);
        add(stack, BorderLayout.CENTER);
    }

    /** Called by the frame every time the section is opened. */
    public void refresh() {
        showList();
    }

    // ------------------------------------------------------------ list screen

    private JPanel buildList() {
        JPanel p = new JPanel(new BorderLayout(0, 22));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(25, 40, 40, 40));

        // title row
        JLabel title = new JLabel("TOURNAMENT DETAILS");
        title.setFont(Theme.TITLE);
        title.setForeground(Color.BLACK);
        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.add(title, BorderLayout.WEST);
        titleRow.add(new ProfileBadge(fan.getUsername()), BorderLayout.EAST);

        // filter + search row
        JPanel toolRow = new JPanel(new BorderLayout());
        toolRow.setOpaque(false);
        toolRow.add(buildFilterBar(), BorderLayout.WEST);
        searchBox = new SearchBox("Search tournament...", this::reload);
        searchBox.setPreferredSize(new Dimension(220, 36));
        JPanel searchWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        searchWrap.setOpaque(false);
        searchWrap.add(searchBox);
        toolRow.add(searchWrap, BorderLayout.EAST);

        JPanel top = new JPanel(new BorderLayout(0, 26));
        top.setOpaque(false);
        top.add(titleRow, BorderLayout.NORTH);
        top.add(toolRow, BorderLayout.SOUTH);
        p.add(top, BorderLayout.NORTH);

        // table
        FanTournamentUI.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(200);
        table.getColumnModel().getColumn(5).setCellRenderer(new FanTournamentUI.StatusRenderer());
        table.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        table.setToolTipText("Click a tournament to view its details");
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0) openTournament(model.get(row));
            }
        });

        emptyLabel.setFont(Theme.BASE);
        emptyLabel.setForeground(Theme.TEXT_MUTED);

        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);
        center.add(FanTournamentUI.tableCard(table), BorderLayout.CENTER);
        center.add(emptyLabel, BorderLayout.SOUTH);
        p.add(center, BorderLayout.CENTER);
        return p;
    }

    /** Rounded grey bar with Ongoing / Upcoming / Completed; the selected one is pink. */
    private JComponent buildFilterBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(FanTournamentUI.PANEL_GRAY);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
            }
        };
        bar.setOpaque(false);
        bar.setBorder(new EmptyBorder(3, 3, 3, 3));

        ButtonGroup group = new ButtonGroup();
        for (int i = 0; i < FILTERS.length; i++) {
            Tournament.Status status = FILTERS[i];
            JToggleButton b = new FilterButton(status.getLabel());
            b.setSelected(status == filter);
            b.addActionListener(e -> {
                filter = status;
                reload();
            });
            group.add(b);
            filterButtons[i] = b;
            bar.add(b);
        }
        return bar;
    }

    private void reload() {
        List<Tournament> rows = new ArrayList<>();
        try {
            SinglyLinkedList all = service.getAll(searchBox == null ? "" : searchBox.getText());
            for (int i = 0; i < all.size(); i++) {
                Tournament t = (Tournament) all.get(i);
                if (t.getStatus() == filter) rows.add(t);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Could not load tournaments: " + ex.getMessage(),
                    "Database error", JOptionPane.ERROR_MESSAGE);
        }
        model.setRows(rows);
        emptyLabel.setText(rows.isEmpty()
                ? "No " + filter.getLabel().toLowerCase() + " tournaments right now." : " ");
    }

    // ------------------------------------------------------------- navigation

    /** Called when the fan presses "Support Team" on a team's details screen. */
    public void setOnSupportTeam(Consumer<Team> onSupportTeam) {
        this.onSupportTeam = onSupportTeam;
    }

    public void open(Tournament t) {
        openTournament(t);
    }

    private void showList() {
        removeTeamCard();
        if (viewCard != null) {
            stack.remove(viewCard);
            viewCard = null;
        }
        reload();
        cards.show(stack, LIST);
    }

    private void openTournament(Tournament t) {
        removeTeamCard();
        if (viewCard != null) stack.remove(viewCard);
        viewCard = new FanTournamentViewPanel(fan, t, this::showList, this::openTeam);
        stack.add(viewCard, VIEW);
        cards.show(stack, VIEW);
    }

    /** Team details; the back arrow returns to the tournament the team was opened from. */
    private void openTeam(Team team) {
        removeTeamCard();
        teamCard = new FanTeamDetailsPanel(fan, team, this::closeTeam, onSupportTeam);
        stack.add(teamCard, TEAM);
        cards.show(stack, TEAM);
    }

    private void closeTeam() {
        removeTeamCard();
        if (viewCard != null) cards.show(stack, VIEW);
        else showList();
    }

    private void removeTeamCard() {
        if (teamCard != null) {
            stack.remove(teamCard);
            teamCard = null;
        }
    }

    // ------------------------------------------------------------------ table

    private static class TournamentTableModel extends AbstractTableModel {
        private static final String[] COLUMNS =
                {"Tournament Name", "Game", "<html><center>Maximum<br>Teams</center></html>", "Time", "Date", "Status"};
        private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("hh:mm a");
        private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, yyyy");
        private List<Tournament> rows = new ArrayList<>();

        void setRows(List<Tournament> rows) {
            this.rows = rows;
            fireTableDataChanged();
        }

        Tournament get(int row) { return rows.get(row); }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLUMNS.length; }
        @Override public String getColumnName(int c) { return COLUMNS[c]; }
        @Override public boolean isCellEditable(int r, int c) { return false; }

        @Override public Object getValueAt(int r, int c) {
            Tournament t = rows.get(r);
            LocalDateTime start = t.getStartDateTime();
            switch (c) {
                case 0: return t.getTournamentName();
                case 1: return t.getGameName();
                case 2: return t.getMaxTeams();
                case 3: return start == null ? "-" : start.format(TIME);
                case 4: return t.getDateRangeText();
                default: return t.getStatus().getLabel();
            }
        }
    }

    /** One segment of the filter bar. */
    private static class FilterButton extends JToggleButton {
        FilterButton(String text) {
            super(text);
            setFont(new Font("Segoe UI", Font.PLAIN, 13));
            setForeground(Color.BLACK);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMargin(new Insets(0, 0, 0, 0));
            setPreferredSize(new Dimension(104, 30));
        }

        @Override protected void paintComponent(Graphics g) {
            if (isSelected()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(FanTournamentUI.PINK);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}