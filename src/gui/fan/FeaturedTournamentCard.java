package gui.fan;

import dsa.SinglyLinkedList;
import gui.Theme;
import model.Tournament;
import protocol.TournamentService;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.function.Consumer;

/**
 * Dashboard card that features one tournament:
 * the ongoing one, else the most recent completed one, else the next upcoming one.
 * Optional game art: put game_images/<game_name>.png (e.g. game_images/valorant.png) in the project folder.
 */
public class FeaturedTournamentCard extends Theme.Card {

    private static final Color BUTTON_RED = new Color(0xA0, 0x1D, 0x3A);
    private static final Color BADGE_TEXT = new Color(0x4A, 0x2A, 0x00);
    private static final Color GOLD = new Color(0xF2, 0xD6, 0x75);

    private final TournamentService service = new TournamentService();
    private Consumer<Tournament> onView = t -> { };

    public FeaturedTournamentCard() {
        super(Theme.MAROON, 14);
        setLayout(new BorderLayout());
        reload();
    }

    public void setOnView(Consumer<Tournament> onView) {
        this.onView = onView == null ? t -> { } : onView;
    }

    /** Picks the tournament to feature again and rebuilds the card. */
    public void reload() {
        Tournament t = null;
        try {
            t = pick();
        } catch (SQLException ex) {
            System.err.println("Could not load the featured tournament: " + ex.getMessage());
        }
        removeAll();
        if (t == null) buildEmpty(); else build(t);
        revalidate();
        repaint();
    }

    /** Ongoing first, then the most recent completed one, then the soonest upcoming one. */
    private Tournament pick() throws SQLException {
        SinglyLinkedList all = service.getAll("");
        Tournament ongoing = null, recent = null, upcoming = null;
        for (int i = 0; i < all.size(); i++) {
            Tournament t = (Tournament) all.get(i);
            LocalDateTime start = t.getStartDateTime();
            switch (t.getStatus()) {
                case ONGOING:
                    if (ongoing == null || earlier(start, ongoing.getStartDateTime())) ongoing = t;
                    break;
                case COMPLETED:
                    if (recent == null || earlier(recent.getStartDateTime(), start)) recent = t;
                    break;
                case UPCOMING:
                    if (upcoming == null || earlier(start, upcoming.getStartDateTime())) upcoming = t;
                    break;
                default:
                    break; // cancelled tournaments are never featured
            }
        }
        if (ongoing != null) return ongoing;
        return recent != null ? recent : upcoming;
    }

    private static boolean earlier(LocalDateTime a, LocalDateTime b) {
        return a != null && (b == null || a.isBefore(b));
    }

    // ------------------------------------------------------------------ layout

    private void buildEmpty() {
        setPreferredSize(new Dimension(10, 110));
        JLabel none = new JLabel("No tournaments yet. Check back soon!", SwingConstants.CENTER);
        none.setFont(Theme.BASE);
        none.setForeground(Theme.INK);
        add(none, BorderLayout.CENTER);
    }

    private void build(Tournament t) {
        setPreferredSize(new Dimension(10, 230));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setBorder(new EmptyBorder(24, 28, 24, 20));

        Color[] pc = gui.StatusPill.colors(t.getStatus().getLabel());   // same colours as the admin status pill
        Badge badge = new Badge(badgeText(t), pc[0]);
        badge.setForeground(pc[1]);
        badge.setAlignmentX(LEFT_ALIGNMENT);

        JLabel title = new JLabel(t.getTournamentName());
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        title.setForeground(Theme.INK);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel date = new JLabel(t.getDateRangeText(), new CalendarIcon(), SwingConstants.LEFT);
        date.setIconTextGap(6);
        date.setFont(Theme.SMALL);
        date.setForeground(Theme.INK);
        date.setAlignmentX(LEFT_ALIGNMENT);

        Theme.Btn view = new Theme.Btn("View Tournament  \u203A", BUTTON_RED, Theme.INK);
        view.setFont(new Font("Segoe UI", Font.BOLD, 12));
        view.setPreferredSize(new Dimension(150, 32));
        view.setMaximumSize(new Dimension(150, 32));
        view.setAlignmentX(LEFT_ALIGNMENT);
        view.addActionListener(e -> onView.accept(t));

        left.add(badge);
        left.add(Box.createVerticalStrut(14));
        left.add(title);
        left.add(Box.createVerticalStrut(8));
        left.add(date);
        left.add(Box.createVerticalGlue());
        left.add(view);

        GameArt art = new GameArt(t.getGameName());
        art.setPreferredSize(new Dimension(380, 10));
        JPanel artWrap = new JPanel(new BorderLayout());
        artWrap.setOpaque(false);
        artWrap.setBorder(new EmptyBorder(14, 0, 14, 14));
        artWrap.add(art, BorderLayout.CENTER);

        add(left, BorderLayout.CENTER);
        add(artWrap, BorderLayout.EAST);
    }

