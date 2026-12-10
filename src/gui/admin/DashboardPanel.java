package gui.admin;

import dsa.SinglyLinkedList;
import gui.Theme;
import service.DashboardService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;

/** ADMIN DASHBOARD: header with profile, four gray stat cards, the tournaments created and the recent activity feed. */
public class DashboardPanel extends JPanel {

    private final DashboardService service = new DashboardService();

    private final JLabel teamsValue = valueLabel();
    private final JLabel tournamentsValue = valueLabel();
    private final JLabel matchesValue = valueLabel();
    private final JLabel merchValue = valueLabel();
    private final JLabel merchCaption = new JLabel("Total Sales", SwingConstants.CENTER);
    private final RowsCard tournamentCard = new RowsCard("Tournament Created", "No tournament has been created.");
    private final RowsCard activityCard = new RowsCard("Recent Activity", "No activity has been made yet.");

    private static final java.time.format.DateTimeFormatter DATE =
            java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy  h:mm a", java.util.Locale.US);
    private static final java.time.format.DateTimeFormatter TIME =
            java.time.format.DateTimeFormatter.ofPattern("MMM d, h:mm a", java.util.Locale.US);

    public DashboardPanel() {
        setBackground(Theme.CREAM);
        setLayout(new BorderLayout(0, 20));
        setBorder(new EmptyBorder(25, 25, 25, 25));

        add(buildHeader(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setOpaque(false);

        JPanel stats = new JPanel(new GridLayout(1, 4, 14, 0));
        stats.setOpaque(false);
        stats.setPreferredSize(new Dimension(0, 110));
        stats.add(statCard("Teams", teamsValue, "Total Registered"));
        stats.add(statCard("Tournaments", tournamentsValue, "Ongoing/Upcoming"));
        stats.add(statCard("Matches", matchesValue, "Matches Played"));
        stats.add(statCard("Merchandise Sales", merchValue, merchCaption));
        body.add(stats, BorderLayout.NORTH);

        JPanel lists = new JPanel(new GridLayout(1, 2, 14, 0));
        lists.setOpaque(false);
        lists.add(tournamentCard);
        lists.add(activityCard);
        body.add(lists, BorderLayout.CENTER);

        add(body, BorderLayout.CENTER);
    }

    // ---------------------------------------------------------------- header

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel title = new JLabel("ADMIN DASHBOARD");
        title.setFont(Theme.TITLE);
        title.setForeground(Theme.TEXT_DARK);
        header.add(title, BorderLayout.WEST);

        JPanel profile = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        profile.setOpaque(false);
        profile.add(new ProfileAvatar());
        JLabel name = new JLabel("Admin");
        name.setFont(Theme.BASE);
        name.setForeground(Theme.TEXT_DARK);
        profile.add(name);
        header.add(profile, BorderLayout.EAST);

        return header;
    }

    // ---------------------------------------------------------------- cards

    private static JLabel valueLabel() {
        JLabel label = new JLabel("--", SwingConstants.CENTER);
        label.setFont(Theme.VALUE);
        label.setForeground(Theme.TEXT_DARK);
        return label;
    }

    private static JPanel statCard(String title, JLabel value, String caption) {
        JLabel c = new JLabel(caption, SwingConstants.CENTER);
        return statCard(title, value, c);
    }

    private static JPanel statCard(String title, JLabel value, JLabel c) {
        Theme.Card card = new Theme.Card(Theme.CARD_GRAY, 8);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(16, 10, 10, 10));

        JLabel t = new JLabel(title, SwingConstants.CENTER);
        t.setFont(Theme.BASE);
        t.setForeground(Theme.TEXT_DARK);
        card.add(t, BorderLayout.NORTH);

        card.add(value, BorderLayout.CENTER);

        c.setFont(Theme.CAPTION);
        c.setForeground(Theme.TEXT_MUTED);
        card.add(c, BorderLayout.SOUTH);
        return card;
    }

    /** Gray card with a heading, a thin divider line and a scrolling list of rows (or a centred "nothing yet" text). */
    private static class RowsCard extends Theme.Card {
        private static final String EMPTY = "empty";
        private static final String LIST = "list";

