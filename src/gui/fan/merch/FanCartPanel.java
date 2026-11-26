package gui.fan.merch;

import gui.merch.*;
import gui.Theme;
import model.merch.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Fan screen 4: the cart. Change quantities, remove lines, then go to checkout. */
class FanCartPanel extends JPanel {

    private final FanMerchandisePanel controller;
    private final Cart cart;
    private final JPanel rows = new JPanel();
    private final JLabel subtotalLabel = new JLabel();
    private final JButton checkout = new Theme.Btn("Checkout", Theme.MAROON, Theme.INK);
    private final JPanel body = new JPanel(new CardLayout());

    FanCartPanel(FanMerchandisePanel controller) {
        this.controller = controller;
        this.cart = controller.getCart();
        setLayout(new BorderLayout());
        setOpaque(false);

        JPanel page = FanMerchandisePanel.page();
        page.add(controller.createHeader("YOUR CART", controller::showTeams), BorderLayout.NORTH);

        // list of lines (left) + summary (right)
        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        JPanel filled = new JPanel(new BorderLayout(18, 0));
        filled.setOpaque(false);
        filled.add(WrapGridLayout.scroll(rows), BorderLayout.CENTER);
        filled.add(buildSummary(), BorderLayout.EAST);

        JLabel empty = new JLabel("Your cart is empty.", SwingConstants.CENTER);
        empty.setFont(Theme.BASE);
        empty.setForeground(Theme.TEXT_MUTED);

        body.setOpaque(false);
        body.add(filled, "FILLED");
        body.add(empty, "EMPTY");
        page.add(body, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);
        reload();
    }

    private JPanel buildSummary() {
        Theme.Card card = new Theme.Card(Theme.CARD_GRAY, 20);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(22, 22, 22, 22));
        card.setPreferredSize(new Dimension(230, 0));

        JLabel title = new JLabel("Order Summary");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = new JLabel("Subtotal");
        sub.setFont(Theme.BASE);
        sub.setForeground(Theme.TEXT_MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        subtotalLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        subtotalLabel.setForeground(Theme.MAROON);
        subtotalLabel.setAlignmentX(LEFT_ALIGNMENT);
        JLabel note = new JLabel("<html>Delivery fee is added at checkout.</html>");
        note.setFont(Theme.SMALL);
        note.setForeground(Theme.TEXT_MUTED);
        note.setAlignmentX(LEFT_ALIGNMENT);

        checkout.setAlignmentX(LEFT_ALIGNMENT);
        checkout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        checkout.setPreferredSize(new Dimension(200, 42));
        checkout.addActionListener(e -> controller.showCheckout());

        card.add(title);
        card.add(Box.createVerticalStrut(18));
        card.add(sub);
        card.add(subtotalLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(note);
        card.add(Box.createVerticalGlue());
        card.add(checkout);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(card, BorderLayout.CENTER);
        return wrap;
    }

    private void reload() {
        rows.removeAll();
        for (int i = 0; i < cart.getItems().size(); i++) {
            rows.add(buildRow(i, (CartItem) cart.getItems().get(i)));
            rows.add(Box.createVerticalStrut(12));
        }
        subtotalLabel.setText(Money.format(cart.subtotal()));
        ((CardLayout) body.getLayout()).show(body, cart.isEmpty() ? "EMPTY" : "FILLED");
        controller.updateCartButton();
        rows.revalidate();
        rows.repaint();
    }

    private JComponent buildRow(int index, CartItem item) {
        Theme.Card row = new Theme.Card(Theme.CARD_GRAY, 18);
        row.setLayout(new BorderLayout(14, 0));
        row.setBorder(new EmptyBorder(10, 10, 10, 14));
        row.setPreferredSize(new Dimension(300, 100));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        row.setAlignmentX(LEFT_ALIGNMENT);

        ProductImage image = new ProductImage(12);
        image.setPath(item.getProduct().getImagePath());
        image.setPreferredSize(new Dimension(80, 80));

        JLabel name = new JLabel(item.getProduct().getName());
        name.setFont(Theme.BOLD);
        JLabel unit = new JLabel(Money.format(item.getProduct().getPrice()) + " each");
        unit.setFont(Theme.SMALL);
        unit.setForeground(Theme.TEXT_MUTED);
        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.add(Box.createVerticalGlue());
        info.add(name);
        info.add(unit);
        info.add(Box.createVerticalGlue());

        JButton minus = small("-");
        JButton plus = small("+");
        JLabel qty = new JLabel(String.valueOf(item.getQuantity()), SwingConstants.CENTER);
        qty.setFont(Theme.BOLD);
        qty.setPreferredSize(new Dimension(30, 30));
        minus.addActionListener(e -> changeQuantity(index, item.getQuantity() - 1));
        plus.addActionListener(e -> changeQuantity(index, item.getQuantity() + 1));

        JLabel total = new JLabel(Money.format(item.getLineTotal()), SwingConstants.RIGHT);
        total.setFont(Theme.BOLD);
        total.setForeground(Theme.MAROON);
        total.setPreferredSize(new Dimension(92, 30));

        JButton remove = new Theme.Btn("Remove", Theme.MAROON_LIGHT, Theme.INK);
        remove.setPreferredSize(new Dimension(80, 32));
        remove.addActionListener(e -> {
            cart.remove(index);      // uses SinglyLinkedList.remove
            reload();
        });

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        controls.setOpaque(false);
        controls.add(minus);
        controls.add(qty);
        controls.add(plus);
        controls.add(Box.createHorizontalStrut(4));
        controls.add(total);
        controls.add(Box.createHorizontalStrut(2));
        controls.add(remove);
        JPanel east = new JPanel(new GridBagLayout()); // centres the controls vertically
        east.setOpaque(false);
        east.add(controls);

        row.add(image, BorderLayout.WEST);
        row.add(info, BorderLayout.CENTER);
        row.add(east, BorderLayout.EAST);
        return row;
    }

    private JButton small(String text) {
        JButton b = new Theme.Btn(text, Theme.MAROON_LIGHT, Theme.INK);
        b.setMargin(new Insets(0, 0, 0, 0));
        b.setPreferredSize(new Dimension(30, 30));
        return b;
    }

    private void changeQuantity(int index, int newQuantity) {
        if (newQuantity < 1) return;               // use Remove to drop a line
        String error = cart.setQuantity(index, newQuantity);
        if (error != null) controller.warn(error);
        reload();
    }
}
