package gui.fan.merch;

import gui.merch.*;
import gui.Theme;
import model.Fan;
import model.Team;
import protocol.merch.*;
import model.merch.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Fan "Merchandise" section and controller for its screens:
 * teams -> products -> product details -> cart -> checkout -> receipt.
 * Owns the Cart so every screen shares it.
 */
public class FanMerchandisePanel extends JPanel {

    private final Fan fan;
    private final MerchandiseService merchandiseService;
    private final OrderService orderService;
    private final Cart cart = new Cart();

    private final CardLayout cards = new CardLayout();
    private final JPanel stack = new JPanel(cards);
    private Component current;
    private int cardCounter = 0;
    private JButton cartButton; // the Cart button of the screen on display
    private CartIconButton cartIcon; // the cart icon of the screen on display

    public FanMerchandisePanel(Fan fan) {
        this(fan, new MerchandiseService(), new OrderService());
    }

    // the second constructor lets tests hand in fake services
    public FanMerchandisePanel(Fan fan, MerchandiseService merchandiseService, OrderService orderService) {
        this.fan = fan;
        this.merchandiseService = merchandiseService;
        this.orderService = orderService;
        setLayout(new BorderLayout());
        setBackground(Theme.CREAM);
        stack.setOpaque(false);
        add(stack, BorderLayout.CENTER);
        showTeams();
    }

    /** Called every time the section is opened from the sidebar: back to the team list, fresh data. */
    public void refresh() {
        showTeams();
    }

    Fan getFan() { return fan; }
    Cart getCart() { return cart; }
    MerchandiseService getMerchandiseService() { return merchandiseService; }
    OrderService getOrderService() { return orderService; }

    // -------------------------------------------------------------- navigation

    void showTeams() { show(new FanTeamsPanel(this)); }
    void showProducts(Team team) { show(new FanProductsPanel(this, team)); }
    void showDetail(Merchandise product, Team team) { show(new FanProductDetailPanel(this, product, team)); }
    void showCart() { show(new FanCartPanel(this)); }
    void showCheckout() { show(new FanCheckoutPanel(this, null)); }
    void showCheckout(ShippingInfo previous) { show(new FanCheckoutPanel(this, previous)); }
    void showPayment(ShippingInfo shipping) { show(new FanPaymentPanel(this, shipping)); }
    void showReceipt(Order order) { show(new FanReceiptPanel(this, order)); }

    private void show(Component screen) {
        if (current != null) stack.remove(current);
        current = screen;
        String key = "screen" + (cardCounter++);
        stack.add(screen, key);
        cards.show(stack, key);
        stack.revalidate();
        stack.repaint();
    }

    // -------------------------------------------------------------- shared header

    /** Title on the left (with an optional Back button), Cart button and the fan's badge on the right. */
    JPanel createHeader(String title, Runnable onBack) {
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        left.setOpaque(false);
        if (onBack != null) left.add(backArrow(onBack));
        JLabel label = new JLabel(title);
        label.setFont(Theme.TITLE);
        label.setForeground(Color.BLACK);
        left.add(label);

        cartButton = new Theme.Btn("Cart (" + cart.totalQuantity() + ")", Theme.MAROON, Theme.INK);
        cartButton.addActionListener(e -> showCart());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        right.setOpaque(false);
        right.add(cartButton);
        right.add(new ProfileBadge(fan.getUsername()));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    /** Header for the team / product screens: optional square back arrow and title, fan badge on the right. */
    JPanel createTopBar(String title, Runnable onBack) {
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        left.setOpaque(false);
        if (onBack != null) left.add(backArrow(onBack));
        if (title != null) {
            JLabel label = new JLabel(title);
            label.setFont(Theme.TITLE);
            label.setForeground(Color.BLACK);
            left.add(label);
        }
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(left, BorderLayout.WEST);
        header.add(new ProfileBadge(fan.getUsername()), BorderLayout.EAST);
        return header;
    }

    /** Outlined cart icon with a red number dot; opens the cart. */
    JButton createCartIcon() {
        cartIcon = new CartIconButton(cart::totalQuantity);
        cartIcon.addActionListener(e -> showCart());
        return cartIcon;
    }

    /** Grey square "<" back button (same as the other screens). */
    static JButton backArrow(Runnable onBack) {
        JButton back = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? new Color(0xD0, 0xCF, 0xCB) : new Color(0xE2, 0xE1, 0xDD));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(new Color(0x55, 0x55, 0x55));
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int cx = getWidth() / 2, cy = getHeight() / 2;
                g2.drawLine(cx + 3, cy - 7, cx - 3, cy);
                g2.drawLine(cx - 3, cy, cx + 3, cy + 7);
                g2.dispose();
            }
        };
        back.setPreferredSize(new Dimension(40, 40));
        back.setContentAreaFilled(false);
        back.setBorderPainted(false);
        back.setFocusPainted(false);
        back.setRolloverEnabled(true);
        back.setToolTipText("Back");
        back.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        back.addActionListener(e -> onBack.run());
        return back;
    }

    /** Refreshes the number on the Cart button / icon after something was added or changed. */
    void updateCartButton() {
        if (cartButton != null) cartButton.setText("Cart (" + cart.totalQuantity() + ")");
        if (cartIcon != null) cartIcon.repaint();
    }

    /** Standard padded page used by every fan screen. */
    static JPanel page() {
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setBackground(Theme.CREAM);
        p.setBorder(new EmptyBorder(25, 25, 25, 25));
        return p;
    }

    /** Transparent scroll area whose content keeps its natural height (sits at the top, no stretching). */
    static JScrollPane topScroll(JComponent content) {
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(content, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(holder, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    /** Centered warning box (same as the admin portal), closes after 3 s or on click. */
    void warn(String message) {
        gui.CenterNotice.show(this, message);
    }

    void dbError(String what, Exception ex) {
        JOptionPane.showMessageDialog(this, what + ": " + ex.getMessage(), "Database error", JOptionPane.ERROR_MESSAGE);
    }
}