        private final JLabel emptyLabel = new JLabel("", SwingConstants.CENTER);
        private final CardLayout switcher = new CardLayout();
        private final JPanel center = new JPanel(switcher);
        private final JPanel rows = new JPanel();
        private final String defaultEmptyText;

        RowsCard(String heading, String emptyText) {
            super(Theme.CARD_GRAY, 8);
            this.defaultEmptyText = emptyText;
            setLayout(new BorderLayout(0, 10));
            setBorder(new EmptyBorder(16, 16, 16, 16));

            JLabel h = new JLabel(heading);
            h.setFont(Theme.BOLD);
            h.setForeground(Theme.TEXT_DARK);
            h.setBorder(new EmptyBorder(0, 0, 8, 0));

            JPanel line = new JPanel();
            line.setBackground(Theme.LINE_GRAY);
            line.setPreferredSize(new Dimension(0, 1));

            JPanel top = new JPanel(new BorderLayout());
            top.setOpaque(false);
            top.add(h, BorderLayout.NORTH);
            top.add(line, BorderLayout.SOUTH);
            top.setBorder(new EmptyBorder(0, 6, 0, 6));
            add(top, BorderLayout.NORTH);

            emptyLabel.setFont(Theme.CAPTION);
            emptyLabel.setForeground(Theme.TEXT_MUTED);

            rows.setOpaque(false);
            rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
            JPanel holder = new JPanel(new BorderLayout());
            holder.setOpaque(false);
            holder.add(rows, BorderLayout.NORTH);
            JScrollPane scroll = new JScrollPane(holder);
            scroll.setOpaque(false);
            scroll.getViewport().setOpaque(false);
            scroll.setBorder(null);
            scroll.getVerticalScrollBar().setUnitIncrement(16);

            center.setOpaque(false);
            center.add(emptyLabel, EMPTY);
            center.add(scroll, LIST);
            add(center, BorderLayout.CENTER);

            showEmpty(emptyText);
        }

        void showEmpty(String text) {
            emptyLabel.setText(text);
            switcher.show(center, EMPTY);
        }

        void setRows(java.util.List<JComponent> items) {
            rows.removeAll();
            if (items == null || items.isEmpty()) {
                showEmpty(defaultEmptyText);
                return;
            }
            for (JComponent c : items) {
                c.setAlignmentX(LEFT_ALIGNMENT);
                rows.add(c);
                rows.add(Box.createVerticalStrut(8));
            }
            rows.revalidate();
            rows.repaint();
            switcher.show(center, LIST);
        }
    }

