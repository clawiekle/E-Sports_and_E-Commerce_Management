package gui.fan.merch;

import gui.Theme;
import model.merch.*;
import service.merch.*;
import gui.merch.*;


import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;

/** Fan screen 5: shipping details, cash on delivery, order summary and Place Order. */
class FanCheckoutPanel extends JPanel {

    private final FanMerchandisePanel controller;
    private final Cart cart;
    private final JTextField nameField = new JTextField();
    private final JTextField phoneField = new JTextField();
    private final JTextField addressField = new JTextField();
    private final JTextField cityField = new JTextField();
    private final JTextField provinceField = new JTextField();

    FanCheckoutPanel(FanMerchandisePanel controller) {
        this.controller = controller;
        this.cart = controller.getCart();
        setLayout(new BorderLayout());
        setOpaque(false);

        JPanel page = FanMerchandisePanel.page();
        page.add(controller.createHeader("CHECKOUT", controller::showCart), BorderLayout.NORTH);

        JPanel columns = new JPanel(new GridLayout(1, 2, 18, 0));
        columns.setOpaque(false);
        columns.add(buildForm());
        columns.add(buildSummary());

        JScrollPane scroll = new JScrollPane(columns, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        page.add(scroll, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);
    }

    // ------------------------------------------------------------ left: shipping + payment

    private JPanel buildForm() {
        Theme.Card card = new Theme.Card(Theme.CARD_GRAY, 20);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(22, 24, 22, 24));

        JLabel title = new JLabel("Shipping Details");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setAlignmentX(LEFT_ALIGNMENT);
        card.add(title);
        card.add(Box.createVerticalStrut(14));

        addField(card, "Full Name", nameField);
        addField(card, "Phone Number", phoneField);
        addField(card, "Address", addressField);
        addField(card, "City", cityField);
        addField(card, "Province", provinceField);

        JLabel pay = new JLabel("Payment Method");
        pay.setFont(Theme.BOLD);
        pay.setAlignmentX(LEFT_ALIGNMENT);
        // only one payment method for now, so it is shown selected and cannot be changed
        JRadioButton cod = new JRadioButton("Cash on Delivery", true);
        cod.setFont(Theme.BASE);
        cod.setOpaque(false);
        cod.setAlignmentX(LEFT_ALIGNMENT);
        new ButtonGroup().add(cod);
        card.add(pay);
        card.add(Box.createVerticalStrut(4));
        card.add(cod);
        return card;
    }

    private void addField(JPanel card, String label, JTextField field) {
        JLabel l = new JLabel(label);
        l.setFont(Theme.BOLD);
        l.setAlignmentX(LEFT_ALIGNMENT);
        Theme.styleInput(field);
        field.setForeground(Color.BLACK);
        field.setAlignmentX(LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        field.setPreferredSize(new Dimension(200, 38));
        card.add(l);
        card.add(Box.createVerticalStrut(4));
        card.add(field);
        card.add(Box.createVerticalStrut(12));
    }

    // ------------------------------------------------------------ right: summary

    private JPanel buildSummary() {
        Theme.Card card = new Theme.Card(Theme.CARD_GRAY, 20);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(22, 24, 22, 24));

        JLabel title = new JLabel("Order Summary");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setAlignmentX(LEFT_ALIGNMENT);
        card.add(title);
        card.add(Box.createVerticalStrut(14));

        dsa.SinglyLinkedList chosen = cart.selectedItems();
        for (int i = 0; i < chosen.size(); i++) {
            CartItem item = (CartItem) chosen.get(i);
            card.add(row(item.getQuantity() + " x " + item.getProduct().getName(), Money.format(item.getLineTotal()), false));
            card.add(Box.createVerticalStrut(6));
        }
        card.add(Box.createVerticalStrut(6));
        card.add(separator());
        card.add(Box.createVerticalStrut(8));
        card.add(row("Subtotal", Money.format(cart.selectedSubtotal()), false));
        card.add(Box.createVerticalStrut(6));
        card.add(row("Delivery fee", Money.format(OrderService.SHIPPING_FEE), false));
        card.add(Box.createVerticalStrut(8));
        card.add(separator());
        card.add(Box.createVerticalStrut(8));
        card.add(row("Total", Money.format(cart.selectedSubtotal().add(OrderService.SHIPPING_FEE)), true));
        card.add(Box.createVerticalStrut(20));

        JButton place = new Theme.Btn("Place Order", Theme.MAROON, Theme.INK);
        place.setPreferredSize(new Dimension(200, 42));
        place.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        place.setAlignmentX(LEFT_ALIGNMENT);
        place.addActionListener(e -> placeOrder());
        card.add(place);
        return card;
    }

    // a label on the left and an amount on the right; wrapped so every child shares left alignment
    private JComponent row(String left, String right, boolean bold) {
        JLabel l = new JLabel(left);
        JLabel r = new JLabel(right, SwingConstants.RIGHT);
        Font f = bold ? new Font("Segoe UI", Font.BOLD, 17) : Theme.BASE;
        l.setFont(f);
        r.setFont(f);
        if (bold) r.setForeground(Theme.MAROON);
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        p.add(l, BorderLayout.CENTER);
        p.add(r, BorderLayout.EAST);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        return p;
    }

    private JComponent separator() {
        JSeparator s = new JSeparator();
        s.setForeground(Theme.LINE_GRAY);
        s.setAlignmentX(LEFT_ALIGNMENT);
        s.setMaximumSize(new Dimension(Integer.MAX_VALUE, 2));
        return s;
    }

    // ------------------------------------------------------------ action

    private void placeOrder() {
        try {
            OrderResult result = controller.getOrderService().placeOrder(controller.getFan(),
                    nameField.getText(), phoneField.getText(), addressField.getText(),
                    cityField.getText(), provinceField.getText(), cart.selectedItems());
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