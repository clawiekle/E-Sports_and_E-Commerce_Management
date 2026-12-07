package gui.fan.merch;

import gui.merch.*;
import gui.Theme;
import model.merch.*;
import model.Team;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Fan screen 3: one product in detail, with a quantity picker and Add to Cart. */
class FanProductDetailPanel extends JPanel {

    private final FanMerchandisePanel controller;
    private final Merchandise product;
    private int quantity = 1;
    private final JLabel qtyLabel = new JLabel("1", SwingConstants.CENTER);

    FanProductDetailPanel(FanMerchandisePanel controller, Merchandise product, Team team) {
        this.controller = controller;
        this.product = product;
        setLayout(new BorderLayout());
        setOpaque(false);

        JPanel page = FanMerchandisePanel.page();
        page.add(controller.createHeader("PRODUCT DETAILS", () -> controller.showProducts(team)), BorderLayout.NORTH);

        Theme.Card card = new Theme.Card(Theme.CARD_GRAY, 20);
        card.setLayout(new GridLayout(1, 2, 24, 0));
        card.setBorder(new EmptyBorder(24, 24, 24, 24));

        ProductImage image = new ProductImage(16);
        image.setPath(product.getImagePath());
        card.add(image);
        card.add(buildInfo());

        JScrollPane scroll = new JScrollPane(card, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        page.add(scroll, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);
    }

    private JPanel buildInfo() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        JLabel team = label(product.getTeamName() == null ? " " : product.getTeamName(), Theme.BOLD, Theme.MAROON);
        JLabel name = label(product.getName(), new Font("Segoe UI", Font.BOLD, 26), Color.BLACK);
        JLabel category = label(product.getCategoryName() == null ? " " : product.getCategoryName(), Theme.BASE, Theme.TEXT_MUTED);
        JLabel price = label(Money.format(product.getPrice()), new Font("Segoe UI", Font.BOLD, 28), Theme.MAROON);
        boolean inStock = product.getStock() > 0;
        JLabel stock = label(inStock ? "In stock: " + product.getStock() : "Out of stock", Theme.BASE,
                inStock ? Theme.TEXT_MUTED : new Color(0xA8, 0x1E, 0x1E));

        String text = product.getDescription() == null || product.getDescription().isEmpty()
                ? "No description." : product.getDescription();
        JTextArea desc = new JTextArea(text);
        desc.setEditable(false);
        desc.setOpaque(false);
        desc.setLineWrap(true);
        desc.setWrapStyleWord(true);
        desc.setFont(Theme.BASE);
        desc.setForeground(Color.BLACK);
        desc.setAlignmentX(LEFT_ALIGNMENT);
        desc.setBorder(null);

        p.add(team);
        p.add(Box.createVerticalStrut(4));
        p.add(name);
        p.add(category);
        p.add(Box.createVerticalStrut(12));
        p.add(price);
        p.add(Box.createVerticalStrut(4));
        p.add(stock);
        p.add(Box.createVerticalStrut(14));
        p.add(desc);
        p.add(Box.createVerticalStrut(18));
        p.add(buildQuantityRow());
        p.add(Box.createVerticalStrut(18));

        JButton add = new Theme.Btn("Add to Cart", Theme.MAROON, Theme.INK);
        add.setEnabled(inStock);
        add.setPreferredSize(new Dimension(200, 42));
        add.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42)); // fill the free width
        add.setAlignmentX(LEFT_ALIGNMENT);
        add.addActionListener(e -> addToCart());
        p.add(add);
        return p;
    }

    // "- 1 +" picker; limited to the stock on hand
    private JPanel buildQuantityRow() {
        JButton minus = new Theme.Btn("-", Theme.MAROON_LIGHT, Theme.INK);
        JButton plus = new Theme.Btn("+", Theme.MAROON_LIGHT, Theme.INK);
        for (JButton b : new JButton[]{minus, plus}) {
            b.setMargin(new Insets(0, 0, 0, 0));
            b.setPreferredSize(new Dimension(40, 38));
        }
        qtyLabel.setFont(Theme.BOLD);
        qtyLabel.setPreferredSize(new Dimension(44, 38));
        minus.addActionListener(e -> setQuantity(quantity - 1));
        plus.addActionListener(e -> setQuantity(quantity + 1));

        JLabel l = new JLabel("Quantity");
        l.setFont(Theme.BOLD);
        JPanel picker = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        picker.setOpaque(false);
        picker.add(minus);
        picker.add(qtyLabel);
        picker.add(plus);
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.add(l, BorderLayout.WEST);
        row.add(picker, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        return row;
    }

    private void setQuantity(int q) {
        if (q < 1 || q > Math.max(1, product.getStock())) return;
        quantity = q;
        qtyLabel.setText(String.valueOf(q));
    }

    private void addToCart() {
        String error = controller.getCart().add(product, quantity);
        if (error != null) {
            controller.warn(error);
            return;
        }
        controller.updateCartButton();
        SuccessDialog.show(this, "Added to Cart", quantity + " x " + product.getName() + " added to your cart.");
    }

    private JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }
}