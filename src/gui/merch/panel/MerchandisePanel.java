package gui.merch.panel;

import dsa.SinglyLinkedList;
import gui.*;
import gui.merch.*;
import model.Team;
import model.merch.Merchandise;
import model.merch.TeamSummary;
import protocol.merch.MerchandiseService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;

/**
 * Admin "Merchandise Management" section. Same pattern as TournamentPanel:
 * a LIST card (teams that sell products) and an OTHER card (team products or the form).
 */
public class MerchandisePanel extends JPanel {

    private static final String LIST = "LIST";
    private static final String OTHER = "OTHER"; // the team page or form currently shown

    private final MerchandiseService service;
    private final SearchBox searchBox = new SearchBox("Search team...", this::reloadTeams);
    private final JPanel teamGrid = new JPanel(new WrapGridLayout(200, 200, 22));
    private final JLabel emptyLabel = new JLabel("No merchandise has been added yet.", SwingConstants.CENTER);

    private final CardLayout cards = new CardLayout();
    private final JPanel stack = new JPanel(cards);
    private Component otherCard;

    public MerchandisePanel() {
        this(new MerchandiseService());
    }

    // the second constructor lets tests hand in a fake service
    public MerchandisePanel(MerchandiseService service) {
        this.service = service;
        setLayout(new BorderLayout());
        setBackground(Theme.CREAM);
        stack.setOpaque(false);
        stack.add(buildListCard(), LIST);
        add(stack, BorderLayout.CENTER);
    }

    /** Called every time the section is opened from the sidebar. */
    public void refresh() {
        showList();
    }

    // ------------------------------------------------------------- list screen

    private JPanel buildListCard() {
        JPanel card = new JPanel(new BorderLayout(0, 16));
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(25, 25, 25, 25));

        JLabel title = new JLabel("MERCHANDISE MANAGEMENT");
        title.setFont(Theme.TITLE);
        title.setForeground(Color.BLACK);
        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.add(title, BorderLayout.WEST);
        titleRow.add(new ProfileBadge("Admin"), BorderLayout.EAST);

        JButton addBtn = new Theme.Btn("+ Add Product", Theme.MAROON, Theme.INK);
        addBtn.addActionListener(e -> showForm(null));
        JPanel tools = new JPanel(new BorderLayout());
        tools.setOpaque(false);
        tools.add(searchBox, BorderLayout.WEST);
        tools.add(addBtn, BorderLayout.EAST);

        JLabel sectionLabel = new JLabel("Teams With Merchandise");
        sectionLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        sectionLabel.setForeground(Color.BLACK);

        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        titleRow.setAlignmentX(LEFT_ALIGNMENT);
        tools.setAlignmentX(LEFT_ALIGNMENT);
        sectionLabel.setAlignmentX(LEFT_ALIGNMENT);
        north.add(titleRow);
        north.add(Box.createVerticalStrut(16));
        north.add(tools);
        north.add(Box.createVerticalStrut(18));
        north.add(sectionLabel);
        north.add(Box.createVerticalStrut(8));
        card.add(north, BorderLayout.NORTH);

        teamGrid.setOpaque(false);
        emptyLabel.setFont(Theme.BASE);
        emptyLabel.setForeground(Theme.TEXT_MUTED);
        emptyLabel.setBorder(new EmptyBorder(40, 0, 0, 0));
        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.add(WrapGridLayout.scroll(teamGrid), BorderLayout.CENTER);
        center.add(emptyLabel, BorderLayout.SOUTH);
        card.add(center, BorderLayout.CENTER);
        return card;
    }

    private void reloadTeams() {
        teamGrid.removeAll();
        try {
            SinglyLinkedList teams = service.getTeamsWithMerchandise(searchBox.getText());
            for (int i = 0; i < teams.size(); i++) {
                TeamSummary summary = (TeamSummary) teams.get(i);
                teamGrid.add(new TeamCard(summary, "View product", () -> showTeam(summary.getTeam())));
            }
            emptyLabel.setVisible(teams.isEmpty());
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Could not load merchandise: " + ex.getMessage(),
                    "Database error", JOptionPane.ERROR_MESSAGE);
        }
        teamGrid.revalidate();
        teamGrid.repaint();
    }

    // -------------------------------------------------------------- navigation

    private void showList() {
        reloadTeams();
        cards.show(stack, LIST);
        dropOtherCard();
    }

    private void showTeam(Team team) {
        // when the last product of the team is deleted there is nothing left to show -> back to the list
        setOtherCard(new MerchandiseTeamPanel(service, team, this::showList,
                product -> showForm(product, team),   // edit icon
                () -> addProduct(team),                // "+ Add Product" on the team screen
                this::showList));
    }

    /** New products can only be added to Active teams. */
    private void addProduct(Team team) {
        try {
            database.TeamManagementDAO.TeamData data = new database.TeamManagementDAO().getById(team.getTeamID());
            if (data != null && "Inactive".equalsIgnoreCase(data.status)) {
                CenterNotice.show(this, "\"" + team.getTeamName() + "\" is Inactive. "
                        + "Set it to Active in Team Management to add new products.");
                return;
            }
        } catch (SQLException ignored) { }
        showForm(null, team);
    }

    private void showForm(Merchandise existing) {
        showForm(existing, null);
    }

    private void showForm(Merchandise existing, Team backTo) {
        setOtherCard(new MerchandiseFormPanel(service, existing,
                this::showTeam,                                            // saved -> that team's products
                () -> { if (backTo != null) showTeam(backTo); else showList(); }));
    }

    private void setOtherCard(Component card) {
        dropOtherCard();
        otherCard = card;
        stack.add(card, OTHER);
        cards.show(stack, OTHER);
    }

    private void dropOtherCard() {
        if (otherCard != null) {
            stack.remove(otherCard);
            otherCard = null;
        }
    }
}