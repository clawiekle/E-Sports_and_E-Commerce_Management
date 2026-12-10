package gui.fan.tournament;

import database.TeamManagementDAO;
import gui.Theme;
import gui.merch.ProfileBadge;
import gui.team.TeamLogo;
import model.Fan;
import model.Team;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.function.Consumer;

/**
 * Fan "Team Details" screen, opened by clicking a team in a tournament's Teams tab.
 * Header: back arrow, title, profile. Maroon banner with the team logo, name and a
 * "Support Team" button (opens that team's merchandise). Below it the team roster.
 */
public class FanTeamDetailsPanel extends JPanel {

    private static final Color CARD_FILL = new Color(0xDC, 0xDB, 0xD7);
    private static final Color PHOTO_FILL = new Color(0xC9, 0xC8, 0xC4);
    private static final Color HEART_RED = new Color(0xE5, 0x39, 0x35);
    private static final Color GOLD = new Color(0xF2, 0xC1, 0x4E);
    public static final int SUPPORT_COST = 5;

    /** Teams each fan has supported (userId -> teamIds), kept for the session. */
    private static final Map<Integer, Set<Integer>> SUPPORTED = new HashMap<>();

    private final Fan fan;

    public FanTeamDetailsPanel(Fan fan, Team team, Runnable onBack, Consumer<Team> onSupport) {
        this(fan, team, loadPlayers(team), onBack, onSupport);
    }

    /** Package-private so the layout can be built from plain data. */
    FanTeamDetailsPanel(Fan fan, Team team, List<String> players, Runnable onBack, Consumer<Team> onSupport) {
        this.fan = fan;
        setLayout(new BorderLayout(0, 18));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(25, 25, 25, 25));

        // header
        FanTournamentUI.BackArrow back = new FanTournamentUI.BackArrow();
        back.addActionListener(e -> onBack.run());
        JLabel title = new JLabel("Team Details");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(Color.BLACK);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        left.setOpaque(false);
        left.add(back);
        left.add(title);
        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.add(left, BorderLayout.WEST);
        titleRow.add(new ProfileBadge(fan.getUsername()), BorderLayout.EAST);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(titleRow);
        top.add(Box.createVerticalStrut(18));
        JComponent banner = buildBanner(team, onSupport);
        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(banner);
        add(top, BorderLayout.NORTH);

