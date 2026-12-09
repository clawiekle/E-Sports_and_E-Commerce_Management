package gui.fan.merch;

import gui.merch.*;
import gui.Theme;
import model.merch.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;

/**
 * Fan screen 4: the cart, laid out as a table (Product / Price / Quantity / Total).
 * Tick the lines to buy, change quantities, remove lines, then CHECK OUT.
 */
class FanCartPanel extends JPanel {

    // column widths so the header and every row line up
    private static final int COL_CHECK = 36, COL_PRICE = 90, COL_QTY = 120, COL_TOTAL = 90, COL_DELETE = 40;

    private final FanMerchandisePanel controller;
    private final Cart cart;
    private final JPanel rows = new JPanel();
    private final JLabel totalLabel = new JLabel();
    private final JCheckBox allBox = new JCheckBox("All");
    private final JButton checkout = new Theme.Btn("CHECK OUT", Theme.MAROON, Theme.INK);
    private final JPanel body = new JPanel(new CardLayout());
    private boolean updatingAll = false;

    FanCartPanel(FanMerchandisePanel controller) {
        this.controller = controller;
        this.cart = controller.getCart();
        setLayout(new BorderLayout());
        setOpaque(false);

        JPanel page = FanMerchandisePanel.page();
        page.add(controller.createTopBar("YOUR CART", controller::showTeams), BorderLayout.NORTH);

        // table card: header row, scrolling rows, bottom bar
        Theme.Card table = new Theme.Card(new Color(0xFB, 0xF7, 0xEC), 10);
        table.setLayout(new BorderLayout());
        table.setBorder(new LineBorder(Theme.LINE_GRAY, 1, true));
        table.add(buildHeaderRow(), BorderLayout.NORTH);

        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        JScrollPane scroll = WrapGridLayout.scroll(rows);
        scroll.setBorder(null);

        JLabel empty = new JLabel("Your cart is empty.", SwingConstants.CENTER);
        empty.setFont(Theme.BASE);
        empty.setForeground(Theme.TEXT_MUTED);
        body.setOpaque(false);
        body.add(scroll, "FILLED");
        body.add(empty, "EMPTY");
        table.add(body, BorderLayout.CENTER);
        table.add(buildBottomBar(), BorderLayout.SOUTH);

        page.add(table, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);
        reload();
    }

    // ------------------------------------------------------------ header + bottom bar

    private JComponent buildHeaderRow() {
        JPanel h = new JPanel(new GridBagLayout());
        h.setOpaque(false);
        h.setBorder(new EmptyBorder(14, 12, 10, 12));
        addCell(h, spacer(COL_CHECK), 0, 0, false);
        addCell(h, headerLabel("Product", SwingConstants.CENTER), 1, 1, true);
        addCell(h, headerLabel("Price", SwingConstants.CENTER), 2, 0, false, COL_PRICE);
        addCell(h, headerLabel("Quantity", SwingConstants.CENTER), 3, 0, false, COL_QTY);
        addCell(h, headerLabel("Total", SwingConstants.CENTER), 4, 0, false, COL_TOTAL);
        addCell(h, spacer(COL_DELETE), 5, 0, false);
        return h;
    }

