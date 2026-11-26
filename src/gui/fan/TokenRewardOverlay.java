package gui.fan;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/**
 * "+5 Tokens" popup. It is installed as the frame's glass pane, so the whole dashboard
 * behind it is darkened and cannot be clicked until the X (or Esc) is pressed.
 *
 *   TokenRewardOverlay.show(frame, 5, () -> refreshStuff());
 */
public final class TokenRewardOverlay extends JComponent {

    private static final Color CREAM = new Color(255, 246, 224);
    private static final Color COIN = new Color(255, 224, 120);
    private static final Color INK = new Color(30, 22, 20);
    private static final Color MUTED = new Color(110, 100, 90);

    private final JFrame frame;
    private final Component previousGlassPane;
    private final Runnable onClosed;

    public static void show(JFrame frame, int amount, Runnable onClosed) {
        TokenRewardOverlay overlay = new TokenRewardOverlay(frame, amount, onClosed);
        frame.setGlassPane(overlay);
        overlay.setVisible(true);
        overlay.requestFocusInWindow();
    }

    private TokenRewardOverlay(JFrame frame, int amount, Runnable onClosed) {
        this.frame = frame;
        this.previousGlassPane = frame.getGlassPane();
        this.onClosed = onClosed;

        setOpaque(false);
        setLayout(new GridBagLayout());
        add(buildCard(amount));

        // swallow every mouse event so nothing behind the popup can be clicked
        addMouseListener(new MouseAdapter() {});
        addMouseMotionListener(new MouseMotionAdapter() {});
        addMouseWheelListener(e -> {});

        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "close");
        getActionMap().put("close", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { close(); }
        });
    }

    private void close() {
        setVisible(false);
        frame.setGlassPane(previousGlassPane);
        if (onClosed != null) onClosed.run();
    }

    @Override protected void paintComponent(Graphics g) {
        g.setColor(new Color(0, 0, 0, 150)); // darken the dashboard
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    // ----------------------------------------------------------------- card

    private JPanel buildCard(int amount) {
        RoundedCard card = new RoundedCard(CREAM, 28);
        card.setLayout(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(8, 14, 20, 14));
        card.setPreferredSize(new Dimension(310, 250));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        top.setOpaque(false);
        top.add(new CloseButton());
        card.add(top, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        CoinIcon coin = new CoinIcon();
        coin.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel amountLabel = new JLabel("+" + amount + " Tokens", SwingConstants.CENTER);
        amountLabel.setFont(new Font("Segoe UI", Font.BOLD, 34));
        amountLabel.setForeground(INK);
        amountLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel sub = new JLabel("Login reward received.", SwingConstants.CENTER);
        sub.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        sub.setForeground(new Color(70, 60, 55));
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel line = new JPanel();
        line.setBackground(new Color(0, 0, 0, 35));
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        line.setPreferredSize(new Dimension(10, 1));
        line.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel info = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        info.setOpaque(false);
        info.setAlignmentX(Component.CENTER_ALIGNMENT);
        info.add(new InfoIcon());
        JLabel infoText = new JLabel("Your token balance has been updated.");
        infoText.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
        infoText.setForeground(MUTED);
        info.add(infoText);

        body.add(coin);
        body.add(Box.createVerticalStrut(4));
        body.add(amountLabel);
        body.add(Box.createVerticalStrut(6));
        body.add(sub);
        body.add(Box.createVerticalStrut(16));
        body.add(line);
        body.add(Box.createVerticalStrut(14));
        body.add(info);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    // ------------------------------------------------------- custom widgets

    private static class RoundedCard extends JPanel {
        private final Color fill;
        private final int arc;

        RoundedCard(Color fill, int arc) {
            this.fill = fill;
            this.arc = arc;
            setOpaque(false);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            g2.dispose();
        }
    }

    /** The "x" in the top-right corner of the card. */
    private class CloseButton extends JButton {
        CloseButton() {
            setPreferredSize(new Dimension(28, 28));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Close");
            addActionListener(e -> close());
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (getModel().isRollover()) {
                g2.setColor(new Color(0, 0, 0, 20));
                g2.fillOval(0, 0, getWidth(), getHeight());
            }
            g2.setColor(INK);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int c = getWidth() / 2, r = 5;
            g2.drawLine(c - r, c - r, c + r, c + r);
            g2.drawLine(c - r, c + r, c + r, c - r);
            g2.dispose();
        }
    }

    /** Yellow disc with two overlapping coins. */
    private static class CoinIcon extends JComponent {
        CoinIcon() {
            Dimension d = new Dimension(64, 64);
            setPreferredSize(d);
            setMinimumSize(d);
            setMaximumSize(d);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(COIN);
            g2.fillOval(0, 0, 63, 63);
            g2.setColor(INK);
            g2.setStroke(new BasicStroke(2.2f));
            g2.drawOval(15, 14, 24, 24);
            g2.drawOval(24, 24, 24, 24);
            g2.dispose();
        }
    }

    /** Small circled "i". */
    private static class InfoIcon extends JComponent {
        InfoIcon() {
            Dimension d = new Dimension(13, 13);
            setPreferredSize(d);
            setMinimumSize(d);
            setMaximumSize(d);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(MUTED);
            g2.setStroke(new BasicStroke(1f));
            g2.drawOval(0, 0, 11, 11);
            g2.fillRect(5, 5, 2, 4);
            g2.fillRect(5, 2, 2, 2);
            g2.dispose();
        }
    }
}
