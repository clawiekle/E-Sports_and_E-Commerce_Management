package gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;

/**
 * Confirmation popup in the app's own style (maroon card over a dimmed window, like the
 * "Team Supported!" card) instead of the plain system dialog. Cancel / X / Esc close it;
 * the confirm button closes it and runs onConfirm.
 */
public final class ConfirmCard extends JComponent {

    private static final Color GOLD = new Color(0xF2, 0xC1, 0x4E);

    private final JFrame frame;
    private final Component previousGlass;

    public static void show(JFrame frame, String title, String message, String confirmText, Runnable onConfirm) {
        ConfirmCard c = new ConfirmCard(frame, title, message, confirmText, onConfirm);
        frame.setGlassPane(c);
        c.setVisible(true);
        c.requestFocusInWindow();
    }

    private ConfirmCard(JFrame frame, String title, String message, String confirmText, Runnable onConfirm) {
        this.frame = frame;
        this.previousGlass = frame.getGlassPane();
        setOpaque(false);
        setLayout(new GridBagLayout());
        add(buildCard(title, message, confirmText, onConfirm));
        addMouseListener(new java.awt.event.MouseAdapter() { });           // block clicks behind
        addMouseMotionListener(new java.awt.event.MouseMotionAdapter() { });
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "close");
        getActionMap().put("close", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { close(); }
        });
    }

    private void close() {
        setVisible(false);
        frame.setGlassPane(previousGlass);
    }

    @Override protected void paintComponent(Graphics g) {
        g.setColor(new Color(0, 0, 0, 140));
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    private JComponent buildCard(String title, String message, String confirmText, Runnable onConfirm) {
        Theme.Card card = new Theme.Card(Theme.MAROON, 10);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(6, 22, 20, 10));
        card.setPreferredSize(new Dimension(340, 200));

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

        JLabel t = new JLabel(title, SwingConstants.CENTER);
        t.setFont(new Font("Arial", Font.BOLD, 20));
        t.setForeground(Theme.INK);
        t.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel m = new JLabel("<html><div style='text-align:center;width:230px'>" + message + "</div></html>",
                SwingConstants.CENTER);
        m.setFont(new Font("Arial", Font.PLAIN, 13));
        m.setForeground(new Color(0xE8, 0xD8, 0xD8));
        m.setAlignmentX(Component.CENTER_ALIGNMENT);
        m.setText("<html><div style='text-align:center;width:230px'>" + message + "</div></html>");
        m.setMaximumSize(m.getPreferredSize());   // keep BoxLayout from squeezing the wrapped text

        JButton cancel = pill("Cancel", false);
        cancel.addActionListener(e -> close());
        JButton ok = pill(confirmText, true);
        ok.addActionListener(e -> { close(); onConfirm.run(); });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(ok);
        buttons.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(0, 0, 0, 12));
        body.add(t);
        body.add(Box.createVerticalStrut(8));
        body.add(m);
        body.add(Box.createVerticalStrut(18));
        body.add(buttons);

        card.add(top, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    /** Rounded button: outlined cream (Cancel) or filled cream with maroon text (confirm). */
    private static JButton pill(String text, boolean filled) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth() - 1, h = getHeight() - 1;
                if (filled) {
                    g2.setColor(getModel().isRollover() ? GOLD : Theme.INK);
                    g2.fillRoundRect(0, 0, w, h, 8, 8);
                } else {
                    if (getModel().isRollover()) {
                        g2.setColor(Theme.MAROON_LIGHT);
                        g2.fillRoundRect(0, 0, w, h, 8, 8);
                    }
                    g2.setColor(Theme.INK);
                    g2.drawRoundRect(0, 0, w, h, 8, 8);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(new Font("Arial", Font.BOLD, 13));
        b.setForeground(filled ? Theme.MAROON : Theme.INK);
        b.setPreferredSize(new Dimension(110, 34));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }
}