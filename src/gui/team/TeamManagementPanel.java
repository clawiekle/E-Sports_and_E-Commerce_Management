package gui.team;

import database.TeamManagementDAO;
import gui.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.JTableHeader;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;
import java.util.List;

/** Main Team Management dashboard. Coordinates the list and add/edit form screens. */
public class TeamManagementPanel extends JPanel {
    private static final Color GRAY = new Color(0xE2, 0xE1, 0xDD);
    private static final Color GRID = new Color(0xD0, 0xCF, 0xCB);

    private final TeamManagementDAO dao;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final TeamSearchField searchField = new TeamSearchField("Search team...");
    private final TeamTableModel tableModel = new TeamTableModel();
    private final TeamMessageTable teamTable = new TeamMessageTable(tableModel);

    public TeamManagementPanel() {
        setLayout(new BorderLayout());
        setBackground(Theme.CREAM);

        TeamManagementDAO loadedDao;
        try {
            loadedDao = new TeamManagementDAO();
        } catch (SQLException ex) {
            loadedDao = null;
            showError("Could not prepare team tables: " + ex.getMessage());
        }
        dao = loadedDao;

        cards.setOpaque(false);
        cards.add(buildDashboard(), "LIST");
        add(cards, BorderLayout.CENTER);
        loadTeams();
    }

    public void refresh() {
        showDashboard();
    }

    private JPanel buildDashboard() {
        JPanel panel = new JPanel(new BorderLayout(0, 18));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(25, 25, 25, 25));

        JLabel title = new JLabel("TEAM MANAGEMENT");
        title.setFont(Theme.TITLE);
        title.setForeground(Color.BLACK);

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.add(title, BorderLayout.WEST);
        titleRow.add(new TeamAdminBadge(), BorderLayout.EAST);

        JButton createButton = new Theme.Btn("+ Create Team", Theme.MAROON, Theme.INK);
        createButton.addActionListener(e -> openForm(null));

