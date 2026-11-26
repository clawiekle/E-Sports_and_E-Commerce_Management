package gui.fan.merch;

import gui.merch.*;
import gui.Theme;
import model.Fan;
import model.Team;
import service.merch.*;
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
    void showCheckout() { show(new FanCheckoutPanel(this)); }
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
        if (onBack != null) {
            JButton back = new Theme.Btn("< Back", Theme.MAROON_LIGHT, Theme.INK);
            back.setMargin(new Insets(0, 0, 0, 0));
            back.setPreferredSize(new Dimension(90, 38));
            back.addActionListener(e -> onBack.run());
            left.add(back);
        }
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

    /** Refreshes the number on the Cart button after something was added or changed. */
    void updateCartButton() {
        if (cartButton != null) cartButton.setText("Cart (" + cart.totalQuantity() + ")");
    }

    /** Standard padded page used by every fan screen. */
    static JPanel page() {
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setBackground(Theme.CREAM);
        p.setBorder(new EmptyBorder(25, 25, 25, 25));
        return p;
    }

    void warn(String message) {
        JOptionPane.showMessageDialog(this, message, "Merchandise", JOptionPane.WARNING_MESSAGE);
    }

    void dbError(String what, Exception ex) {
        JOptionPane.showMessageDialog(this, what + ": " + ex.getMessage(), "Database error", JOptionPane.ERROR_MESSAGE);
    }
}
