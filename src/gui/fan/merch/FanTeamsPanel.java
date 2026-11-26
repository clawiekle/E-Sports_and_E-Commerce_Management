package gui.fan.merch;

import dsa.SinglyLinkedList;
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
    private final JPanel grid = new JPanel(new WrapGridLayout(250, 245, 18));
    private final JLabel emptyLabel = new JLabel("No team has merchandise yet.", SwingConstants.CENTER);

    FanTeamsPanel(FanMerchandisePanel controller) {
        this.controller = controller;
        setLayout(new BorderLayout());
        setOpaque(false);

        JPanel page = FanMerchandisePanel.page();
        page.add(buildNorth(), BorderLayout.NORTH);

        grid.setOpaque(false);
        emptyLabel.setFont(gui.Theme.BASE);
        emptyLabel.setForeground(gui.Theme.TEXT_MUTED);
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
        JPanel header = controller.createHeader("MERCHANDISE", null);
        Banner banner = new Banner("Select a Team", "Choose your favourite team to see its official merchandise.");
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        tools.setOpaque(false);
        tools.add(searchBox);
        header.setAlignmentX(LEFT_ALIGNMENT);
        banner.setAlignmentX(LEFT_ALIGNMENT);
        tools.setAlignmentX(LEFT_ALIGNMENT);
        north.add(header);
        north.add(Box.createVerticalStrut(16));
        north.add(banner);
        north.add(Box.createVerticalStrut(12));
        north.add(tools);
        return north;
    }

    private void reload() {
        grid.removeAll();
        try {
            SinglyLinkedList teams = controller.getMerchandiseService().getTeamsWithMerchandise(searchBox.getText());
            for (int i = 0; i < teams.size(); i++) {
                TeamSummary summary = (TeamSummary) teams.get(i);
                grid.add(new TeamCard(summary, "View merchandise", () -> controller.showProducts(summary.getTeam())));
            }
            emptyLabel.setVisible(teams.isEmpty());
        } catch (SQLException ex) {
            controller.dbError("Could not load teams", ex);
        }
        grid.revalidate();
        grid.repaint();
    }
}
