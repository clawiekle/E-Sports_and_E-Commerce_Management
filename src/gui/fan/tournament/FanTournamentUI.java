package gui.fan.tournament;

import gui.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;

/** Shared look for the fan Tournament screens (tables, pills, badges, back arrow). */
final class FanTournamentUI {

    static final Color PANEL_GRAY = new Color(0xE2, 0xE1, 0xDD);
    static final Color GRID_GRAY = new Color(0xD0, 0xCF, 0xCB);
    static final Color SELECT_GRAY = new Color(0xCE, 0xCD, 0xC8);
    static final Color PINK = new Color(0xD8, 0x8F, 0x8F);          // selected filter tab
    static final Color GOLD_ROW = new Color(0xE3, 0xDB, 0xA8);      // rank 1 highlight
    static final Color GOLD_EDGE = new Color(0xC9, 0xA8, 0x3A);

    private FanTournamentUI() { }

    static Color statusColor(String status) {
        switch (status == null ? "" : status.trim().toLowerCase()) {
            case "ongoing":   return new Color(0xD9, 0xA4, 0x6A);
            case "upcoming":  return new Color(0x8F, 0xB4, 0xE0);
            case "completed": return new Color(0xA9, 0xCF, 0x9B);
            case "cancelled": return new Color(0xE0, 0x9A, 0x9A);
            default:          return Color.LIGHT_GRAY;
        }
    }

    /** Light-grey table, centred text, thin vertical dividers. */
    static void styleTable(JTable table) {
        table.setOpaque(false);
        table.setRowHeight(46);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setForeground(Color.BLACK);
        table.setGridColor(GRID_GRAY);
        table.setShowHorizontalLines(false);
        table.setShowVerticalLines(true);
        table.setIntercellSpacing(new Dimension(1, 0));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setDefaultEditor(Object.class, null);

        DefaultTableCellRenderer cell = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                                     boolean focus, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, false, r, c);
                setOpaque(sel);
                setBackground(SELECT_GRAY);
                setForeground(Color.BLACK);
                setHorizontalAlignment(CENTER);
                setBorder(new EmptyBorder(0, 8, 0, 8));
                return this;
            }
        };
        table.setDefaultRenderer(Object.class, cell);
        table.setDefaultRenderer(Integer.class, cell);

        DefaultTableCellRenderer head = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                                     boolean focus, int r, int c) {
                super.getTableCellRendererComponent(t, v, false, false, r, c);
                setOpaque(false);
                setFont(new Font("Segoe UI", Font.BOLD, 13));
                setForeground(Color.BLACK);
                setHorizontalAlignment(CENTER);
                setBorder(BorderFactory.createMatteBorder(0, 0, 1, 1, GRID_GRAY));
                return this;
            }
        };
        table.getTableHeader().setDefaultRenderer(head);
        table.getTableHeader().setOpaque(false);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 50));
    }

    /** Table inside a rounded light-grey card. */
    static JComponent tableCard(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        JViewport headerPort = new JViewport();
        headerPort.setOpaque(false);
        headerPort.setView(table.getTableHeader());
        scroll.setColumnHeader(headerPort);

        Theme.Card card = new Theme.Card(PANEL_GRAY, 18);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(4, 4, 4, 4));
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    static JLabel message(String text) {
        JLabel l = new JLabel("<html><div style='width:560px;'>" + text + "</div></html>");
        l.setFont(Theme.BASE);
        l.setForeground(Theme.TEXT_MUTED);
        l.setVerticalAlignment(SwingConstants.TOP);
        l.setBorder(new EmptyBorder(6, 4, 0, 0));
        return l;
    }

    // ------------------------------------------------------------------ widgets

    /** Rounded status pill used in the Status column (Completed, Ongoing, ...). */
    static class StatusRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                                 boolean focus, int r, int c) {
            String status = v == null ? "" : v.toString();
            JLabel badge = new JLabel(status, SwingConstants.CENTER) {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(statusColor(status));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            badge.setOpaque(false);
            badge.setForeground(new Color(0x33, 0x33, 0x33));
            badge.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            badge.setPreferredSize(new Dimension(70, 20));

            JPanel wrap = new JPanel(new GridBagLayout());
            wrap.setOpaque(sel);
            wrap.setBackground(SELECT_GRAY);
            wrap.add(badge);
            return wrap;
        }
    }

    /** Grey rounded "<" back button. */
    static class BackArrow extends JButton {
        BackArrow() {
            setPreferredSize(new Dimension(40, 40));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setToolTipText("Back");
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getModel().isRollover() ? GRID_GRAY : PANEL_GRAY);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g2.setColor(new Color(0x55, 0x55, 0x55));
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int cx = getWidth() / 2, cy = getHeight() / 2;
            g2.drawLine(cx + 3, cy - 7, cx - 3, cy);
            g2.drawLine(cx - 3, cy, cx + 3, cy + 7);
            g2.dispose();
        }
    }

    /** Grey label with a thin maroon outline (game, best of, teams, date, time). */
    static class Pill extends JLabel {
        Pill(String text) {
            super(text, SwingConstants.CENTER);
            setOpaque(false);
            setFont(Theme.BASE);
            setForeground(Color.BLACK);
            setBorder(new EmptyBorder(6, 22, 6, 22));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(PANEL_GRAY);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 6, 6);
            g2.setColor(Theme.MAROON);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 6, 6);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}