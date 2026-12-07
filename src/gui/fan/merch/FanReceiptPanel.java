package gui.fan.merch;

import gui.Theme;
import gui.merch.Money;
import model.merch.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Fan checkout, step 3: "Order Placed!" confirmation with the order number, date and items ordered. */
class FanReceiptPanel extends JPanel {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US);

    FanReceiptPanel(FanMerchandisePanel controller, Order order) {
        setLayout(new BorderLayout());
        setOpaque(false);

        JPanel page = FanMerchandisePanel.page();
        page.add(controller.createTopBar(null, null), BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        content.add(centered(new CheckBadge()));
        content.add(Box.createVerticalStrut(8));
        JLabel title = new JLabel("Order Placed!");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(Color.BLACK);
        content.add(centered(title));
        JLabel thanks = new JLabel("Thank you for your purchase!");
        thanks.setFont(Theme.SMALL);
        thanks.setForeground(new Color(0x33, 0x33, 0x33));
        content.add(centered(thanks));
        content.add(Box.createVerticalStrut(14));
        content.add(buildCard(order));
        content.add(Box.createVerticalStrut(14));

        JButton home = new Theme.Btn("BACK TO HOME", Theme.MAROON, Theme.INK);
        home.setPreferredSize(new Dimension(150, 38));
        home.addActionListener(e -> controller.showTeams());
        JPanel homeRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        homeRow.setOpaque(false);
        homeRow.setAlignmentX(CENTER_ALIGNMENT);
        homeRow.setMaximumSize(new Dimension(620, 40));
        homeRow.add(home);
        content.add(homeRow);

        page.add(FanMerchandisePanel.topScroll(content), BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);
    }

    private JComponent buildCard(Order order) {
        Theme.Card card = OrderTable.card();
        card.setAlignmentX(CENTER_ALIGNMENT);
        card.setMaximumSize(new Dimension(620, Integer.MAX_VALUE));

        card.add(infoRow("Order No.", order.getOrderNo()));
        card.add(infoRow("Order Date", order.getCreatedAt().format(DATE)));
        card.add(Box.createVerticalStrut(12));

        JLabel items = new JLabel("Items Ordered");
        items.setFont(new Font("Segoe UI", Font.BOLD, 15));
        items.setForeground(Color.BLACK);
        items.setAlignmentX(LEFT_ALIGNMENT);
        card.add(items);
        card.add(Box.createVerticalStrut(8));

        List<OrderTable.Line> lines = new ArrayList<>();
        for (int i = 0; i < order.getItems().size(); i++) {
            lines.add(OrderTable.Line.of((OrderItem) order.getItems().get(i)));
        }
        JComponent table = OrderTable.build(lines);
        table.setAlignmentX(LEFT_ALIGNMENT);
        card.add(table);
        card.add(OrderTable.amountRow("Total", Money.format(order.getTotal()), true));
        return card;
    }

    private JComponent infoRow(String label, String value) {
        JLabel l = new JLabel(label);
        l.setFont(Theme.SMALL);
        l.setForeground(new Color(0x33, 0x33, 0x33));
        JLabel v = new JLabel(value);
        v.setFont(Theme.BOLD.deriveFont(12f));
        v.setForeground(Color.BLACK);
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.anchor = GridBagConstraints.WEST;
        g.gridx = 0; g.weightx = 0;
        l.setPreferredSize(new Dimension(110, 22));
        p.add(l, g);
        g.gridx = 1; g.weightx = 1;
        p.add(v, g);
        p.setBorder(new EmptyBorder(2, 12, 2, 12));
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        return p;
    }

    private static JComponent centered(JComponent c) {
        c.setAlignmentX(CENTER_ALIGNMENT);
        return c;
    }

    /** Maroon circle with a cream tick. */
    private static class CheckBadge extends JComponent {
        CheckBadge() {
            setPreferredSize(new Dimension(54, 54));
            setMaximumSize(new Dimension(54, 54));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.MAROON);
            g2.fillOval(2, 2, 50, 50);
            g2.setColor(Theme.INK);
            g2.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(16, 28, 24, 36);
            g2.drawLine(24, 36, 38, 19);
            g2.dispose();
        }
    }
}