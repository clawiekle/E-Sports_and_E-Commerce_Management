package gui.fan.merch;

import dao.ActivityDAO;
import dao.UserDAO;
import dsa.SinglyLinkedList;
import gui.Theme;
import gui.merch.ProfileBadge;
import model.Fan;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.sql.SQLException;

/**
 * Fan "My Activity" screen: token balance banner, then three Activity History rows
 * (Account, Token, Purchase). Clicking a row opens that fan's records in a table.
 */
public class FanActivityPanel extends JPanel {

    private static final String HOME = "home", LIST = "list";
    private static final Color ROW_FILL = new Color(0xFA, 0xF7, 0xEE);
    private static final Color ROW_LINE = new Color(0xC9, 0xBC, 0xB8);
    private static final Color PINK_TILE = new Color(0xE4, 0xC4, 0xC6);
    private static final Color GOLD_TILE = new Color(0xF7, 0xE1, 0xA8);
    private static final Color GOLD = new Color(0xC8, 0x8A, 0x12);
    private static final Color COIN_RING = new Color(0x8A, 0x4A, 0x2E);
    private static final Color COIN_FILL = new Color(0xF2, 0xC1, 0x4E);

    private enum Kind { ACCOUNT, TOKEN, PURCHASE }

    private final Fan fan;
    private final FanMerchandisePanel merch;
    private final Runnable openCart;
    private final CardLayout cards = new CardLayout();
    private final JLabel balance = new JLabel("0");
    private final JPanel listHolder = new JPanel(new BorderLayout());
    private CartPill cartPill;

    public FanActivityPanel(Fan fan, FanMerchandisePanel merch, Runnable openCart) {
        this.fan = fan;
        this.merch = merch;
        this.openCart = openCart;
        setLayout(cards);
        setBackground(Theme.CREAM);
        listHolder.setOpaque(false);
        add(buildHome(), HOME);
        add(listHolder, LIST);
    }

    /** Reloads the balance and goes back to the overview (called each time the section opens). */
    public void refresh() {
        try {
            fan.setTokens(new UserDAO().getTokens(fan.getUserId()));
        } catch (SQLException ignored) {
            // keep the balance we already have
        }
        balance.setText(String.valueOf(fan.getTokens()));
        if (cartPill != null) cartPill.repaint();
        cards.show(this, HOME);
    }

    // ------------------------------------------------------------------ overview

