package gui.fan.merch;

import gui.Theme;
import gui.merch.Money;
import gui.merch.ProductImage;
import model.merch.CartItem;
import model.merch.OrderItem;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.math.BigDecimal;

/** The Product / Price / Quantity / Total table shared by the order summary and the order-placed screen. */
final class OrderTable {
    private OrderTable() {}

    private static final int COL_PRICE = 90, COL_QTY = 80, COL_TOTAL = 90;

    /** One line of the table. */
    static final class Line {
        final String imagePath, name, category;
        final BigDecimal price, total;
        final int quantity;

        Line(String imagePath, String name, String category, BigDecimal price, int quantity, BigDecimal total) {
            this.imagePath = imagePath;
            this.name = name;
            this.category = category;
            this.price = price;
            this.quantity = quantity;
            this.total = total;
        }

        static Line of(CartItem c) {
            return new Line(c.getProduct().getImagePath(), c.getProduct().getName(), c.getProduct().getCategoryName(),
                    c.getProduct().getPrice(), c.getQuantity(), c.getLineTotal());
        }

        static Line of(OrderItem o) {
            return new Line(o.getImagePath(), o.getMerchName(), o.getCategoryName(),
                    o.getUnitPrice(), o.getQuantity(), o.getLineTotal());
        }
    }

    /** Header row followed by one row per line, each separated by a thin rule. */
    static JComponent build(java.util.List<Line> lines) {
        JPanel table = new JPanel();
        table.setOpaque(false);
        table.setLayout(new BoxLayout(table, BoxLayout.Y_AXIS));

        table.add(headerRow());
        table.add(rule());
        for (Line line : lines) {
            table.add(lineRow(line));
            table.add(rule());
        }
        return table;
    }

    private static JComponent headerRow() {
        JPanel h = new JPanel(new GridBagLayout());
        h.setOpaque(false);
        h.setBorder(new EmptyBorder(8, 12, 8, 12));
        h.setAlignmentX(Component.LEFT_ALIGNMENT);
        h.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        cell(h, header("Product", SwingConstants.LEFT), 0, 1, true, 0);
        cell(h, header("Price", SwingConstants.CENTER), 1, 0, false, COL_PRICE);
        cell(h, header("Quantity", SwingConstants.CENTER), 2, 0, false, COL_QTY);
        cell(h, header("Total", SwingConstants.CENTER), 3, 0, false, COL_TOTAL);
        return h;
    }

    private static JComponent lineRow(Line line) {
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(8, 12, 8, 12));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setPreferredSize(new Dimension(300, 82));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));

        ProductImage image = new ProductImage(10);
        image.setPath(line.imagePath);
        image.setPreferredSize(new Dimension(60, 60));

        JLabel name = new JLabel(line.name);
        name.setFont(Theme.BOLD.deriveFont(12f));
        JLabel category = new JLabel(line.category == null ? " " : line.category);
        category.setFont(Theme.CAPTION);
        category.setForeground(Theme.TEXT_MUTED);
        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.add(name);
        info.add(category);

        JPanel product = new JPanel(new BorderLayout(14, 0));
        product.setOpaque(false);
        product.add(image, BorderLayout.WEST);
        JPanel infoWrap = new JPanel(new GridBagLayout());   // vertically centred next to the picture
        infoWrap.setOpaque(false);
        infoWrap.add(info, new GridBagConstraints(0, 0, 1, 1, 1, 1, GridBagConstraints.WEST,
                GridBagConstraints.NONE, new Insets(0, 0, 0, 0), 0, 0));
        product.add(infoWrap, BorderLayout.CENTER);

        cell(row, product, 0, 1, true, 0);
        cell(row, value(Money.format(line.price), false), 1, 0, false, COL_PRICE);
        cell(row, value("x" + line.quantity, false), 2, 0, false, COL_QTY);
        cell(row, value(Money.format(line.total), false), 3, 0, false, COL_TOTAL);
        return row;
    }

    // ------------------------------------------------------------ helpers

    private static JLabel header(String text, int align) {
        JLabel l = new JLabel(text, align);
        l.setFont(Theme.CAPTION.deriveFont(Font.BOLD));
        l.setForeground(new Color(0x33, 0x33, 0x33));
        return l;
    }

    static JLabel value(String text, boolean bold) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(bold ? Theme.BOLD.deriveFont(12f) : Theme.SMALL);
        l.setForeground(Color.BLACK);
        return l;
    }

    private static void cell(JPanel p, JComponent c, int x, double weight, boolean fill, int width) {
        if (width > 0) c.setPreferredSize(new Dimension(width, c.getPreferredSize().height));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = x; g.gridy = 0; g.weightx = weight; g.weighty = 1;
        g.fill = fill ? GridBagConstraints.HORIZONTAL : GridBagConstraints.NONE;
        g.anchor = GridBagConstraints.CENTER;
        p.add(c, g);
    }

    static JComponent rule() {
        JSeparator s = new JSeparator();
        s.setForeground(Theme.LINE_GRAY);
        s.setAlignmentX(Component.LEFT_ALIGNMENT);
        s.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return s;
    }

    /** A card with the soft outline used by the checkout screens. */
    static Theme.Card card() {
        Theme.Card card = new Theme.Card(Theme.PANEL_FILL, 20) {
            @Override protected void paintBorder(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.LINE_GRAY);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                g2.dispose();
            }
        };
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(18, 22, 18, 22));
        return card;
    }

    /** "Subtotal ........ P600.00": label left, amount right. */
    static JComponent amountRow(String label, String amount, boolean big) {
        JLabel l = new JLabel(label);
        JLabel r = new JLabel(amount, SwingConstants.RIGHT);
        Font f = big ? new Font("Segoe UI", Font.BOLD, 16) : Theme.SMALL;
        l.setFont(f);
        r.setFont(f);
        if (big) r.setForeground(Theme.MAROON);
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(big ? 8 : 4, 12, big ? 4 : 4, 12));
        p.add(l, BorderLayout.WEST);
        p.add(r, BorderLayout.EAST);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, big ? 40 : 28));
        return p;
    }
}