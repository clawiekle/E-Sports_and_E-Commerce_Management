package gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;

/**
 * Every confirmation in the system (logout, edit, delete, start, add / remove team...).
 * Same look as the warning box of the tournament form: a white rounded card with a maroon outline,
 * a soft shadow and a maroon "!" circle, over a dimmed window. It also has an X in the upper-right
 * corner. X, Cancel and Esc close it; the confirm button closes it and runs onConfirm.
 */
public final class ConfirmCard extends JComponent {

    private static final Color OUTLINE = Theme.MAROON;
    private static final Color CANCEL_FILL = new Color(0xE2, 0xE1, 0xDD);

    private final JFrame frame;
    private final Component previousGlass;
    private boolean success;   // green check and a single OK button (used for "created" / "saved" messages)

    /**
     * Success message in the same card: green check, title, message, X and one OK button.
     * onClose (may be null) runs when the card is closed.
     */
    public static void success(Component anchor, String title, String message, Runnable onClose) {
        Window w = anchor instanceof Window ? (Window) anchor : SwingUtilities.getWindowAncestor(anchor);
        Runnable after = onClose == null ? () -> { } : onClose;
        if (!(w instanceof JFrame)) {
            JOptionPane.showMessageDialog(anchor, message, title, JOptionPane.INFORMATION_MESSAGE);
            after.run();
            return;
        }
        JFrame frame = (JFrame) w;
        ConfirmCard c = new ConfirmCard(frame, title, message, "OK", null, after, true);
        frame.setGlassPane(c);
        c.setVisible(true);
        c.requestFocusInWindow();
    }

    /** Confirmation over the given window. */
    public static void show(JFrame frame, String title, String message, String confirmText, Runnable onConfirm) {
        show(frame, title, message, confirmText, null, onConfirm);
    }

    /** Confirmation over the window that holds {@code anchor} (handy from inside a panel). */
    public static void show(Component anchor, String title, String message, String confirmText, Runnable onConfirm) {
        show(anchor, title, message, confirmText, null, onConfirm);
    }

    /** Same, with an extra input (for example a dropdown) shown between the message and the buttons. */
    public static void show(Component anchor, String title, String message, String confirmText,
                            JComponent extra, Runnable onConfirm) {
        Window w = anchor instanceof Window ? (Window) anchor : SwingUtilities.getWindowAncestor(anchor);
        if (!(w instanceof JFrame)) {             // not on screen yet: fall back to a plain dialog
            int ok = JOptionPane.showConfirmDialog(anchor, extra == null ? message : new Object[]{message, extra},
                    title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ok == JOptionPane.OK_OPTION) onConfirm.run();
            return;
        }
        JFrame frame = (JFrame) w;
        ConfirmCard c = new ConfirmCard(frame, title, message, confirmText, extra, onConfirm);
        frame.setGlassPane(c);
        c.setVisible(true);
        c.requestFocusInWindow();
    }

    private ConfirmCard(JFrame frame, String title, String message, String confirmText,
                        JComponent extra, Runnable onConfirm) {
        this(frame, title, message, confirmText, extra, onConfirm, false);
    }

