package gui;

import javax.swing.*;
import javax.swing.table.TableCellRenderer;
import java.awt.*;

/**
 * The one colour-coded pill used everywhere (Tournament, Team, Match, Merchandise Management and Reports):
 * light fill, darker text of the same colour, fully rounded ends, Arial bold 11.
 *
 *   green  - Completed, Active, In Stock, Successful, Verified
 *   blue   - Upcoming, Token
 *   orange - Ongoing, Low Stock, Pending, Purchase / Merchandise
 *   red    - Cancelled, Inactive, Out of Stock, Token Spent
 *   teal   - Fan, Login / Logout       purple - Admin, Tournament
 *   other text (categories, team names) always gets the same colour for the same name.
 */
public final class StatusPill {

    private StatusPill() { }

    public static final Font FONT = new Font("Arial", Font.BOLD, 11);
    public static final int HEIGHT = 20;

    // {fill, text}
    public static final Color[] GREEN  = {new Color(0xC8, 0xEB, 0xC4), new Color(0x1F, 0x6B, 0x2A)};
    public static final Color[] RED    = {new Color(0xF8, 0xC9, 0xC9), new Color(0xA3, 0x1F, 0x1F)};
    public static final Color[] ORANGE = {new Color(0xFC, 0xE1, 0xB0), new Color(0x9A, 0x5B, 0x00)};
    public static final Color[] YELLOW = {new Color(0xFB, 0xEE, 0xA8), new Color(0x7A, 0x63, 0x00)};
    public static final Color[] BLUE   = {new Color(0xC9, 0xDE, 0xF7), new Color(0x1A, 0x4F, 0x8C)};
    public static final Color[] PURPLE = {new Color(0xE2, 0xD3, 0xF7), new Color(0x5B, 0x2E, 0x91)};
    public static final Color[] PINK   = {new Color(0xF8, 0xD0, 0xE4), new Color(0x8E, 0x1F, 0x5A)};
    public static final Color[] TEAL   = {new Color(0xC4, 0xEC, 0xE6), new Color(0x0E, 0x5E, 0x55)};
    public static final Color[] GRAY   = {new Color(0xE2, 0xE2, 0xDE), new Color(0x44, 0x44, 0x44)};
    private static final Color[][] PALETTE = {RED, ORANGE, BLUE, PURPLE, TEAL, PINK, YELLOW, GREEN};

    /** {fill, text} colours for a status / type / category / team value. */
    public static Color[] colors(String value) {
        if (value == null) return GRAY;
        String v = value.trim().toLowerCase();
        if (v.isEmpty() || v.equals("—") || v.equals("-")) return GRAY;
        if (v.equals("completed") || v.equals("match completed") || v.equals("in stock") || v.equals("active")
                || v.equals("verified") || v.equals("successful") || v.equals("delivered")) return GREEN;
        if (v.equals("out of stock") || v.equals("inactive") || v.equals("cancelled") || v.equals("canceled")
                || v.equals("failed") || v.equals("token spent") || v.equals("spent")) return RED;
        if (v.equals("upcoming") || v.equals("scheduled")) return BLUE;
        if (v.equals("low stock") || v.equals("pending") || v.equals("ongoing") || v.equals("live")) return ORANGE;
        if (v.contains("purchase") || v.contains("merchandise")) return ORANGE;
        if (v.contains("token") || v.equals("earned")) return BLUE;
        if (v.equals("fan") || v.contains("login") || v.contains("logout") || v.contains("sign up")) return TEAL;
        if (v.equals("admin") || v.contains("tournament")) return PURPLE;
        if (v.contains("team")) return GREEN;
        if (v.contains("match") || v.contains("result")) return PINK;
        return PALETTE[Math.abs(v.hashCode()) % PALETTE.length];
    }

    /** Paints the pill centred in a w x h area (used by every renderer below). */
    public static void paint(Graphics g, String text, int areaW, int areaH) {
        if (text == null || text.isEmpty()) return;
        Color[] c = colors(text);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(FONT);
        FontMetrics fm = g2.getFontMetrics();
        int w = Math.min(areaW - 6, Math.max(76, fm.stringWidth(text) + 24));
        int h = Math.min(HEIGHT, areaH);
        int x = (areaW - w) / 2, y = (areaH - h) / 2;
        g2.setColor(c[0]);
        g2.fillRoundRect(x, y, w, h, h, h);
        g2.setColor(c[1]);
        g2.drawString(text, x + (w - fm.stringWidth(text)) / 2, y + (h - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }

    /** A stand-alone pill component (for cards and headers). */
    public static JComponent label(String text) {
        JComponent p = new JComponent() {
            @Override protected void paintComponent(Graphics g) { StatusPill.paint(g, text, getWidth(), getHeight()); }
        };
        int w = Math.max(76, p.getFontMetrics(FONT).stringWidth(text == null ? "" : text) + 24) + 6;
        p.setPreferredSize(new Dimension(w, HEIGHT + 2));
        p.setMinimumSize(p.getPreferredSize());
        p.setMaximumSize(p.getPreferredSize());
        return p;
    }

    /** Table cell renderer: the pill centred in the cell, grey row background when selected. */
    public static TableCellRenderer renderer(Color selectedBg) {
        return (table, value, selected, focus, row, col) -> {
            String text = value == null ? "" : value.toString();
            JComponent cell = new JComponent() {
                @Override protected void paintComponent(Graphics g) {
                    if (selected && selectedBg != null) {
                        g.setColor(selectedBg);
                        g.fillRect(0, 0, getWidth(), getHeight());
                    }
                    StatusPill.paint(g, text, getWidth(), getHeight());
                }
            };
            cell.setToolTipText(text);
            return cell;
        };
    }
}