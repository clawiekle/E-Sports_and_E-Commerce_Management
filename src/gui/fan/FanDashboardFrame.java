package gui.fan;

import model.Fan;
import gui.fan.tournament.FanTournamentPanel;

import javax.swing.*;
import java.awt.*;

/**
 * Minimal Fan Portal shell (sidebar + welcome + token card) so the new flow runs end to end.
 * If you already have your own fan dashboard, skip this file and just call
 * TokenRewardOverlay.show(yourFrame, amount, yourRefreshMethod) from it.
 */
public class FanDashboardFrame extends JFrame {

    private static final Color SIDEBAR = new Color(48, 10, 18);
    private static final Color CONTENT = new Color(250, 242, 225);
    private static final Color CARD = new Color(236, 228, 210);
    private static final Color INK = new Color(30, 22, 20);

    private final Fan fan;
    private final Runnable onLogout;
    private final JLabel tokensValue = new JLabel("0", SwingConstants.CENTER);
    private final FanTournamentPanel tournamentPanel;

    public FanDashboardFrame(Fan fan, Runnable onLogout, FanTournamentPanel tournamentPanel) {
        super("E-SPORTS - Fan Portal");
        this.fan = fan;
        this.onLogout = onLogout;
        this.tournamentPanel = tournamentPanel;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1120, 700);
        setMinimumSize(new Dimension(960, 620));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(buildSidebar(), BorderLayout.WEST);
        add(buildContent(), BorderLayout.CENTER);
        refreshTokens();
    }

    /** Darkens the dashboard and shows the "+N Tokens" popup; the X reveals the dashboard again. */
    public void showTokenReward(int amount) {
        TokenRewardOverlay.show(this, amount, this::refreshTokens);
    }

    public void refreshTokens() {
        tokensValue.setText(String.valueOf(fan.getTokens()));
    }

    // ---------------------------------------------------------------- layout

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setBackground(SIDEBAR);
        sidebar.setPreferredSize(new Dimension(230, 0));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(BorderFactory.createEmptyBorder(24, 16, 24, 16));

        JLabel brand = new JLabel("E-SPORTS");
        brand.setFont(new Font("Segoe UI", Font.BOLD, 24));
        brand.setForeground(CONTENT);
        JLabel portal = new JLabel("FAN PORTAL");
        portal.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        portal.setForeground(CONTENT);
        sidebar.add(brand);
        sidebar.add(portal);
        sidebar.add(Box.createVerticalStrut(28));

        sidebar.add(navItem("Dashboard", true));
        sidebar.add(Box.createVerticalStrut(6));
        sidebar.add(navItem("Tournament", false));
        sidebar.add(Box.createVerticalStrut(6));
        sidebar.add(navItem("Merchandise", false));
        sidebar.add(Box.createVerticalStrut(6));
        sidebar.add(navItem("My Activity", false));
        sidebar.add(Box.createVerticalGlue());

        JLabel logout = navItem("Logout", false);
        logout.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                dispose();
                onLogout.run();
            }
        });
        sidebar.add(logout);
        return sidebar;
    }

    private JLabel navItem(String text, boolean selected) {
        JLabel item = new JLabel(text) {
            @Override protected void paintComponent(Graphics g) {
                if (selected) {
                    g.setColor(new Color(255, 255, 255, 25));
                    g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                }
                super.paintComponent(g);
            }
        };
        item.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        item.setForeground(CONTENT);
        item.setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        item.setAlignmentX(Component.LEFT_ALIGNMENT);
        item.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return item;
    }

    private JPanel buildContent() {
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(CONTENT);
        content.setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel welcome = new JLabel("WELCOME, FAN!");
        welcome.setFont(new Font("Segoe UI", Font.BOLD, 26));
        welcome.setForeground(INK);
        JLabel tagline = new JLabel("Stay Updated, Support Your Team, And Be Part Of The Action!");
        tagline.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
        tagline.setForeground(new Color(90, 80, 72));
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(welcome);
        titles.add(tagline);
        header.add(titles, BorderLayout.WEST);

        JLabel user = new JLabel(fan.getUsername());
        user.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        user.setForeground(INK);
        header.add(user, BorderLayout.EAST);
        content.add(header, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(1, 3, 18, 0));
        cards.setOpaque(false);
        cards.setBorder(BorderFactory.createEmptyBorder(26, 0, 0, 0));
        cards.setPreferredSize(new Dimension(10, 130));
        tokensValue.setFont(new Font(Font.MONOSPACED, Font.BOLD, 26));
        cards.add(statCard("Available Tokens", tokensValue, "Use Tokens To Support Your Team"));
        cards.add(statCard("Merch Ordered", staticValue("--"), "No Merch Ordered Yet."));
        cards.add(statCard("My Support", staticValue("--"), "No Teams Supported Yet."));

        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.add(cards, BorderLayout.NORTH);
        content.add(north, BorderLayout.CENTER);
        return content;
    }

    private JLabel staticValue(String text) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(new Font(Font.MONOSPACED, Font.BOLD, 26));
        return l;
    }

    private JPanel statCard(String title, JLabel value, String note) {
        JPanel card = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(14, 12, 12, 12));

        JLabel t = new JLabel(title, SwingConstants.CENTER);
        t.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        t.setForeground(INK);
        value.setForeground(INK);
        JLabel n = new JLabel(note, SwingConstants.CENTER);
        n.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 9));
        n.setForeground(new Color(110, 100, 90));

        card.add(t, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        card.add(n, BorderLayout.SOUTH);
        return card;
    }
}