        searchField.setPreferredSize(new Dimension(230, 38));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { loadTeams(); }
            @Override public void removeUpdate(DocumentEvent e) { loadTeams(); }
            @Override public void changedUpdate(DocumentEvent e) { loadTeams(); }
        });

        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        tools.setOpaque(false);
        tools.add(createButton);
        tools.add(searchField);

        JPanel north = new JPanel(new BorderLayout(0, 18));
        north.setOpaque(false);
        north.add(titleRow, BorderLayout.NORTH);
        north.add(tools, BorderLayout.SOUTH);
        panel.add(north, BorderLayout.NORTH);

        configureTable();
        JScrollPane scrollPane = new JScrollPane(teamTable);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);

        JViewport headerViewport = new JViewport();
        headerViewport.setOpaque(false);
        headerViewport.setView(teamTable.getTableHeader());
        scrollPane.setColumnHeader(headerViewport);

        Theme.Card tableCard = new Theme.Card(GRAY, 18);
        tableCard.setLayout(new BorderLayout());
        tableCard.setBorder(new EmptyBorder(4, 4, 4, 4));
        tableCard.add(scrollPane, BorderLayout.CENTER);
        panel.add(tableCard, BorderLayout.CENTER);
        return panel;
    }

    private void configureTable() {
        teamTable.setEmptyText("No team has been created.");
        teamTable.setOpaque(false);
        teamTable.setRowHeight(42);
        teamTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        teamTable.setForeground(Color.BLACK);
        teamTable.setGridColor(GRID);
        teamTable.setShowVerticalLines(true);
        teamTable.setShowHorizontalLines(false);
        teamTable.setIntercellSpacing(new Dimension(1, 0));
        teamTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        teamTable.setFillsViewportHeight(true);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean selected, boolean focus, int row, int column) {
                super.getTableCellRendererComponent(table, value, selected, false, row, column);
                setOpaque(selected);
                setBackground(new Color(0xCE, 0xCD, 0xC8));
                setForeground(Color.BLACK);
                setHorizontalAlignment(SwingConstants.CENTER);
                setBorder(new EmptyBorder(0, 7, 0, 7));
                return this;
            }
        };
        teamTable.setDefaultRenderer(Object.class, centerRenderer);
        teamTable.setDefaultRenderer(Integer.class, centerRenderer);

        JTableHeader header = teamTable.getTableHeader();
        header.setPreferredSize(new Dimension(0, 46));
        header.setReorderingAllowed(false);
        header.setOpaque(false);
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean selected, boolean focus, int row, int column) {
                super.getTableCellRendererComponent(table, value, false, false, row, column);
                setOpaque(true);                                  // maroon header bar, cream text
                setBackground(Theme.MAROON);
                setFont(new Font("Segoe UI", Font.BOLD, 13));
                setForeground(Theme.INK);
                setHorizontalAlignment(SwingConstants.CENTER);
                setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.MAROON_LIGHT));
                return this;
            }
        });

        int[] widths = {105, 170, 150, 130, 105, 110};
        for (int i = 0; i < widths.length; i++) {
            teamTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        teamTable.getColumnModel().getColumn(4).setCellRenderer(new TeamStatusRenderer());
        teamTable.getColumnModel().getColumn(5).setCellRenderer(new TeamActionsRenderer());

        teamTable.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent event) {
                int row = teamTable.rowAtPoint(event.getPoint());
                int column = teamTable.columnAtPoint(event.getPoint());
                if (row < 0) return;
                TeamManagementDAO.TeamData team = tableModel.getTeamAt(teamTable.convertRowIndexToModel(row));
                if (column == 5) {
                    Rectangle cell = teamTable.getCellRect(row, column, false);
                    if (event.getX() < cell.x + cell.width / 2) confirmEdit(team);
                    else confirmDelete(team);
                }
            }
        });
        teamTable.addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent event) {
                teamTable.setCursor(teamTable.columnAtPoint(event.getPoint()) == 5
                        ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                        : Cursor.getDefaultCursor());
            }
        });
    }

    private void loadTeams() {
        if (dao == null) return;
        try {
            List<TeamManagementDAO.TeamData> teams = dao.getAll(searchField.getText());
            tableModel.setRows(teams);
        } catch (SQLException ex) {
            showError("Could not load teams: " + ex.getMessage());
        }
    }

    private void showDashboard() {
        cardLayout.show(cards, "LIST");
        loadTeams();
    }

    private void openForm(TeamManagementDAO.TeamData existing) {
        TeamFormPanel form = new TeamFormPanel(dao, existing,
                this::showDashboard,
                teamId -> showDashboard(),
                this::showError);
        cards.add(form, "FORM");
        cardLayout.show(cards, "FORM");
    }

    private void confirmEdit(TeamManagementDAO.TeamData team) {
        gui.ConfirmCard.show(this, "Edit Team?", "Do you want to edit \"" + team.name + "\"?", "Edit", () -> {
            try {
                openForm(dao.getById(team.id));
            } catch (SQLException ex) {
                showError(ex.getMessage());
            }
        });
    }

    private void confirmDelete(TeamManagementDAO.TeamData team) {
        TeamManagementDAO.TeamLinks links;
        try {
            links = dao.getLinks(team.id);
        } catch (SQLException ex) {
            showError(ex.getMessage());
            return;
        }
        String message;
        if (links.any()) {
            // only list what this team is actually connected to
            StringBuilder sb = new StringBuilder("Delete \"" + team.name + "\"?\n\nThis will also:");
            if (links.tournaments > 0) sb.append("\n\u2022 Remove it from ").append(links.tournaments)
                    .append(links.tournaments == 1 ? " tournament." : " tournaments.");
            if (links.matches > 0) sb.append("\n\u2022 Delete ").append(links.matches)
                    .append(links.matches == 1 ? " match it played in." : " matches it played in.");
            if (links.products > 0) sb.append("\n\u2022 Delete its ").append(links.products)
                    .append(links.products == 1 ? " merchandise product" : " merchandise products")
                    .append(" (past orders keep their receipts).");
            sb.append("\n\u2022 Delete its team information and players.");
            sb.append("\n\nThis cannot be undone. To keep its records, set the team to Inactive instead.");
            message = sb.toString();
        } else {
            message = "Delete \"" + team.name + "\"?\nThis cannot be undone.";
        }
        gui.ConfirmCard.show(this, "Delete Team?", message, "Delete", () -> {
            try {
                dao.delete(team.id);
                loadTeams();
            } catch (SQLException ex) {
                showError("Could not delete this team.\n\n" + ex.getMessage());
            }
        });
    }

    private void showError(String message) {
        gui.CenterNotice.show(this, message);   // same centred warning box as the other forms
    }
}