    private JComponent buildHome() {
        JPanel page = new JPanel(new BorderLayout(0, 22));
        page.setBackground(Theme.CREAM);
        page.setBorder(new EmptyBorder(25, 45, 25, 40));
        page.add(header("MY ACTIVITY", null), BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(balanceBanner());
        body.add(Box.createVerticalStrut(28));

        JLabel history = new JLabel("ACTIVITY HISTORY");
        history.setFont(new Font(Font.MONOSPACED, Font.BOLD, 15));
        history.setForeground(Color.BLACK);
        history.setAlignmentX(LEFT_ALIGNMENT);
        body.add(history);
        body.add(Box.createVerticalStrut(10));
        body.add(historyRow(Kind.ACCOUNT, "Account Activity", "Login And Logout Records", PINK_TILE));
        body.add(Box.createVerticalStrut(14));
        body.add(historyRow(Kind.TOKEN, "Token Activity", "Earned, Spent And Balance.", GOLD_TILE));
        body.add(Box.createVerticalStrut(14));
        body.add(historyRow(Kind.PURCHASE, "Purchase Activity", "Orders And Purchase Records", PINK_TILE));

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(body, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(holder);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        page.add(scroll, BorderLayout.CENTER);
        return page;
    }

    private JPanel header(String titleText, Runnable onBack) {
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        left.setOpaque(false);
        if (onBack != null) left.add(FanMerchandisePanel.backArrow(onBack));
        JLabel title = new JLabel(titleText);
        title.setFont(Theme.TITLE.deriveFont(20f));
        title.setForeground(Color.BLACK);
        left.add(title);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);
        CartPill pill = new CartPill();
        if (cartPill == null) cartPill = pill;
        right.add(pill);
        right.add(new ProfileBadge(fan.getUsername()));

        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.add(left, BorderLayout.WEST);
        row.add(right, BorderLayout.EAST);
        return row;
    }

    private JComponent balanceBanner() {
        Theme.Card banner = new Theme.Card(Theme.MAROON, 6);
        banner.setLayout(new BorderLayout(26, 0));
        banner.setBorder(new EmptyBorder(20, 18, 20, 24));
        banner.setAlignmentX(LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 116));
        banner.setPreferredSize(new Dimension(600, 116));

        JComponent coin = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int d = Math.min(getWidth(), getHeight()) - 2;
                g2.setColor(new Color(0x5E, 0x1E, 0x1E));
                g2.fillOval(0, 0, d, d);
                g2.setColor(COIN_RING);
                g2.setStroke(new BasicStroke(2.4f));
                g2.drawOval(2, 2, d - 4, d - 4);
                drawStack(g2, d / 2, d / 2, 26, COIN_FILL);
                g2.dispose();
            }
        };
        coin.setPreferredSize(new Dimension(66, 66));
        JPanel coinWrap = new JPanel(new GridBagLayout());
        coinWrap.setOpaque(false);
        coinWrap.add(coin);

        JLabel caption = new JLabel("YOUR TOKEN BALANCE");
        caption.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        caption.setForeground(Theme.INK);
        balance.setFont(new Font("Segoe UI", Font.PLAIN, 44));
        balance.setForeground(Theme.INK);
        JLabel unit = new JLabel("tokens");
        unit.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        unit.setForeground(Theme.INK);
        JPanel amount = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        amount.setOpaque(false);
        amount.add(balance);
        amount.add(Box.createHorizontalStrut(14));
        amount.add(unit);
        caption.setAlignmentX(LEFT_ALIGNMENT);
        amount.setAlignmentX(LEFT_ALIGNMENT);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(caption);
        text.add(amount);
        JPanel textWrap = new JPanel(new GridBagLayout());
        textWrap.setOpaque(false);
        textWrap.add(text);

        banner.add(coinWrap, BorderLayout.WEST);
        JPanel west = new JPanel(new BorderLayout());
        west.setOpaque(false);
        west.add(textWrap, BorderLayout.WEST);
        banner.add(west, BorderLayout.CENTER);
        return banner;
    }

    /** Light card row: coloured icon tile, title + caption, and a ">" chevron. */
    private JComponent historyRow(Kind kind, String title, String caption, Color tile) {
        JPanel row = new JPanel(new BorderLayout(22, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel() ? new Color(0xF3, 0xEE, 0xE2) : ROW_FILL);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 6, 6);
                g2.setColor(ROW_LINE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 6, 6);
                g2.dispose();
            }
            private boolean getModel() { return Boolean.TRUE.equals(getClientProperty("hover")); }
        };
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(18, 24, 18, 30));
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
        row.setPreferredSize(new Dimension(600, 108));
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JComponent icon = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(tile);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                int cx = getWidth() / 2, cy = getHeight() / 2;
                g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                if (kind == Kind.TOKEN) {
                    drawStack(g2, cx, cy, 22, GOLD);
                } else if (kind == Kind.ACCOUNT) {
                    g2.setColor(Theme.MAROON);
                    g2.drawOval(cx - 6, cy - 12, 12, 12);
                    g2.drawRoundRect(cx - 10, cy + 2, 20, 11, 9, 9);
                } else {
                    g2.setColor(Theme.MAROON);
                    g2.drawRoundRect(cx - 10, cy - 6, 20, 18, 5, 5);
                    g2.drawArc(cx - 5, cy - 13, 10, 12, 0, 180);
                    g2.fillOval(cx - 5, cy - 1, 2, 2);
                    g2.fillOval(cx + 3, cy - 1, 2, 2);
                }
                g2.dispose();
            }
        };
        icon.setPreferredSize(new Dimension(54, 54));
        JPanel iconWrap = new JPanel(new GridBagLayout());
        iconWrap.setOpaque(false);
        iconWrap.add(icon);

        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.BOLD, 15));
        t.setForeground(Color.BLACK);
        JLabel c = new JLabel(caption);
        c.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        c.setForeground(new Color(0x33, 0x33, 0x33));
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(t);
        text.add(Box.createVerticalStrut(8));
        text.add(c);
        JPanel textWrap = new JPanel(new GridBagLayout());
        textWrap.setOpaque(false);
        textWrap.add(text);
        JPanel textLeft = new JPanel(new BorderLayout());
        textLeft.setOpaque(false);
        textLeft.add(textWrap, BorderLayout.WEST);

        JComponent chevron = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.BLACK);
                g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int cx = getWidth() / 2, cy = getHeight() / 2;
                g2.drawLine(cx - 2, cy - 5, cx + 3, cy);
                g2.drawLine(cx + 3, cy, cx - 2, cy + 5);
                g2.dispose();
            }
        };
        chevron.setPreferredSize(new Dimension(16, 16));
        JPanel chevWrap = new JPanel(new GridBagLayout());
        chevWrap.setOpaque(false);
        chevWrap.add(chevron);

        row.add(iconWrap, BorderLayout.WEST);
        row.add(textLeft, BorderLayout.CENTER);
        row.add(chevWrap, BorderLayout.EAST);
        row.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { openList(kind, title); }
            @Override public void mouseEntered(MouseEvent e) { row.putClientProperty("hover", true); row.repaint(); }
            @Override public void mouseExited(MouseEvent e) { row.putClientProperty("hover", false); row.repaint(); }
        });
        return row;
    }

    // ------------------------------------------------------------- records list

    private static final String[] TIMEFRAMES = {"Today", "Last 7 Days", "Last 30 Days", "All Time"};
    private static final Color GREEN = new Color(0x2E, 0x7D, 0x32);
    private static final Color GREEN_PILL = new Color(0xB9, 0xE0, 0xA5);
    private static final Color RED_PILL = new Color(0xF4, 0xB4, 0xB4);
    private static final Color RED_TEXT = new Color(0xA3, 0x1F, 0x1F);
    private static final Color GREEN_TEXT = new Color(0x2F, 0x5E, 0x1E);
    private static final java.time.format.DateTimeFormatter WHEN =
            java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy • h:mm a", java.util.Locale.US);

    private void openList(Kind kind, String title) {
        String caption = kind == Kind.ACCOUNT ? "Login And Logout Records"
                : kind == Kind.TOKEN ? "Earned, Spent And Balance." : "Orders And Purchase Records";
        String listTitle = kind == Kind.ACCOUNT ? "Login/Logout History"
                : kind == Kind.TOKEN ? "Token History" : "Order History";

        JPanel page = new JPanel(new BorderLayout(0, 18));
        page.setBackground(Theme.CREAM);
        page.setBorder(new EmptyBorder(25, 45, 25, 40));

        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        JPanel head = header("MY ACTIVITY", () -> cards.show(this, HOME));
        head.setAlignmentX(LEFT_ALIGNMENT);
        north.add(head);
        north.add(Box.createVerticalStrut(18));
        JComponent sh = sectionHeading(kind, title.toUpperCase(), caption);
        sh.setAlignmentX(LEFT_ALIGNMENT);
        north.add(sh);
        page.add(north, BorderLayout.NORTH);

        // card: timeframe bar on top, list title, then the rows
        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        JComboBox<String> timeframe = new JComboBox<>(TIMEFRAMES);
        timeframe.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        timeframe.setPreferredSize(new Dimension(130, 26));
        timeframe.setFocusable(false);
        Runnable fill = () -> fillRows(kind, rows, (String) timeframe.getSelectedItem());
        timeframe.addActionListener(e -> fill.run());

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        bar.setOpaque(true);
        bar.setBackground(new Color(0xF4, 0xF1, 0xE6));
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ROW_LINE), new EmptyBorder(10, 6, 10, 6)));
        JLabel tf = new JLabel("Timeframe");
        tf.setFont(new Font("Segoe UI", Font.BOLD, 12));
        bar.add(tf);
        bar.add(timeframe);

        JLabel lt = new JLabel(listTitle);
        lt.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lt.setForeground(Color.BLACK);
        lt.setBorder(new EmptyBorder(14, 18, 6, 18));

        JPanel inner = new JPanel(new BorderLayout());
        inner.setOpaque(false);
        inner.setBorder(new EmptyBorder(0, 18, 14, 18));
        inner.add(rows, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(inner);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(bar, BorderLayout.NORTH);
        top.add(lt, BorderLayout.SOUTH);

        JPanel card = new JPanel(new BorderLayout()) {
            @Override protected void paintBorder(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(ROW_LINE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.dispose();
            }
        };
        card.setBackground(ROW_FILL);
        card.setBorder(new EmptyBorder(1, 1, 1, 1));
        card.add(top, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        page.add(card, BorderLayout.CENTER);

        fill.run();
        listHolder.removeAll();
        listHolder.add(page, BorderLayout.CENTER);
        listHolder.revalidate();
        listHolder.repaint();
        cards.show(this, LIST);
    }

    /** Big icon tile + "ACCOUNT ACTIVITY" + caption, like the mockups. */
    private JComponent sectionHeading(Kind kind, String title, String caption) {
        Color tile = kind == Kind.TOKEN ? GOLD_TILE : PINK_TILE;
        JComponent icon = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(tile);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                paintKindIcon(g2, kind, getWidth() / 2, getHeight() / 2, kind == Kind.TOKEN ? GOLD : Theme.MAROON);
                g2.dispose();
            }
        };
        icon.setPreferredSize(new Dimension(46, 46));
        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.BOLD, 20));
        t.setForeground(Color.BLACK);
        JLabel c = new JLabel(caption);
        c.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        c.setForeground(new Color(0x33, 0x33, 0x33));
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(t);
        text.add(c);
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        row.setOpaque(false);
        row.add(icon);
        row.add(text);
        return row;
    }

    private static boolean inTimeframe(java.time.LocalDateTime at, String frame) {
        if (at == null || "All Time".equals(frame)) return true;
        java.time.LocalDate today = java.time.LocalDate.now();
        java.time.LocalDate day = at.toLocalDate();
        if ("Today".equals(frame)) return day.equals(today);
        int days = "Last 7 Days".equals(frame) ? 6 : 29;
        return !day.isBefore(today.minusDays(days));
    }

    private static java.time.LocalDateTime parse(String iso) {
        try { return iso == null || iso.isEmpty() ? null : java.time.LocalDateTime.parse(iso); }
        catch (Exception e) { return null; }
    }

    private void fillRows(Kind kind, JPanel rows, String frame) {
        rows.removeAll();
        try {
            if (kind == Kind.ACCOUNT) fillAccount(rows, frame);
            else if (kind == Kind.TOKEN) fillTokens(rows, frame);
            else fillPurchases(rows, frame);
        } catch (SQLException ex) {
            rows.add(muted("Could not load your activity: " + ex.getMessage()));
        }
        if (rows.getComponentCount() == 0) rows.add(muted("No records for this timeframe."));
        rows.revalidate();
        rows.repaint();
    }

    // ---- account: green tile, Login/Logout, date, "Successful"
    private void fillAccount(JPanel rows, String frame) throws SQLException {
        SinglyLinkedList list = new ActivityDAO().forUser(fan.getUserId(),
                ActivityDAO.LOGIN, ActivityDAO.LOGOUT, ActivityDAO.REGISTER);
        for (int i = 0; i < list.size(); i++) {
            String[] r = (String[]) list.get(i);
            if (!inTimeframe(parse(r[3]), frame)) continue;
            String what = ActivityDAO.LOGIN.equals(r[1]) ? "Login"
                    : ActivityDAO.LOGOUT.equals(r[1]) ? "Logout" : "Account Created";
            JPanel row = new JPanel(new GridLayout(1, 3, 12, 0));
            row.setOpaque(false);
            JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
            left.setOpaque(false);
            left.add(greenTile());
            JLabel name = new JLabel(what);
            name.setFont(new Font("Segoe UI", Font.BOLD, 13));
            left.add(name);
            row.add(left);
            row.add(cell(r[0], SwingConstants.CENTER));
            JPanel pill = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            pill.setOpaque(false);
            pill.add(new Pill("Successful", GREEN_PILL, GREEN_TEXT));
            row.add(pill);
            addRow(rows, row, 64);
        }
    }

    // ---- tokens: Date & Time | Type pill | Details | Amount | Balance
    private void fillTokens(JPanel rows, String frame) throws SQLException {
        SinglyLinkedList list = new ActivityDAO().forUser(fan.getUserId(), ActivityDAO.TOKENS);
        int balance = fan.getTokens();   // newest row ends at the current balance; walk back from there
        JPanel head = tokenRow(bold("Date & Time"), bold("Type"), bold("Details"), bold("Amount"), bold("Balance"));
        addRow(rows, head, 44);
        int shown = 0;
        for (int i = 0; i < list.size(); i++) {
            String[] r = (String[]) list.get(i);
            int amount = amountOf(r[2]);
            int after = balance;
            balance -= amount;
            if (!inTimeframe(parse(r[3]), frame)) continue;
            boolean spent = amount < 0;
            JPanel typeCell = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
            typeCell.setOpaque(false);
            typeCell.add(spent ? new Pill("Spent", RED_PILL, RED_TEXT) : new Pill("Earned", GREEN_PILL, GREEN_TEXT));
            addRow(rows, tokenRow(cell(r[0], SwingConstants.CENTER), typeCell,
                    cell(tokenDetails(r[2]), SwingConstants.CENTER),
                    cell((amount > 0 ? "+" : "") + amount, SwingConstants.CENTER),
                    cell(String.valueOf(after), SwingConstants.CENTER)), 52);
            shown++;
        }
        if (shown == 0) rows.removeAll();
    }

    private static JPanel tokenRow(JComponent a, JComponent b, JComponent c, JComponent d, JComponent e) {
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.gridy = 0;
        double[] w = {0.24, 0.14, 0.32, 0.15, 0.15};
        JComponent[] cells = {a, b, c, d, e};
        for (int i = 0; i < cells.length; i++) {
            g.gridx = i;
            g.weightx = w[i];
            cells[i].setPreferredSize(new Dimension(10, cells[i].getPreferredSize().height));
            row.add(cells[i], g);
        }
        return row;
    }

    /** "+5" / "-5" taken from texts like "earned +5 login tokens". */
    private static int amountOf(String details) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("([+-])\\s*(\\d+)").matcher(details == null ? "" : details);
        if (!m.find()) return 0;
        int n = Integer.parseInt(m.group(2));
        return "-".equals(m.group(1)) ? -n : n;
    }

    /** "earned +5 login tokens" -> "Login Bonus", "spent -5 tokens supporting Crimson" -> "Supported Team Crimson". */
    private static String tokenDetails(String details) {
        if (details == null) return "";
        if (details.contains("login")) return "Login Bonus";
        int i = details.indexOf("supporting ");
        if (i >= 0) return "Supported Team " + details.substring(i + "supporting ".length());
        return details;
    }

    // ---- purchases: picture | team, product (xN), price | order no + date | Completed
    private void fillPurchases(JPanel rows, String frame) throws SQLException {
        java.util.List<Object[]> items = new dao.merchandise.OrderDAO().itemsForUser(fan.getUserId());
        for (Object[] it : items) {
            java.time.LocalDateTime at = (java.time.LocalDateTime) it[1];
            if (!inTimeframe(at, frame)) continue;
            JPanel row = new JPanel(new BorderLayout(16, 0));
            row.setOpaque(false);

            gui.merch.ProductImage img = new gui.merch.ProductImage(8);
            img.setPath((String) it[6]);
            img.setPreferredSize(new Dimension(62, 62));
            JPanel imgWrap = new JPanel(new GridBagLayout());
            imgWrap.setOpaque(false);
            imgWrap.add(img);

            JLabel team = new JLabel(it[2] == null ? "Team" : "Team " + it[2]);
            team.setFont(new Font("Segoe UI", Font.BOLD, 13));
            JLabel prod = new JLabel(it[3] + " (x" + it[4] + ")");
            prod.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            prod.setForeground(Theme.MAROON);
            JLabel price = new JLabel(gui.merch.Money.format((java.math.BigDecimal) it[5]));
            price.setFont(new Font("Segoe UI", Font.BOLD, 12));
            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            text.add(team);
            text.add(prod);
            text.add(price);
            JPanel textWrap = new JPanel(new GridBagLayout());
            textWrap.setOpaque(false);
            textWrap.add(text);
            JPanel left = new JPanel(new BorderLayout(14, 0));
            left.setOpaque(false);
            left.add(imgWrap, BorderLayout.WEST);
            left.add(textWrap, BorderLayout.CENTER);

            int year = at.getYear();
            JLabel no = new JLabel(String.format("Order #ES-%d-%05d", year, (Integer) it[0]), SwingConstants.RIGHT);
            no.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            no.setForeground(Theme.TEXT_MUTED);
            JLabel when = new JLabel(at.format(WHEN), SwingConstants.RIGHT);
            when.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            when.setForeground(Theme.TEXT_MUTED);
            JPanel meta = new JPanel(new GridLayout(2, 1));
            meta.setOpaque(false);
            meta.add(no);
            meta.add(when);
            JPanel metaWrap = new JPanel(new GridBagLayout());
            metaWrap.setOpaque(false);
            metaWrap.add(meta);

            JPanel pillWrap = new JPanel(new GridBagLayout());
            pillWrap.setOpaque(false);
            pillWrap.add(new Pill("Completed", GREEN_PILL, GREEN_TEXT));

            JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 22, 0));
            right.setOpaque(false);
            right.add(metaWrap);
            right.add(pillWrap);

            row.add(left, BorderLayout.WEST);
            row.add(right, BorderLayout.EAST);
            addRow(rows, row, 84);
        }
    }

    private static void addRow(JPanel rows, JPanel row, int height) {
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xE2, 0xDA, 0xCF)), new EmptyBorder(8, 4, 8, 4)));
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        row.setPreferredSize(new Dimension(500, height));
        rows.add(row);
    }

    private static JLabel cell(String text, int align) {
        JLabel l = new JLabel(text, align);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        l.setForeground(Color.BLACK);
        return l;
    }

    private static JLabel bold(String text) {
        JLabel l = cell(text, SwingConstants.CENTER);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        return l;
    }

    private static JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.BASE);
        l.setForeground(Theme.TEXT_MUTED);
        l.setBorder(new EmptyBorder(10, 4, 10, 4));
        return l;
    }

    /** Green rounded square with a white person outline (account rows). */
    private static JComponent greenTile() {
        JComponent t = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(GREEN);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(1.4f));
                int cx = getWidth() / 2, cy = getHeight() / 2;
                g2.drawOval(cx - 5, cy - 10, 10, 10);
                g2.drawRoundRect(cx - 9, cy + 2, 18, 9, 8, 8);
                g2.dispose();
            }
        };
        t.setPreferredSize(new Dimension(38, 38));
        return t;
    }

    /** Small rounded status pill ("Successful", "Earned", "Spent", "Completed"). */
    private static class Pill extends JLabel {
        private final Color fill;
        Pill(String text, Color fill, Color fg) {
            super(text, SwingConstants.CENTER);
            this.fill = fill;
            setFont(new Font("Segoe UI", Font.BOLD, 11));
            setForeground(fg);
            setBorder(new EmptyBorder(3, 14, 3, 14));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Shared icon drawing for the overview rows and the section headings. */
    private static void paintKindIcon(Graphics2D g2, Kind kind, int cx, int cy, Color c) {
        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (kind == Kind.TOKEN) {
            drawStack(g2, cx, cy, 20, c);
        } else if (kind == Kind.ACCOUNT) {
            g2.setColor(c);
            g2.drawOval(cx - 6, cy - 12, 12, 12);
            g2.drawRoundRect(cx - 10, cy + 2, 20, 11, 9, 9);
        } else {
            g2.setColor(c);
            g2.drawRoundRect(cx - 10, cy - 6, 20, 18, 5, 5);
            g2.drawArc(cx - 5, cy - 13, 10, 12, 0, 180);
            g2.fillOval(cx - 5, cy - 1, 2, 2);
            g2.fillOval(cx + 3, cy - 1, 2, 2);
        }
    }

    // ------------------------------------------------------------------ widgets

    /** Three stacked coin ellipses centred on (cx, cy), w px wide. */
    private static void drawStack(Graphics2D g2, int cx, int cy, int w, Color color) {
        int h = w / 3, x = cx - w / 2, top = cy - h - 2;
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.8f));
        g2.drawOval(x, top, w, h);
        g2.drawArc(x, top + h * 2 / 3, w, h, 180, 180);
        g2.drawArc(x, top + h * 4 / 3, w, h, 180, 180);
        Path2D side = new Path2D.Float();
        side.moveTo(x, top + h / 2f);
        side.lineTo(x, top + h * 1.85f);
        side.moveTo(x + w, top + h / 2f);
        side.lineTo(x + w, top + h * 1.85f);
        g2.draw(side);
    }

    /** Outlined "Cart (n)" pill like the mockup; opens the cart. */
    private class CartPill extends JButton {
        CartPill() {
            setPreferredSize(new Dimension(88, 26));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setToolTipText("View cart");
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addActionListener(e -> openCart.run());
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth() - 1, h = getHeight() - 1;
            if (getModel().isRollover()) {
                g2.setColor(new Color(0xF3, 0xE6, 0xE0));
                g2.fillRoundRect(0, 0, w, h, h, h);
            }
            g2.setColor(Theme.MAROON_LIGHT);
            g2.drawRoundRect(0, 0, w, h, h, h);

            // cart outline
            g2.setColor(Color.DARK_GRAY);
            g2.setStroke(new BasicStroke(1.1f));
            int cy = h / 2;
            g2.drawLine(8, cy - 5, 11, cy - 5);
            g2.drawLine(11, cy - 5, 14, cy + 3);
            g2.drawLine(14, cy + 3, 23, cy + 3);
            g2.drawLine(23, cy + 3, 25, cy - 3);
            g2.drawLine(25, cy - 3, 12, cy - 3);
            g2.drawOval(14, cy + 5, 2, 2);
            g2.drawOval(21, cy + 5, 2, 2);

            g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            g2.setColor(Color.BLACK);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString("Cart", 33, cy + fm.getAscent() / 2 - 1);

            String n = String.valueOf(merch.getCart().totalQuantity());
            int d = Math.max(16, fm.stringWidth(n) + 8);
            int bx = w - d - 6, by = (h - 16) / 2;
            g2.setColor(Theme.MAROON);
            g2.fillRoundRect(bx, by, d, 16, 16, 16);
            g2.setColor(Color.WHITE);
            g2.drawString(n, bx + (d - fm.stringWidth(n)) / 2, by + 8 + fm.getAscent() / 2 - 1);
            g2.dispose();
        }
    }
}