    private JComponent buildBottomBar() {
        JPanel bar = new JPanel(new BorderLayout(16, 0));
        bar.setOpaque(true);
        bar.setBackground(new Color(0xF3, 0xEC, 0xDD));
        bar.setBorder(new EmptyBorder(12, 18, 12, 18));

        allBox.setOpaque(false);
        allBox.setFont(Theme.SMALL);
        allBox.setFocusPainted(false);
        allBox.addActionListener(e -> {
            if (updatingAll) return;
            for (int i = 0; i < cart.getItems().size(); i++) {
                ((CartItem) cart.getItems().get(i)).setSelected(allBox.isSelected());
            }
            reload();
        });

        JLabel totalText = new JLabel("Total:");
        totalText.setFont(Theme.SMALL);
        totalText.setForeground(Theme.TEXT_MUTED);
        totalLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
        totalLabel.setForeground(Theme.MAROON);

        checkout.setPreferredSize(new Dimension(140, 40));
        checkout.addActionListener(e -> {
            if (!cart.hasSelection()) {
                controller.warn("Click at least one item to check out.");
                return;
            }
            controller.showCheckout();
        });

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        right.setOpaque(false);
        right.add(totalText);
        right.add(totalLabel);
        right.add(checkout);

        bar.add(allBox, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    // ------------------------------------------------------------ rows

    private void reload() {
        rows.removeAll();
        for (int i = 0; i < cart.getItems().size(); i++) {
            rows.add(buildRow(i, (CartItem) cart.getItems().get(i)));
            JSeparator sep = new JSeparator();
            sep.setForeground(Theme.LINE_GRAY);
            sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
            rows.add(sep);
        }
        refreshSummary();
        ((CardLayout) body.getLayout()).show(body, cart.isEmpty() ? "EMPTY" : "FILLED");
        controller.updateCartButton();
        rows.revalidate();
        rows.repaint();
    }

    private void refreshSummary() {
        totalLabel.setText(Money.format(cart.selectedSubtotal()));
        boolean all = !cart.isEmpty() && cart.selectedItems().size() == cart.getItems().size();
        updatingAll = true;
        allBox.setSelected(all);
        updatingAll = false;
        allBox.setText("All");
    }

    private JComponent buildRow(int index, CartItem item) {
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(10, 12, 10, 12));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        row.setPreferredSize(new Dimension(300, 90));

        JCheckBox check = new JCheckBox();
        check.setOpaque(false);
        check.setSelected(item.isSelected());
        check.setFocusPainted(false);
        check.addActionListener(e -> {
            item.setSelected(check.isSelected());
            refreshSummary();
        });

        ProductImage image = new ProductImage(10);
        image.setPath(item.getProduct().getImagePath());
        image.setPreferredSize(new Dimension(64, 64));

        JLabel name = new JLabel(item.getProduct().getName());
        name.setFont(Theme.BOLD);
        String cat = item.getProduct().getCategoryName();
        JLabel category = new JLabel(cat == null ? " " : cat);
        category.setFont(Theme.SMALL);
        category.setForeground(Theme.TEXT_MUTED);
        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.add(Box.createVerticalGlue());
        info.add(name);
        info.add(category);
        info.add(Box.createVerticalGlue());

        JPanel product = new JPanel(new BorderLayout(12, 0));
        product.setOpaque(false);
        product.add(image, BorderLayout.WEST);
        product.add(info, BorderLayout.CENTER);

        JLabel price = new JLabel(Money.format(item.getProduct().getPrice()), SwingConstants.CENTER);
        price.setFont(Theme.BOLD);

        JButton minus = stepButton("-");
        JButton plus = stepButton("+");
        JLabel qty = new JLabel(String.valueOf(item.getQuantity()), SwingConstants.CENTER);
        qty.setFont(Theme.BASE);
        qty.setPreferredSize(new Dimension(30, 26));
        qty.setBorder(new LineBorder(Theme.LINE_GRAY));
        minus.addActionListener(e -> changeQuantity(index, item.getQuantity() - 1));
        plus.addActionListener(e -> changeQuantity(index, item.getQuantity() + 1));
        JPanel stepper = new JPanel(new FlowLayout(FlowLayout.CENTER, 2, 0));
        stepper.setOpaque(false);
        stepper.add(minus);
        stepper.add(qty);
        stepper.add(plus);

        JLabel total = new JLabel(Money.format(item.getLineTotal()), SwingConstants.CENTER);
        total.setFont(Theme.BOLD);
        total.setForeground(Theme.MAROON);

        JButton remove = new JButton(new TrashIcon());
        remove.setContentAreaFilled(false);
        remove.setBorderPainted(false);
        remove.setFocusPainted(false);
        remove.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        remove.setToolTipText("Remove");
        remove.addActionListener(e -> {
            cart.remove(index);      // uses SinglyLinkedList.remove
            reload();
        });

        addCell(row, wrapCenter(check, COL_CHECK), 0, 0, false);
        addCell(row, product, 1, 1, true);
        addCell(row, price, 2, 0, false, COL_PRICE);
        addCell(row, wrapCenter(stepper, COL_QTY), 3, 0, false);
        addCell(row, total, 4, 0, false, COL_TOTAL);
        addCell(row, wrapCenter(remove, COL_DELETE), 5, 0, false);
        return row;
    }

    // ------------------------------------------------------------ small helpers

    private static void addCell(JPanel p, JComponent c, int x, double weight, boolean fill) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = x; g.gridy = 0; g.weightx = weight; g.weighty = 1;
        g.fill = fill ? GridBagConstraints.HORIZONTAL : GridBagConstraints.NONE;
        g.anchor = GridBagConstraints.CENTER;
        p.add(c, g);
    }

    private static void addCell(JPanel p, JComponent c, int x, double weight, boolean fill, int width) {
        c.setPreferredSize(new Dimension(width, c.getPreferredSize().height));
        addCell(p, c, x, weight, fill);
    }

    private static JComponent spacer(int width) {
        JPanel s = new JPanel();
        s.setOpaque(false);
        s.setPreferredSize(new Dimension(width, 1));
        return s;
    }

    private static JComponent wrapCenter(JComponent c, int width) {
        JPanel w = new JPanel(new GridBagLayout());
        w.setOpaque(false);
        w.setPreferredSize(new Dimension(width, 40));
        w.add(c);
        return w;
    }

    private static JLabel headerLabel(String text, int align) {
        JLabel l = new JLabel(text, align);
        l.setFont(Theme.SMALL);
        l.setForeground(Theme.TEXT_MUTED);
        return l;
    }

    private JButton stepButton(String text) {
        JButton b = new Theme.Btn(text, Theme.MAROON_LIGHT, Theme.INK);
        b.setMargin(new Insets(0, 0, 0, 0));
        b.setPreferredSize(new Dimension(26, 26));
        return b;
    }

    private void changeQuantity(int index, int newQuantity) {
        if (newQuantity < 1) return;               // use the bin icon to drop a line
        String error = cart.setQuantity(index, newQuantity);
        if (error != null) controller.warn(error);
        reload();
    }

    /** Small red outlined trash can. */
    private static class TrashIcon implements Icon {
        @Override public int getIconWidth() { return 20; }
        @Override public int getIconHeight() { return 20; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0xD6, 0x33, 0x33));
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 3, y + 5, x + 17, y + 5);          // lid
            g2.drawLine(x + 8, y + 5, x + 8, y + 3);           // handle
            g2.drawLine(x + 8, y + 3, x + 12, y + 3);
            g2.drawLine(x + 12, y + 3, x + 12, y + 5);
            g2.drawLine(x + 5, y + 5, x + 6, y + 17);          // body
            g2.drawLine(x + 6, y + 17, x + 14, y + 17);
            g2.drawLine(x + 14, y + 17, x + 15, y + 5);
            g2.drawLine(x + 8, y + 8, x + 8, y + 14);          // slats
            g2.drawLine(x + 12, y + 8, x + 12, y + 14);
            g2.dispose();
        }
    }
}