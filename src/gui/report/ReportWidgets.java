package gui.report;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.geom.Path2D;

/** Shared look for the report screens: colour-coded pills, search box with icon, filter icon button. */
final class ReportWidgets {

    private ReportWidgets() { }

    static final Font F = new Font("Arial", Font.PLAIN, 12);
    static final Font FB = new Font("Arial", Font.BOLD, 12);

    static final Color[] GRAY = gui.StatusPill.GRAY;

    /** Same colours as every management screen (see gui.StatusPill). */
    static Color[] colorFor(String value) { return gui.StatusPill.colors(value); }

    /** Table cell drawn as the shared StatusPill. */
    static class PillRenderer extends DefaultTableCellRenderer {
        private String text = "";
        PillRenderer() { setOpaque(false); }
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
            text = v == null ? "" : v.toString();
            setToolTipText(text);
            return this;
        }
        @Override protected void paintComponent(Graphics g) { gui.StatusPill.paint(g, text, getWidth(), getHeight()); }
    }

    /** A small pill as a stand-alone component (for card lists). */
    static JComponent pill(String text) { return gui.StatusPill.label(text); }

    /** Text field with a magnifier icon and grey placeholder text when empty. */
    static JTextField searchField(String placeholder) {
        JTextField f = new JTextField() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0x80, 0x80, 0x80));
                g2.setStroke(new BasicStroke(1.6f));
                int cy = getHeight() / 2;
                g2.drawOval(10, cy - 7, 11, 11);
                g2.drawLine(19, cy + 2, 24, cy + 7);
                if (getText().isEmpty()) {
                    g2.setFont(new Font("Arial", Font.PLAIN, 12));
                    FontMetrics fm = g2.getFontMetrics();
                    g2.setColor(new Color(0x9A, 0x9A, 0x9A));
                    g2.drawString(placeholder, 32, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                }
                g2.dispose();
            }
        };
        f.setFont(new Font("Arial", Font.PLAIN, 12));
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xB0, 0xAC, 0xA6), 1, true), new EmptyBorder(4, 32, 4, 8)));
        f.setBackground(Color.WHITE);
        return f;
    }

    /** Square button with a funnel (filter) icon. */
    static JButton filterButton() {
        JButton b = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? new Color(0xF3, 0xE6, 0xE0) : Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.setColor(new Color(0x74, 0x0F, 0x22));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                int cx = getWidth() / 2, cy = getHeight() / 2;
                Path2D p = new Path2D.Float();
                p.moveTo(cx - 9, cy - 7);
                p.lineTo(cx + 9, cy - 7);
                p.lineTo(cx + 2, cy + 1);
                p.lineTo(cx + 2, cy + 8);
                p.lineTo(cx - 2, cy + 6);
                p.lineTo(cx - 2, cy + 1);
                p.closePath();
                g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(p);
                g2.dispose();
            }
        };
        b.setPreferredSize(new Dimension(38, 34));
        b.setToolTipText("Filter");
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** Fan profile cell: initials circle, username in bold, "@user · N tokens" underneath. */
    static class FanProfileRenderer extends JPanel implements javax.swing.table.TableCellRenderer {
        private String user = "", sub = "", initials = "";
        private Color circle = GRAY[0], ink = GRAY[1];
        FanProfileRenderer() { setOpaque(false); }
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int r, int c) {
            String s = v == null ? "" : v.toString();             // "@user  (N tokens)"
            String handle = s.contains(" ") ? s.substring(0, s.indexOf(' ')) : s;
            user = handle.startsWith("@") ? handle.substring(1) : handle;
            String tokens = s.contains("(") ? s.substring(s.indexOf('(') + 1, s.lastIndexOf(')')) : "";
            sub = handle + (tokens.isEmpty() ? "" : "  ·  " + tokens);
            initials = user.isEmpty() ? "?" : user.substring(0, Math.min(2, user.length())).toUpperCase();
            Color[] col = colorFor("fan:" + user);
            circle = col[0];
            ink = col[1];
            return this;
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int d = 28, x = 12, y = (getHeight() - d) / 2;
            g2.setColor(circle);
            g2.fillRoundRect(x, y, d, d, 8, 8);
            g2.setColor(ink);
            g2.setFont(new Font("Arial", Font.BOLD, 11));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(initials, x + (d - fm.stringWidth(initials)) / 2, y + (d - fm.getHeight()) / 2 + fm.getAscent());
            g2.setColor(Color.BLACK);
            g2.setFont(new Font("Arial", Font.BOLD, 12));
            g2.drawString(user, x + d + 10, getHeight() / 2 - 2);
            g2.setColor(new Color(0x70, 0x70, 0x70));
            g2.setFont(new Font("Arial", Font.PLAIN, 10));
            g2.drawString(sub, x + d + 10, getHeight() / 2 + 11);
            g2.dispose();
        }
    }
}