    private ConfirmCard(JFrame frame, String title, String message, String confirmText,
                        JComponent extra, Runnable onConfirm, boolean success) {
        this.success = success;
        this.frame = frame;
        this.previousGlass = frame.getGlassPane();
        setOpaque(false);
        setLayout(new GridBagLayout());
        add(buildCard(title, message, confirmText, extra, onConfirm));
        addMouseListener(new java.awt.event.MouseAdapter() { });           // block clicks behind the card
        addMouseMotionListener(new java.awt.event.MouseMotionAdapter() { });
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "close");
        getActionMap().put("close", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { close(); }
        });
    }

    private Runnable onCloseSuccess;

    private void close() {
        setVisible(false);
        frame.setGlassPane(previousGlass);
        if (success && onCloseSuccess != null) {   // X / Esc on a success card = OK
            Runnable r = onCloseSuccess;
            onCloseSuccess = null;
            r.run();
        }
    }

    @Override protected void paintComponent(Graphics g) {
        g.setColor(new Color(0, 0, 0, 110));
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    private JComponent buildCard(String title, String message, String confirmText,
                                 JComponent extra, Runnable onConfirm) {
        // white rounded card, maroon outline, soft shadow (same as the tournament form warning)
        JPanel card = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0, 0, 0, 40));
                g2.fillRoundRect(3, 4, getWidth() - 4, getHeight() - 4, 18, 18);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth() - 4, getHeight() - 5, 18, 18);
                g2.setColor(OUTLINE);
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(1, 1, getWidth() - 6, getHeight() - 7, 18, 18);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(8, 28, 24, 14));

        // X in the upper-right corner
        JButton x = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isRollover()) {
                    g2.setColor(new Color(0xF3, 0xE6, 0xE0));
                    g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                }
                g2.setColor(Theme.MAROON);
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

        // maroon "!" circle, title and message
        final boolean ok2 = success;
        JLabel icon = new JLabel(ok2 ? "" : "!", SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(ok2 ? new Color(0x2E, 0x7D, 0x32) : Theme.MAROON);
                g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                if (ok2) {                                   // white check mark
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    int w = getWidth(), h = getHeight();
                    g2.drawPolyline(new int[]{w * 28 / 100, w * 44 / 100, w * 72 / 100},
                            new int[]{h * 52 / 100, h * 68 / 100, h * 36 / 100}, 3);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        icon.setFont(new Font("Segoe UI", Font.BOLD, 18));
        icon.setForeground(Color.WHITE);
        icon.setPreferredSize(new Dimension(32, 32));
        icon.setMaximumSize(new Dimension(32, 32));
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel t = new JLabel(title, SwingConstants.CENTER);
        t.setFont(new Font("Segoe UI", Font.BOLD, 17));
        t.setForeground(success ? new Color(0x1F, 0x6B, 0x2A) : Theme.MAROON);
        t.setAlignmentX(Component.CENTER_ALIGNMENT);

        String html = message == null ? "" : message.replace("&", "&amp;").replace("<", "&lt;").replace("\n", "<br>");
        JLabel m = new JLabel("<html><div style='text-align:center;width:300px'>" + html + "</div></html>",
                SwingConstants.CENTER);
        m.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        m.setForeground(new Color(0x33, 0x33, 0x33));
        m.setAlignmentX(Component.CENTER_ALIGNMENT);
        m.setMaximumSize(m.getPreferredSize());

        JButton cancel = button("Cancel", CANCEL_FILL, Color.BLACK);
        cancel.addActionListener(e -> close());
        JButton ok = button(confirmText, Theme.MAROON, Color.WHITE);
        if (success) {
            onCloseSuccess = onConfirm;
            ok.addActionListener(e -> close());
        } else {
            ok.addActionListener(e -> { close(); onConfirm.run(); });
        }
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttons.setOpaque(false);
        if (!success) buttons.add(cancel);   // a success message only needs OK
        buttons.add(ok);
        buttons.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(0, 0, 0, 14));
        body.add(icon);
        body.add(Box.createVerticalStrut(10));
        body.add(t);
        body.add(Box.createVerticalStrut(6));
        body.add(m);
        if (extra != null) {
            // the card lives on the glass pane, which is drawn above normal (lightweight) popups,
            // so a dropdown inside it must open its list in its own window to be visible
            if (extra instanceof JComboBox) {
                JComboBox<?> box = (JComboBox<?>) extra;
                box.setLightWeightPopupEnabled(false);
                box.setMaximumRowCount(8);
                styleDropdown(box);
            }
            extra.setAlignmentX(Component.CENTER_ALIGNMENT);
            Dimension d = extra.getPreferredSize();
            extra.setPreferredSize(new Dimension(Math.max(260, d.width), Math.max(34, d.height)));
            extra.setMaximumSize(extra.getPreferredSize());
            body.add(Box.createVerticalStrut(12));
            body.add(extra);
        }
        body.add(Box.createVerticalStrut(18));
        body.add(buttons);

        card.add(top, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    /** Readable rows in the dropdown list: black on white, the highlighted row white on maroon. */
    @SuppressWarnings("unchecked")
    private static void styleDropdown(JComboBox<?> box) {
        final javax.swing.ListCellRenderer<Object> base = (javax.swing.ListCellRenderer<Object>) box.getRenderer();
        ((JComboBox<Object>) box).setRenderer((list, value, index, selected, focus) -> {
            Component c = base.getListCellRendererComponent(list, value, index, selected, focus);
            if (c instanceof JComponent) ((JComponent) c).setOpaque(true);
            if (index >= 0) {
                c.setBackground(selected ? Theme.MAROON : Color.WHITE);
                c.setForeground(selected ? Color.WHITE : Color.BLACK);
            }
            return c;
        });
    }

    /** Rounded button: grey Cancel or maroon confirm, like the form buttons. */
    private static JButton button(String text, Color fill, Color fg) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color c = fill;
                if (getModel().isRollover()) c = fill.equals(Theme.MAROON) ? Theme.MAROON_LIGHT : new Color(0xD3, 0xD1, 0xCC);
                g2.setColor(c);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setForeground(fg);
        b.setPreferredSize(new Dimension(Math.max(110, b.getFontMetrics(b.getFont()).stringWidth(text) + 36), 38));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }
}