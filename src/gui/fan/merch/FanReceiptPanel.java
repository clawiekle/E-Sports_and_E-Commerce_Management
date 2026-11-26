package gui.fan.merch;

import gui.merch.*;
import gui.Theme;
import model.merch.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Fan screen 6: receipt with order number, date, time, items and totals. */
class FanReceiptPanel extends JPanel {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm:ss a", Locale.US);

    FanReceiptPanel(FanMerchandisePanel controller, Order order) {
        setLayout(new BorderLayout());
        setOpaque(false);

        JPanel page = FanMerchandisePanel.page();
        page.add(controller.createHeader("ORDER PLACED", null), BorderLayout.NORTH);

        Theme.Card card = new Theme.Card(Theme.CARD_GRAY, 20);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(24, 32, 24, 32));

        JLabel thanks = new JLabel("Thank you for your order!");
        thanks.setFont(new Font("Segoe UI", Font.BOLD, 22));
        thanks.setForeground(Theme.MAROON);
        thanks.setAlignmentX(LEFT_ALIGNMENT);
        card.add(thanks);
        card.add(Box.createVerticalStrut(14));

        card.add(row("Order No.", order.getOrderNo(), true));
        card.add(row("Date", order.getCreatedAt().format(DATE), false));
        card.add(row("Time", order.getCreatedAt().format(TIME), false));
        card.add(row("Payment", order.getPaymentMethod(), false));
        card.add(row("Deliver to", order.getFullName() + ", " + order.getPhone(), false));
        card.add(row("Address", order.getAddress() + ", " + order.getCity() + ", " + order.getProvince(), false));
        card.add(Box.createVerticalStrut(8));
        card.add(separator());
        card.add(Box.createVerticalStrut(8));

        for (int i = 0; i < order.getItems().size(); i++) {
            OrderItem item = (OrderItem) order.getItems().get(i);
            card.add(row(item.getQuantity() + " x " + item.getMerchName(), Money.format(item.getLineTotal()), false));
        }
        card.add(Box.createVerticalStrut(8));
        card.add(separator());
        card.add(Box.createVerticalStrut(8));
        card.add(row("Subtotal", Money.format(order.getSubtotal()), false));
        card.add(row("Delivery fee", Money.format(order.getShippingFee()), false));
        card.add(row("Total (pay on delivery)", Money.format(order.getTotal()), true));

        JButton done = new Theme.Btn("Back to Dashboard", Theme.MAROON, Theme.INK);
        done.setPreferredSize(new Dimension(190, 42));
        done.addActionListener(e -> controller.showTeams());
        JPanel doneRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        doneRow.setOpaque(false);
        doneRow.setAlignmentX(LEFT_ALIGNMENT);
        doneRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        doneRow.add(done);
        card.add(Box.createVerticalStrut(18));
        card.add(doneRow);

        JScrollPane scroll = new JScrollPane(card, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        page.add(scroll, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);
    }

    private JComponent row(String left, String right, boolean bold) {
        JLabel l = new JLabel(left);
        JLabel r = new JLabel("<html><div style='text-align:right'>" + escape(right) + "</div></html>", SwingConstants.RIGHT);
        Font f = bold ? Theme.BOLD : Theme.BASE;
        l.setFont(f);
        r.setFont(f);
        if (!bold) l.setForeground(Theme.TEXT_MUTED);
        JPanel p = new JPanel(new BorderLayout(16, 0));
        p.setOpaque(false);
        p.add(l, BorderLayout.WEST);
        p.add(r, BorderLayout.EAST);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setBorder(new EmptyBorder(3, 0, 3, 0));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        return p;
    }

    private JComponent separator() {
        JSeparator s = new JSeparator();
        s.setForeground(Theme.LINE_GRAY);
        s.setAlignmentX(LEFT_ALIGNMENT);
        s.setMaximumSize(new Dimension(Integer.MAX_VALUE, 2));
        return s;
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
