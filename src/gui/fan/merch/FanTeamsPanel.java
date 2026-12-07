package gui.fan.merch;

import dsa.SinglyLinkedList;
import gui.Theme;
import gui.merch.*;
import model.merch.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;

/** Fan screen 1: pick a team. Only teams that actually sell something are shown. */
class FanTeamsPanel extends JPanel {

    private final FanMerchandisePanel controller;
    private final SearchBox searchBox = new SearchBox("Search team...", this::reload);
    private final JPanel grid = new JPanel(new WrapGridLayout(200, 200, 22));
    private final JLabel emptyLabel = new JLabel("No team has merchandise yet.", SwingConstants.CENTER);

    FanTeamsPanel(FanMerchandisePanel controller) {
        this.controller = controller;
        setLayout(new BorderLayout());
        setOpaque(false);

        JPanel page = FanMerchandisePanel.page();
        page.add(buildNorth(), BorderLayout.NORTH);

        grid.setOpaque(false);
        emptyLabel.setFont(Theme.BASE);
        emptyLabel.setForeground(Theme.TEXT_MUTED);
        emptyLabel.setBorder(new EmptyBorder(40, 0, 0, 0));
        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.add(WrapGridLayout.scroll(grid), BorderLayout.CENTER);
        center.add(emptyLabel, BorderLayout.SOUTH);
        page.add(center, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);
        reload();
    }

    private JPanel buildNorth() {
        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));

        JPanel header = controller.createTopBar("MERCHANDISE", null);
        Banner banner = new Banner("SUPPORT YOUR FAVORITE TEAM!", "OFFICIAL MERCHANDISE");

        // "SELECT A TEAM" ............ [search] [cart]
        JLabel select = new JLabel("SELECT A TEAM");
        select.setFont(new Font("Segoe UI", Font.BOLD, 15));
        select.setForeground(Color.BLACK);
        searchBox.setPreferredSize(new Dimension(200, 34));
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);
        right.add(searchBox);
        right.add(controller.createCartIcon());
        JPanel tools = new JPanel(new BorderLayout());
        tools.setOpaque(false);
        tools.add(select, BorderLayout.WEST);
        tools.add(right, BorderLayout.EAST);
        tools.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        header.setAlignmentX(LEFT_ALIGNMENT);
        banner.setAlignmentX(LEFT_ALIGNMENT);
        tools.setAlignmentX(LEFT_ALIGNMENT);
        north.add(header);
        north.add(Box.createVerticalStrut(22));
        north.add(banner);
        north.add(Box.createVerticalStrut(22));
        north.add(tools);
        north.add(Box.createVerticalStrut(6));
        return north;
    }

    private void reload() {
        grid.removeAll();
        try {
            SinglyLinkedList teams = controller.getMerchandiseService().getTeamsWithMerchandise(searchBox.getText());
            for (int i = 0; i < teams.size(); i++) {
                TeamSummary summary = (TeamSummary) teams.get(i);
                grid.add(new TeamCard(summary, "View product", () -> controller.showProducts(summary.getTeam())));
            }
            emptyLabel.setVisible(teams.isEmpty());
        } catch (SQLException ex) {
            controller.dbError("Could not load teams", ex);
        }
        grid.revalidate();
        grid.repaint();
    }
}