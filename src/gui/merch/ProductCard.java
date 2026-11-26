package gui.merch;

import gui.Theme;
import model.merch.Merchandise;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Card for one product (picture, name, category, price, stock). The caller supplies the buttons at the bottom. */
public class ProductCard extends Theme.Card {

    public ProductCard(Merchandise m, JComponent actions) {
        super(Theme.CARD_GRAY, 20);
        setLayout(new BorderLayout(0, 10));
        setBorder(new EmptyBorder(12, 12, 14, 12));

        ProductImage image = new ProductImage(14);
        image.setPath(m.getImagePath());
        image.setPreferredSize(new Dimension(10, 150));

        JLabel name = new JLabel(m.getName());
        name.setFont(new Font("Segoe UI", Font.BOLD, 16));
        name.setForeground(Color.BLACK);
        JLabel category = new JLabel(m.getCategoryName() == null ? " " : m.getCategoryName());
        category.setFont(Theme.SMALL);
        category.setForeground(Theme.TEXT_MUTED);
        JLabel price = new JLabel(Money.format(m.getPrice()));
        price.setFont(new Font("Segoe UI", Font.BOLD, 18));
        price.setForeground(Theme.MAROON);
        JLabel stock = new JLabel(m.getStock() > 0 ? "In stock: " + m.getStock() : "Out of stock");
        stock.setFont(Theme.SMALL);
        stock.setForeground(m.getStock() > 0 ? Theme.TEXT_MUTED : new Color(0xA8, 0x1E, 0x1E));

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        for (JLabel l : new JLabel[]{name, category, price, stock}) {
            l.setAlignmentX(LEFT_ALIGNMENT);
            info.add(l);
        }
        info.add(Box.createVerticalStrut(0));

        add(image, BorderLayout.NORTH);
        add(info, BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);
    }
}
