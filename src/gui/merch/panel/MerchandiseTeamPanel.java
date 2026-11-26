package gui.merch.panel;

import dsa.SinglyLinkedList;
import gui.Theme;
import gui.merch.ProductCard;
import gui.merch.ProfileBadge;
import gui.merch.WrapGridLayout;
import model.Team;
import model.merch.Merchandise;
import service.merch.MerchandiseService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;
import java.util.function.Consumer;

/** Admin: all products of one team, each with Edit and Delete. */
public class MerchandiseTeamPanel extends JPanel {

    private final MerchandiseService service;
    private final Team team;
    private final Consumer<Merchandise> onEdit;
    private final Runnable onEmpty;
    private final JPanel grid = new JPanel(new WrapGridLayout(240, 345, 18));

    public MerchandiseTeamPanel(MerchandiseService service, Team team, Runnable onBack,
                                Consumer<Merchandise> onEdit, Runnable onEmpty) {
        this.service = service;
        this.team = team;
        this.onEdit = onEdit;
        this.onEmpty = onEmpty;

        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(25, 25, 25, 25));

        JButton back = new Theme.Btn("< Back", Theme.MAROON_LIGHT, Theme.INK);
        back.setMargin(new Insets(0, 0, 0, 0));
        back.setPreferredSize(new Dimension(90, 38));
        back.addActionListener(e -> onBack.run());

        JLabel title = new JLabel(team.getTeamName().toUpperCase() + " MERCHANDISE");
        title.setFont(Theme.TITLE);
        title.setForeground(Color.BLACK);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        left.setOpaque(false);
        left.add(back);
        left.add(title);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(left, BorderLayout.WEST);
        top.add(new ProfileBadge("Admin"), BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        grid.setOpaque(false);
        add(WrapGridLayout.scroll(grid), BorderLayout.CENTER);
        reload();
    }

    private void reload() {
        grid.removeAll();
        try {
            SinglyLinkedList products = service.getByTeam(team.getTeamID());
            for (int i = 0; i < products.size(); i++) {
                grid.add(buildCard((Merchandise) products.get(i)));
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Could not load products: " + ex.getMessage(),
                    "Database error", JOptionPane.ERROR_MESSAGE);
        }
        grid.revalidate();
        grid.repaint();
    }

    private JComponent buildCard(Merchandise m) {
        JButton edit = new Theme.Btn("Edit", Theme.MAROON_LIGHT, Theme.INK);
        JButton delete = new Theme.Btn("Delete", Theme.MAROON, Theme.INK);
        edit.addActionListener(e -> onEdit.accept(m));
        delete.addActionListener(e -> delete(m));
        JPanel actions = new JPanel(new GridLayout(1, 2, 8, 0));
        actions.setOpaque(false);
        actions.add(edit);
        actions.add(delete);
        return new ProductCard(m, actions);
    }

    private void delete(Merchandise m) {
        int choice = JOptionPane.showConfirmDialog(this, "Delete \"" + m.getName() + "\"? This cannot be undone.",
                "Delete product", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;
        try {
            String error = service.delete(m);
            if (error != null) {
                JOptionPane.showMessageDialog(this, error, "Delete product", JOptionPane.WARNING_MESSAGE);
            }
            if (grid.getComponentCount() <= 1 || remainingProducts() == 0) {
                onEmpty.run();   // the team has no products left
            } else {
                reload();
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Could not delete the product: " + ex.getMessage(),
                    "Database error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private int remainingProducts() throws SQLException {
        return service.getByTeam(team.getTeamID()).size();
    }
}
