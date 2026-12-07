package gui.merch;

import gui.Theme;
import model.merch.Merchandise;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Product card: picture on top, then name, category and price,
 * with the caller's buttons at the bottom (Add To Cart, or Edit / Delete).
 */
public class ProductCard extends JPanel {

    private static final Color FILL = new Color(0xDD, 0xDC, 0xD8);
    private static final Color IMAGE_BG = new Color(0xC9, 0xC8, 0xC4);

    public ProductCard(Merchandise m, JComponent actions) {
        setOpaque(false);
        setLayout(new BorderLayout(0, 8));
        setBorder(new EmptyBorder(1, 1, 12, 4));

        // picture area (grey, top corners rounded by the card)
        ProductImage image = new ProductImage(10);
        image.setPath(m.getImagePath());
        JPanel imageBox = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(IMAGE_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight() + 10, 10, 10);
                g2.dispose();
            }
        };
        imageBox.setOpaque(false);
        imageBox.setBorder(new EmptyBorder(10, 10, 10, 10));
        imageBox.setPreferredSize(new Dimension(10, 150));
        imageBox.add(image, BorderLayout.CENTER);

        JLabel name = new JLabel(m.getName());
        name.setFont(new Font("Segoe UI", Font.BOLD, 13));
        name.setForeground(Color.BLACK);
        JLabel category = new JLabel(m.getCategoryName() == null ? " " : m.getCategoryName());
        category.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        category.setForeground(new Color(0x55, 0x55, 0x55));
        JLabel price = new JLabel(Money.format(m.getPrice()));
        price.setFont(new Font("Segoe UI", Font.BOLD, 15));
        price.setForeground(Color.BLACK);
        JLabel stock = new JLabel(m.getStock() > 0 ? "Stock: " + m.getStock() : "Out of stock");
        stock.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        stock.setForeground(m.getStock() > 0 ? new Color(0x77, 0x77, 0x77) : new Color(0xA8, 0x1E, 0x1E));

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBorder(new EmptyBorder(2, 10, 0, 10));
        name.setAlignmentX(LEFT_ALIGNMENT);
        category.setAlignmentX(LEFT_ALIGNMENT);
        price.setAlignmentX(LEFT_ALIGNMENT);
        stock.setAlignmentX(LEFT_ALIGNMENT);
        info.add(name);
        info.add(Box.createVerticalStrut(2));
        info.add(category);
        info.add(Box.createVerticalStrut(8));
        info.add(price);
        info.add(stock);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(0, 10, 0, 10));
        bottom.add(actions, BorderLayout.CENTER);

        add(imageBox, BorderLayout.NORTH);
        add(info, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(0, 0, 0, 30));
        g2.fillRoundRect(2, 3, getWidth() - 3, getHeight() - 3, 10, 10);
        g2.setColor(FILL);
        g2.fillRoundRect(0, 0, getWidth() - 3, getHeight() - 4, 10, 10);
        g2.dispose();
    }

    @Override protected void paintBorder(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Theme.MAROON);
        g2.setStroke(new BasicStroke(1.1f));
        g2.drawRoundRect(0, 0, getWidth() - 4, getHeight() - 5, 10, 10);
        g2.dispose();
    }
}