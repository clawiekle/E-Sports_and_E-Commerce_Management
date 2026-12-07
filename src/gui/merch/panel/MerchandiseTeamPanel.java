package gui.merch.panel;

import dsa.SinglyLinkedList;
import gui.Theme;
import gui.merch.Banner;
import gui.merch.ProductCard;
import gui.merch.TeamCard;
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
    private final JPanel grid = new JPanel(new WrapGridLayout(190, 300, 22));

    public MerchandiseTeamPanel(MerchandiseService service, Team team, Runnable onBack,
                                Consumer<Merchandise> onEdit, Runnable onEmpty) {
        this.service = service;
        this.team = team;
        this.onEdit = onEdit;
        this.onEmpty = onEmpty;

        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(25, 25, 25, 25));

        JButton back = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? new Color(0xD0, 0xCF, 0xCB) : new Color(0xE2, 0xE1, 0xDD));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(new Color(0x55, 0x55, 0x55));
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int cx = getWidth() / 2, cy = getHeight() / 2;
                g2.drawLine(cx + 3, cy - 7, cx - 3, cy);
                g2.drawLine(cx - 3, cy, cx + 3, cy + 7);
                g2.dispose();
            }
        };
        back.setPreferredSize(new Dimension(40, 40));
        back.setContentAreaFilled(false);
        back.setBorderPainted(false);
        back.setFocusPainted(false);
        back.setRolloverEnabled(true);
        back.setToolTipText("Back");
        back.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        back.addActionListener(e -> onBack.run());

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        left.setOpaque(false);
        left.add(back);
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(left, BorderLayout.WEST);
        bar.add(new ProfileBadge("Admin"), BorderLayout.EAST);

        String name = team.getTeamName().toUpperCase();
        Banner banner = new Banner(name + " OFFICIAL MERCHANDISE", "SUPPORT TEAM " + name + ". WEAR THE PRIDE.");

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        bar.setAlignmentX(LEFT_ALIGNMENT);
        banner.setAlignmentX(LEFT_ALIGNMENT);
        top.add(bar);
        top.add(Box.createVerticalStrut(16));
        top.add(banner);
        top.add(Box.createVerticalStrut(8));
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
        JButton edit = TeamCard.smallButton("Edit");
        JButton delete = TeamCard.smallButton("Delete");
        edit.addActionListener(e -> onEdit.accept(m));
        delete.addActionListener(e -> delete(m));
        edit.setPreferredSize(new Dimension(10, 24));
        delete.setPreferredSize(new Dimension(10, 24));
        JPanel actions = new JPanel(new GridLayout(1, 2, 6, 0));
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