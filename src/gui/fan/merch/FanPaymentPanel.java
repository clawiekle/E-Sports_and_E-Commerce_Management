package gui.fan.merch;

import gui.Theme;
import gui.merch.Money;
import model.merch.*;
import protocol.merch.OrderResult;
import protocol.merch.OrderService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Fan checkout, step 2: payment method (cash on delivery), order summary and PLACE ORDER. */
class FanPaymentPanel extends JPanel {

    private final FanMerchandisePanel controller;
    private final ShippingInfo shipping;
    private final Cart cart;
    private boolean methodChosen;          // the fan must click a payment method before placing the order

    FanPaymentPanel(FanMerchandisePanel controller, ShippingInfo shipping) {
        this.controller = controller;
        this.shipping = shipping;
        this.cart = controller.getCart();
        setLayout(new BorderLayout());
        setOpaque(false);

        JPanel page = FanMerchandisePanel.page();
        // back goes to the shipping form with everything still filled in
        page.add(controller.createTopBar("CHECKOUT", () -> controller.showCheckout(shipping)), BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.add(buildPaymentCard());
        content.add(Box.createVerticalStrut(16));
        content.add(buildSummaryCard());
        page.add(FanMerchandisePanel.topScroll(content), BorderLayout.CENTER);

        JButton place = new Theme.Btn("PLACE ORDER", Theme.MAROON, Theme.INK);
        place.setPreferredSize(new Dimension(150, 38));
        place.addActionListener(e -> placeOrder());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        south.setOpaque(false);
        south.add(place);
        page.add(south, BorderLayout.SOUTH);
        add(page, BorderLayout.CENTER);
    }

    // ------------------------------------------------------------ payment method

    private JComponent buildPaymentCard() {
        Theme.Card card = OrderTable.card();
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.add(sectionTitle("Payment Method"));
        card.add(Box.createVerticalStrut(10));

        // clickable option: starts unselected, a click selects it (maroon outline + filled dot)
        JPanel option = new JPanel(new BorderLayout(12, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.FIELD_FILL);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                if (methodChosen) {
                    g2.setColor(Theme.MAROON);
                    g2.setStroke(new BasicStroke(2f));
                    g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 10, 10);
                }
                g2.dispose();
            }
        };
        option.setOpaque(false);
        option.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        option.setToolTipText("Click to choose Cash on Delivery");
        option.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                methodChosen = !methodChosen;
                option.repaint();
            }
        });
        option.setBorder(new EmptyBorder(12, 14, 12, 14));
        option.setAlignmentX(LEFT_ALIGNMENT);
        option.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        JComponent dot = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(methodChosen ? Theme.MAROON : new Color(0xB9, 0xB5, 0xAE));
                g2.setStroke(new BasicStroke(2f));
                g2.drawOval(1, 1, 16, 16);
                if (methodChosen) g2.fillOval(5, 5, 8, 8);
                g2.dispose();
            }
        };
        dot.setPreferredSize(new Dimension(18, 18));
        JPanel dotWrap = new JPanel(new GridBagLayout());
        dotWrap.setOpaque(false);
        dotWrap.add(dot);

        JLabel name = new JLabel("Cash on Delivery (COD)");
        name.setFont(Theme.BOLD.deriveFont(12f));
        JLabel note = new JLabel("Pay in cash upon delivery");
        note.setFont(Theme.CAPTION);
        note.setForeground(Theme.TEXT_MUTED);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(name);
        text.add(note);

        option.add(dotWrap, BorderLayout.WEST);
        option.add(text, BorderLayout.CENTER);
        card.add(option);
        card.add(Box.createVerticalStrut(6));

        JLabel only = new JLabel("Click a payment method to select it. Only Cash on Delivery is available for now.");
        only.setFont(Theme.CAPTION);
        only.setForeground(Theme.TEXT_MUTED);
        only.setAlignmentX(LEFT_ALIGNMENT);
        card.add(only);
        return card;
    }

    // ------------------------------------------------------------ order summary

    private JComponent buildSummaryCard() {
        Theme.Card card = OrderTable.card();
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.add(sectionTitle("Order Summary"));
        card.add(Box.createVerticalStrut(8));

        List<OrderTable.Line> lines = new ArrayList<>();
        dsa.SinglyLinkedList chosen = cart.selectedItems();
        for (int i = 0; i < chosen.size(); i++) lines.add(OrderTable.Line.of((CartItem) chosen.get(i)));
        JComponent table = OrderTable.build(lines);
        table.setAlignmentX(LEFT_ALIGNMENT);
        card.add(table);

        card.add(Box.createVerticalStrut(6));
        card.add(OrderTable.amountRow("Subtotal", Money.format(cart.selectedSubtotal()), false));
        card.add(OrderTable.amountRow("Shipping Fee", Money.format(OrderService.SHIPPING_FEE), false));
        card.add(OrderTable.rule());
        card.add(OrderTable.amountRow("Total", Money.format(cart.selectedSubtotal().add(OrderService.SHIPPING_FEE)), true));
        return card;
    }

    private static JLabel sectionTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 17));
        l.setForeground(Color.BLACK);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    // ------------------------------------------------------------ action

    private void placeOrder() {
        if (!methodChosen) {
            gui.CenterNotice.show(this, "Please select a payment method first.");
            return;
        }
        try {
            OrderResult result = controller.getOrderService().placeOrder(controller.getFan(),
                    shipping.fullName, shipping.phone, shipping.address,
                    shipping.city, shipping.province, cart.selectedItems());
            if (!result.isSuccess()) {
                controller.warn(result.getError());
                return;
            }
            Order order = result.getOrder();
            cart.removeSelected();        // the order is saved; unticked lines stay in the cart
            controller.showReceipt(order);
        } catch (SQLException ex) {
            controller.dbError("Could not place the order", ex);
        }
    }
}