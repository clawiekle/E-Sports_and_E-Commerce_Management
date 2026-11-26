package gui.fan.merch;

import dsa.SinglyLinkedList;
import gui.merch.*;
import gui.Theme;
import model.merch.*;
import model.Team;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;

/** Fan screen 2: the products of the chosen team. */
class FanProductsPanel extends JPanel {

    FanProductsPanel(FanMerchandisePanel controller, Team team) {
        setLayout(new BorderLayout());
        setOpaque(false);
        JPanel page = FanMerchandisePanel.page();
        page.add(controller.createHeader(team.getTeamName().toUpperCase() + " MERCHANDISE", controller::showTeams),
                BorderLayout.NORTH);

        JPanel grid = new JPanel(new WrapGridLayout(240, 345, 18));
        grid.setOpaque(false);
        try {
            SinglyLinkedList products = controller.getMerchandiseService().getByTeam(team.getTeamID());
            for (int i = 0; i < products.size(); i++) {
                Merchandise m = (Merchandise) products.get(i);
                JButton view = new Theme.Btn("View product", Theme.MAROON, Theme.INK);
                view.addActionListener(e -> controller.showDetail(m, team));
                JPanel actions = new JPanel(new BorderLayout());
                actions.setOpaque(false);
                actions.add(view, BorderLayout.CENTER);
                grid.add(new ProductCard(m, actions));
            }
            if (products.isEmpty()) {
                JLabel empty = new JLabel("This team has no products yet.", SwingConstants.CENTER);
                empty.setFont(Theme.BASE);
                empty.setForeground(Theme.TEXT_MUTED);
                page.add(empty, BorderLayout.CENTER);
            } else {
                page.add(WrapGridLayout.scroll(grid), BorderLayout.CENTER);
            }
        } catch (SQLException ex) {
            controller.dbError("Could not load products", ex);
        }
        add(page, BorderLayout.CENTER);
    }
}
