package gui.fan.merch;

import dsa.SinglyLinkedList;
import gui.Theme;
import gui.merch.*;
import model.Team;
import model.merch.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Fan screen 2: the products of the chosen team.
 * Back arrow, "<TEAM> OFFICIAL MERCHANDISE" banner, category filter chips, cart icon, product cards.
 */
class FanProductsPanel extends JPanel {

    private final FanMerchandisePanel controller;
    private final Team team;
    private final List<Merchandise> products = new ArrayList<>();
    private final JPanel grid = new JPanel(new WrapGridLayout(190, 290, 22));
    private final JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JLabel emptyLabel = new JLabel(" ", SwingConstants.CENTER);
    private String category = null;   // null = All

    FanProductsPanel(FanMerchandisePanel controller, Team team) {
        this.controller = controller;
        this.team = team;
        setLayout(new BorderLayout());
        setOpaque(false);

        try {
            SinglyLinkedList list = controller.getMerchandiseService().getByTeam(team.getTeamID());
            for (int i = 0; i < list.size(); i++) products.add((Merchandise) list.get(i));
        } catch (SQLException ex) {
            controller.dbError("Could not load products", ex);
        }

        JPanel page = FanMerchandisePanel.page();
        page.add(buildNorth(), BorderLayout.NORTH);

        grid.setOpaque(false);
        emptyLabel.setFont(Theme.BASE);
        emptyLabel.setForeground(Theme.TEXT_MUTED);
        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.add(WrapGridLayout.scroll(grid), BorderLayout.CENTER);
        center.add(emptyLabel, BorderLayout.NORTH);
        page.add(center, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);

        rebuildChips();
        reloadGrid();
    }

    private JPanel buildNorth() {
        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));

        JPanel header = controller.createTopBar(null, controller::showTeams);
        String name = team.getTeamName().toUpperCase();
        Banner banner = new Banner(name + " OFFICIAL MERCHANDISE", "SUPPORT TEAM " + name + ". WEAR THE PRIDE.");

        // [filter icon] [All] [Apparel] ...                [cart]
        chips.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        left.add(new FilterIcon());
        left.add(chips);
        JPanel tools = new JPanel(new BorderLayout());
        tools.setOpaque(false);
        tools.add(left, BorderLayout.WEST);
        tools.add(controller.createCartIcon(), BorderLayout.EAST);
        tools.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        header.setAlignmentX(LEFT_ALIGNMENT);
        banner.setAlignmentX(LEFT_ALIGNMENT);
        tools.setAlignmentX(LEFT_ALIGNMENT);
        north.add(header);
        north.add(Box.createVerticalStrut(16));
        north.add(banner);
        north.add(Box.createVerticalStrut(22));
        north.add(tools);
        north.add(Box.createVerticalStrut(6));
        return north;
    }

    /** "All" plus every category this team sells. */
    private void rebuildChips() {
        chips.removeAll();
        List<String> names = new ArrayList<>();
        for (Merchandise m : products) {
            String c = m.getCategoryName();
            if (c != null && !names.contains(c)) names.add(c);
        }
        chips.add(chip("All", null));
        for (String c : names) chips.add(chip(c, c));
        chips.revalidate();
        chips.repaint();
    }

    private JComponent chip(String text, String value) {
        boolean active = value == null ? category == null : value.equals(category);
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(active ? Theme.MAROON : new Color(0xE2, 0xE1, 0xDD));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g2.setColor(active ? Theme.INK : Color.BLACK);
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                        (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        b.setFont(new Font("Segoe UI", Font.BOLD, 11));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(Math.max(54, b.getFontMetrics(b.getFont()).stringWidth(text) + 28), 26));
        b.addActionListener(e -> {
            category = value;
            rebuildChips();
            reloadGrid();
        });
        return b;
    }

    private void reloadGrid() {
        grid.removeAll();
        int shown = 0;
        for (Merchandise m : products) {
            if (category != null && !category.equals(m.getCategoryName())) continue;
            grid.add(buildCard(m));
            shown++;
        }
        emptyLabel.setText(products.isEmpty() ? "This team has no products yet."
                : shown == 0 ? "No products in this category." : " ");
        emptyLabel.setVisible(shown == 0);
        grid.revalidate();
        grid.repaint();
    }

    private JComponent buildCard(Merchandise m) {
        JButton add = TeamCard.smallButton("Add To Cart");
        add.setPreferredSize(new Dimension(10, 24));
        add.setEnabled(m.getStock() > 0);
        add.addActionListener(e -> addToCart(m));
        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        actions.add(add, BorderLayout.CENTER);

        ProductCard card = new ProductCard(m, actions);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.setToolTipText("Click to see the details");
        card.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { controller.showDetail(m, team); }
        });
        return card;
    }

    private void addToCart(Merchandise m) {
        String error = controller.getCart().add(m, 1);
        if (error != null) {
            controller.warn(error);
            return;
        }
        controller.updateCartButton();
        SuccessDialog.show(this, "Added to Cart", "1 x " + m.getName() + " added to your cart.");
    }

    /** Slider-style filter icon in front of the category chips. */
    private static class FilterIcon extends JComponent {
        FilterIcon() { setPreferredSize(new Dimension(24, 24)); }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0x44, 0x44, 0x44));
            g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int[] ys = {6, 12, 18};
            int[] knobs = {15, 8, 13};
            for (int i = 0; i < 3; i++) {
                g2.drawLine(3, ys[i], 21, ys[i]);
                g2.setColor(Theme.CREAM);
                g2.fillOval(knobs[i] - 3, ys[i] - 3, 6, 6);
                g2.setColor(new Color(0x44, 0x44, 0x44));
                g2.drawOval(knobs[i] - 3, ys[i] - 3, 6, 6);
            }
            g2.dispose();
        }
    }
}