    /**
     * One white rounded row: a coloured square badge with initials on the left, a bold title with a grey
     * second line in the middle, and a colour-coded StatusPill on the right.
     */
    private static JComponent row(String badgeText, String badgeKey, String title, String subtitle, String pill) {
        JPanel r = new JPanel(new BorderLayout(12, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0xFA, 0xF8, 0xF3));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.setColor(new Color(0xD8, 0xD4, 0xCC));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
            }
        };
        r.setOpaque(false);
        r.setBorder(new EmptyBorder(8, 10, 8, 12));
        r.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        r.setPreferredSize(new Dimension(200, 54));

        Color[] c = gui.StatusPill.colors(badgeKey);
        JComponent badge = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(c[0]);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(c[1]);
                g2.setFont(new Font("Arial", Font.BOLD, 12));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(badgeText, (getWidth() - fm.stringWidth(badgeText)) / 2,
                        (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        badge.setPreferredSize(new Dimension(36, 36));
        JPanel badgeWrap = new JPanel(new GridBagLayout());
        badgeWrap.setOpaque(false);
        badgeWrap.add(badge);

        JLabel t = new JLabel(title);
        t.setFont(new Font("Arial", Font.BOLD, 13));
        t.setForeground(Theme.TEXT_DARK);
        JLabel sub = new JLabel(subtitle);
        sub.setFont(new Font("Arial", Font.PLAIN, 11));
        sub.setForeground(Theme.TEXT_MUTED);
        JPanel text = new JPanel(new GridLayout(2, 1, 0, 1));
        text.setOpaque(false);
        text.add(t);
        text.add(sub);

        JPanel pillWrap = new JPanel(new GridBagLayout());
        pillWrap.setOpaque(false);
        pillWrap.add(gui.StatusPill.label(pill));

        r.add(badgeWrap, BorderLayout.WEST);
        r.add(text, BorderLayout.CENTER);
        r.add(pillWrap, BorderLayout.EAST);
        return r;
    }

    /** Two letters for a badge: "Valorant" -> "VA", "Mobile Legends" -> "ML". */
    private static String initials(String text) {
        if (text == null || text.trim().isEmpty()) return "?";
        StringBuilder caps = new StringBuilder();          // capitalised words: "League of Legends" -> "LL"
        for (String w : text.trim().split("[\\s_]+")) {
            if (!w.isEmpty() && Character.isUpperCase(w.charAt(0)) && caps.length() < 2) caps.append(w.charAt(0));
        }
        String[] parts = text.trim().split("[\\s_]+");
        String s = caps.length() == 2 ? caps.toString()
                : parts.length > 1 ? "" + parts[0].charAt(0) + parts[1].charAt(0)
                : parts[0].substring(0, Math.min(2, parts[0].length()));
        return s.toUpperCase();
    }

    /** Light gray circle with a dark person silhouette, shown beside the "Admin" label. */
    private static class ProfileAvatar extends JComponent {
        ProfileAvatar() { setPreferredSize(new Dimension(40, 40)); }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(new Color(0xCD, 0xCF, 0xD8));
            g2.fillOval(0, 0, w - 1, h - 1);
            g2.setClip(new java.awt.geom.Ellipse2D.Float(0, 0, w - 1, h - 1));
            g2.setColor(Theme.TEXT_DARK);
            g2.fillOval(w / 2 - 7, 8, 14, 14);          // head
            g2.fillOval(w / 2 - 14, 24, 28, 24);        // shoulders
            g2.dispose();
        }
    }

    // ---------------------------------------------------------------- data

    /** Reloads every number and list from the database (called each time the dashboard is shown). */
    public void refresh() {
        try {
            teamsValue.setText(String.valueOf(service.teamCount()));
            tournamentsValue.setText(String.valueOf(service.activeTournamentCount()));
            matchesValue.setText(String.valueOf(service.matchCount()));

            // every order placed by fans, all time
            java.math.BigDecimal sales = service.totalSales();
            int orders = service.orderCount();
            merchValue.setText(gui.merch.Money.format(sales));
            merchCaption.setText("Total Sales  \u00B7  " + orders + (orders == 1 ? " order" : " orders"));

            // Tournament Created: game badge, name, game / teams / start, status pill
            java.util.List<JComponent> tRows = new java.util.ArrayList<>();
            for (Object[] t : service.createdTournaments(20)) {
                String game = (String) t[1];
                java.time.LocalDateTime start = (java.time.LocalDateTime) t[5];
                String sub = game + "  \u00B7  " + t[2] + "/" + t[3] + " teams"
                        + (start == null ? "" : "  \u00B7  " + start.format(DATE));
                tRows.add(row(initials(game), game, (String) t[0], sub, (String) t[4]));
            }
            tournamentCard.setRows(tRows);

            // Recent Activity: user badge, who + what, time, colour-coded type pill
            java.util.List<JComponent> aRows = new java.util.ArrayList<>();
            for (Object[] a : service.activityRows(30)) {
                java.time.LocalDateTime at = (java.time.LocalDateTime) a[0];
                String who = (String) a[1];
                String type = (String) a[3];
                String badgeKey = "Admin".equals(who) ? "Admin" : type;
                aRows.add(row(initials(who), badgeKey, who + "  " + a[2], at == null ? "" : at.format(TIME), type));
            }
            activityCard.setRows(aRows);
        } catch (SQLException ex) {
            String msg = "Could not load data: " + ex.getMessage();
            tournamentCard.showEmpty(msg);
            activityCard.showEmpty(msg);
        }
    }
}