        // roster
        JLabel heading = new JLabel("Team Roster");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 18));
        heading.setForeground(Color.BLACK);
        heading.setBorder(new EmptyBorder(14, 4, 8, 0));
        JSeparator line = new JSeparator();
        line.setForeground(FanTournamentUI.GRID_GRAY);
        JPanel headingBox = new JPanel(new BorderLayout());
        headingBox.setOpaque(false);
        headingBox.add(heading, BorderLayout.CENTER);
        headingBox.add(line, BorderLayout.SOUTH);

        // five equal columns that share the available width, so a full roster of 5 always fits
        JPanel grid = new JPanel(new GridLayout(0, 5, 14, 14));
        grid.setOpaque(false);
        for (String p : players) grid.add(new PlayerCard(p));
        for (int i = players.size(); i < 5 && !players.isEmpty(); i++) {
            JPanel filler = new JPanel();
            filler.setOpaque(false);
            grid.add(filler);              // keeps cards the same size when the roster is short
        }
        JPanel cards = new JPanel(new BorderLayout());
        cards.setOpaque(false);
        cards.setBorder(new EmptyBorder(14, 0, 0, 0));
        if (players.isEmpty()) cards.add(FanTournamentUI.message("No players have been added to this team yet."), BorderLayout.NORTH);
        else cards.add(grid, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.add(headingBox, BorderLayout.NORTH);
        center.add(cards, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
    }

    private static List<String> loadPlayers(Team team) {
        try {
            TeamManagementDAO.TeamData data = new TeamManagementDAO().getById(team.getTeamID());
            if (data != null) return data.players;
        } catch (SQLException ignored) {
            // fall through to the single player stored on the team itself
        }
        List<String> fallback = new ArrayList<>();
        if (team.getPlayerName() != null && !team.getPlayerName().trim().isEmpty()) fallback.add(team.getPlayerName());
        return fallback;
    }

    // ------------------------------------------------------------------ banner

    private JComponent buildBanner(Team team, Consumer<Team> onSupport) {
        Theme.Card banner = new Theme.Card(Theme.MAROON, 10);
        banner.setLayout(new BorderLayout(16, 0));
        banner.setBorder(new EmptyBorder(12, 18, 12, 18));
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));
        banner.setPreferredSize(new Dimension(10, 84));

        JLabel caption = new JLabel("Team Name");
        caption.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        caption.setForeground(Theme.INK);
        JLabel name = new JLabel(team.getTeamName() == null ? "" : team.getTeamName().toUpperCase());
        name.setFont(new Font("Segoe UI", Font.BOLD, 26));
        name.setForeground(Theme.INK);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(caption);
        text.add(name);
        JPanel textWrap = new JPanel(new GridBagLayout());
        textWrap.setOpaque(false);
        textWrap.add(text);

        JPanel logoWrap = new JPanel(new GridBagLayout());
        logoWrap.setOpaque(false);
        logoWrap.add(new TeamLogo(team, 56));

        JPanel leftSide = new JPanel(new BorderLayout(14, 0));
        leftSide.setOpaque(false);
        leftSide.add(logoWrap, BorderLayout.WEST);
        leftSide.add(textWrap, BorderLayout.CENTER);

        SupportButton support = new SupportButton();
        support.setSupported(isSupported(team));
        support.addActionListener(e -> supportTeam(team, support));
        JPanel supportWrap = new JPanel(new GridBagLayout());
        supportWrap.setOpaque(false);
        supportWrap.add(support);

        banner.add(leftSide, BorderLayout.WEST);
        banner.add(supportWrap, BorderLayout.EAST);
        return banner;
    }

    /** Read from the database, so a support is remembered after the program closes. */
    private boolean isSupported(Team team) {
        try {
            return new database.FanSupportDAO().isSupported(fan.getUserId(), team.getTeamID());
        } catch (SQLException ex) {
            Set<Integer> set = SUPPORTED.get(fan.getUserId());   // fall back to this session's memory
            return set != null && set.contains(team.getTeamID());
        }
    }

    /** Spends 5 tokens, turns the heart red and shows the "Team Supported!" popup. */
    private void supportTeam(Team team, SupportButton button) {
        if (isSupported(team)) return;               // one support per team
        database.UserDAO users = new database.UserDAO();
        try {
            int balance = users.getTokens(fan.getUserId());
            if (balance < SUPPORT_COST) {
                gui.CenterNotice.show(this, "You need " + SUPPORT_COST + " tokens to support a team. "
                        + "You have " + balance + ".");
                return;
            }
            users.addTokens(fan.getUserId(), -SUPPORT_COST);
            fan.setTokens(users.getTokens(fan.getUserId()));
            new database.FanSupportDAO().add(fan.getUserId(), team.getTeamID());   // shows on the fan dashboard
            new database.ActivityDAO().logUserQuietly(fan, database.ActivityDAO.TOKENS,
                    "spent -" + SUPPORT_COST + " tokens supporting " + team.getTeamName());
        } catch (SQLException ex) {
            gui.CenterNotice.show(this, "Database error: " + ex.getMessage());
            return;
        }
        SUPPORTED.computeIfAbsent(fan.getUserId(), k -> new HashSet<>()).add(team.getTeamID());
        button.setSupported(true);
        JFrame frame = (JFrame) SwingUtilities.getWindowAncestor(this);
        if (frame != null) SupportedOverlay.show(frame, team.getTeamName(), SUPPORT_COST);
    }

    /** Cream-outlined "heart  Support Team" button; after supporting the heart is filled red. */
    private static class SupportButton extends JButton {
        private boolean supported;

        void setSupported(boolean supported) {
            this.supported = supported;
            setText(supported ? "Supported" : "Support Team");
            setCursor(Cursor.getPredefinedCursor(supported ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
            setToolTipText(supported ? "You support this team" : "Support this team for " + SUPPORT_COST + " tokens");
            repaint();
        }

        SupportButton() {
            super("Support Team");
            setFont(new Font("Segoe UI", Font.PLAIN, 12));
            setForeground(Theme.INK);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(6, 34, 6, 16));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (supported) {
                g2.setColor(Theme.INK);                  // cream pill, like the mockup
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                setForeground(Theme.MAROON);
            } else {
                if (getModel().isRollover()) {
                    g2.setColor(Theme.MAROON_LIGHT);
                    g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                }
                setForeground(Theme.INK);
            }
            g2.setColor(Theme.INK);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            java.awt.geom.Path2D.Float heart = heart(12, getHeight() / 2 - 6, 13);
            if (supported) {
                g2.setColor(HEART_RED);
                g2.fill(heart);
            } else {
                g2.setColor(Theme.INK);
                g2.draw(heart);
            }
            g2.dispose();
            super.paintComponent(g);
        }

        /** Heart made of two arcs and a point, w px wide. */
        private static java.awt.geom.Path2D.Float heart(int x, int y, int w) {
            java.awt.geom.Path2D.Float p = new java.awt.geom.Path2D.Float();
            float h = w * 0.9f;
            p.moveTo(x + w / 2f, y + h);
            p.curveTo(x - w * 0.25f, y + h * 0.45f, x + w * 0.1f, y - h * 0.2f, x + w / 2f, y + h * 0.28f);
            p.curveTo(x + w * 0.9f, y - h * 0.2f, x + w * 1.25f, y + h * 0.45f, x + w / 2f, y + h);
            p.closePath();
            return p;
        }
    }

    // ------------------------------------------------------------------ roster

    /** Grey card: circle with the player's initials (no profile photos yet), then the name. */
    private static class PlayerCard extends Theme.Card {
        PlayerCard(String playerName) {
            super(CARD_FILL, 8);
            final String shown = playerName == null ? "" : playerName.trim();
            final String initials = initials(shown);
            setLayout(new BorderLayout(0, 8));
            setBorder(new EmptyBorder(10, 10, 12, 10));
            setPreferredSize(new Dimension(120, 180));
            setMinimumSize(new Dimension(90, 160));

            JComponent photo = new JComponent() {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setColor(PHOTO_FILL);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                    int d = Math.min(getWidth(), getHeight()) - 24;
                    int cx = (getWidth() - d) / 2, cy = (getHeight() - d) / 2;
                    g2.setColor(Theme.MAROON);
                    g2.fillOval(cx, cy, d, d);
                    g2.setColor(Theme.INK);
                    g2.setFont(new Font("Segoe UI", Font.BOLD, Math.max(14, d * 2 / 5)));
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(initials, getWidth() / 2 - fm.stringWidth(initials) / 2,
                            getHeight() / 2 - fm.getHeight() / 2 + fm.getAscent());
                    g2.dispose();
                }
            };
            photo.setPreferredSize(new Dimension(100, 110));

            JLabel name = new JLabel(shown, SwingConstants.CENTER);
            name.setFont(new Font(Font.MONOSPACED, Font.BOLD, 13));
            name.setForeground(Color.BLACK);
            name.setToolTipText(shown);

            add(photo, BorderLayout.CENTER);
            add(name, BorderLayout.SOUTH);
        }

        /** "tris_yt" -> "TY", "Sean Lim" -> "SL", "kenjiro" -> "KE". */
        static String initials(String name) {
            String[] parts = name.split("[\\s_.\\-]+");
            StringBuilder sb = new StringBuilder();
            for (String p : parts) {
                if (!p.isEmpty() && Character.isLetterOrDigit(p.charAt(0))) sb.append(p.charAt(0));
                if (sb.length() == 2) break;
            }
            if (sb.length() == 1 && name.length() > 1) sb.append(name.charAt(1));
            return sb.length() == 0 ? "?" : sb.toString().toUpperCase();
        }
    }

    // ------------------------------------------------------------ popup

    /** Darkens the frame and shows the maroon "Team Supported!" card until X / Esc. */
    private static final class SupportedOverlay extends JComponent {
        private final JFrame frame;
        private final Component previous;

        static void show(JFrame frame, String teamName, int cost) {
            SupportedOverlay o = new SupportedOverlay(frame, teamName, cost);
            frame.setGlassPane(o);
            o.setVisible(true);
            o.requestFocusInWindow();
        }

        private SupportedOverlay(JFrame frame, String teamName, int cost) {
            this.frame = frame;
            this.previous = frame.getGlassPane();
            setOpaque(false);
            setLayout(new GridBagLayout());
            add(buildCard(teamName, cost));
            addMouseListener(new java.awt.event.MouseAdapter() { });
            addMouseMotionListener(new java.awt.event.MouseMotionAdapter() { });
            addMouseWheelListener(e -> { });
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "close");
            getActionMap().put("close", new AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e) { close(); }
            });
        }

        private void close() {
            setVisible(false);
            frame.setGlassPane(previous);
        }

        @Override protected void paintComponent(Graphics g) {
            g.setColor(new Color(0, 0, 0, 140));
            g.fillRect(0, 0, getWidth(), getHeight());
        }

        private JComponent buildCard(String teamName, int cost) {
            Theme.Card card = new Theme.Card(Theme.MAROON, 10);
            card.setLayout(new BorderLayout());
            card.setBorder(new EmptyBorder(6, 16, 14, 10));
            card.setPreferredSize(new Dimension(330, 210));

            // the X is painted, so it shows on every PC (the "\u2715" glyph is missing from many fonts)
            JButton x = new JButton() {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    if (getModel().isRollover()) {
                        g2.setColor(new Color(255, 255, 255, 40));
                        g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                    }
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    int c = getWidth() / 2, r = 6;
                    g2.drawLine(c - r, c - r, c + r, c + r);
                    g2.drawLine(c - r, c + r, c + r, c - r);
                    g2.dispose();
                }
            };
            x.setPreferredSize(new Dimension(30, 30));
            x.setToolTipText("Close");
            x.setRolloverEnabled(true);
            x.setContentAreaFilled(false);
            x.setBorderPainted(false);
            x.setFocusPainted(false);
            x.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            x.addActionListener(e -> close());
            JPanel top = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            top.setOpaque(false);
            top.add(x);

            JPanel body = new JPanel();
            body.setOpaque(false);
            body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
            body.add(centered("Team Supported!", new Font("Arial", Font.BOLD, 20), Theme.INK));
            body.add(Box.createVerticalStrut(6));
            body.add(centered("You are now supporting", new Font("Arial", Font.PLAIN, 13), Theme.INK));
            body.add(centered(teamName, new Font("Arial", Font.BOLD, 22), GOLD));
            body.add(Box.createVerticalStrut(8));
            JSeparator line = new JSeparator();
            line.setForeground(new Color(255, 255, 255, 60));
            line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
            body.add(line);
            body.add(Box.createVerticalStrut(8));
            JLabel cost2 = centered("-" + cost + " tokens", new Font("Arial", Font.PLAIN, 16), Theme.INK);
            cost2.setIcon(new CoinIcon());
            cost2.setIconTextGap(8);
            body.add(cost2);
            body.add(Box.createVerticalStrut(8));
            body.add(centered("You can support each team once.", new Font("Arial", Font.PLAIN, 11),
                    new Color(0xE0, 0xC8, 0xC8)));

            card.add(top, BorderLayout.NORTH);
            card.add(body, BorderLayout.CENTER);
            return card;
        }

        private static JLabel centered(String text, Font font, Color color) {
            JLabel l = new JLabel(text, SwingConstants.CENTER);
            l.setFont(font);
            l.setForeground(color);
            l.setAlignmentX(Component.CENTER_ALIGNMENT);
            return l;
        }
    }

    /** Small gold token stack, drawn so no special font glyph is needed. */
    private static final class CoinIcon implements Icon {
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(GOLD);
            g2.setStroke(new BasicStroke(1.6f));
            g2.drawOval(x + 2, y + 1, 14, 6);
            g2.drawArc(x + 2, y + 6, 14, 6, 180, 180);
            g2.drawArc(x + 2, y + 11, 14, 6, 180, 180);
            g2.drawLine(x + 2, y + 4, x + 2, y + 14);
            g2.drawLine(x + 16, y + 4, x + 16, y + 14);
            g2.dispose();
        }
    }
}