    private static String badgeText(Tournament t) {
        switch (t.getStatus()) {
            case ONGOING:   return "TOURNAMENT ONGOING";
            case COMPLETED: return "TOURNAMENT COMPLETE!";
            default:        return "UPCOMING TOURNAMENT";
        }
    }

    // ----------------------------------------------------------------- widgets

    /** Small rounded status tag above the tournament name. */
    private static class Badge extends JLabel {
        private final Color fill;

        Badge(String text, Color fill) {
            super(text);
            this.fill = fill;
            setOpaque(false);
            setFont(gui.StatusPill.FONT);
            setForeground(BADGE_TEXT);
            setBorder(new EmptyBorder(4, 10, 4, 10));
        }

        @Override public Dimension getMaximumSize() { return getPreferredSize(); }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Tiny calendar drawn in code, shown beside the date. */
    private static class CalendarIcon implements Icon {
        @Override public int getIconWidth() { return 14; }
        @Override public int getIconHeight() { return 14; }

        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(GOLD);
            g2.fillRoundRect(x, y + 1, 13, 12, 3, 3);
            g2.setColor(Theme.MAROON);
            g2.fillRect(x + 1, y + 5, 11, 1);
            g2.fillRect(x + 3, y, 2, 3);
            g2.fillRect(x + 8, y, 2, 3);
            g2.dispose();
        }
    }

    /** Right-hand picture: the game's art if game_images/<name>.png exists, otherwise a maroon gradient. */
    private static class GameArt extends JComponent {
        private final String gameName;
        private BufferedImage image;

        GameArt(String gameName) {
            this.gameName = gameName == null ? "" : gameName;
            String base = this.gameName.toLowerCase().replaceAll("[^a-z0-9]+", "_");
            for (String ext : new String[]{".png", ".jpg", ".jpeg"}) {
                File f = new File("game_images", base + ext);
                if (!f.isFile()) continue;
                try {
                    image = ImageIO.read(f);
                } catch (Exception ignored) { }
                if (image != null) break;
            }
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int w = getWidth(), h = getHeight();
            g2.setClip(new RoundRectangle2D.Float(0, 0, w, h, 12, 12));

            if (image != null) {                        // cover-fit, centred
                double s = Math.max((double) w / image.getWidth(), (double) h / image.getHeight());
                int iw = (int) Math.round(image.getWidth() * s), ih = (int) Math.round(image.getHeight() * s);
                g2.drawImage(image, (w - iw) / 2, (h - ih) / 2, iw, ih, null);
            } else {
                g2.setPaint(new GradientPaint(0, 0, new Color(0xB3, 0x2A, 0x4A), w, h, new Color(0x1E, 0x03, 0x0A)));
                g2.fillRect(0, 0, w, h);
                g2.setColor(new Color(255, 248, 231, 70));
                // start at 30 and shrink until the whole game name fits inside the card
                String text = gameName.toUpperCase();
                int size = 30;
                g2.setFont(new Font("Arial", Font.BOLD, size));
                while (size > 12 && g2.getFontMetrics().stringWidth(text) > w - 32) {
                    size--;
                    g2.setFont(new Font("Arial", Font.BOLD, size));
                }
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(text, Math.max(16, (w - fm.stringWidth(text)) / 2), (h - fm.getHeight()) / 2 + fm.getAscent());
            }
            g2.dispose();
        }
    }
}