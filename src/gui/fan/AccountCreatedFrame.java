package gui.fan;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;

/** "Account Created!" screen shown right after a fan registers. */
public class AccountCreatedFrame extends JFrame {

    private static final Color CREAM = new Color(250, 244, 228);
    private static final Color MAROON = new Color(84, 14, 32);
    private static final Color GREEN = new Color(46, 139, 50);
    private static final Color INK = new Color(30, 22, 20);

    /** Put your background picture at src/image/login_bg.png (falls back to a dark gradient). */
    private static final String BG_IMAGE = "/image/login_bg.png";

    public AccountCreatedFrame(Runnable onContinue) {
        super("E-Sports & E-Commerce Management");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(960, 680);
        setMinimumSize(new Dimension(640, 480));
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);        // open maximized: fill the whole screen

        BackgroundPanel background = new BackgroundPanel();
        background.setLayout(new GridBagLayout());
        background.add(buildCard(onContinue));
        setContentPane(background);
    }

    private JPanel buildCard(Runnable onContinue) {
        RoundedCard card = new RoundedCard(CREAM, 44);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(26, 34, 30, 34));
        card.setPreferredSize(new Dimension(400, 320));

        CheckIcon check = new CheckIcon();
        check.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("ACCOUNT CREATED!", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 28));
        title.setForeground(INK);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel message = new JLabel(
                "<html><div style='text-align:center'>Your account has been created successfully.<br>"
                        + "You're all set to get started.</div></html>", SwingConstants.CENTER);
        message.setFont(new Font("Arial", Font.PLAIN, 13));
        message.setForeground(new Color(70, 60, 55));
        message.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel line = new JPanel();
        line.setBackground(new Color(0, 0, 0, 40));
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        line.setPreferredSize(new Dimension(10, 1));
        line.setAlignmentX(Component.CENTER_ALIGNMENT);

        PillButton goBtn = new PillButton("GO TO DASHBOARD  \u2192");
        goBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        goBtn.addActionListener(e -> {
            dispose();
            onContinue.run();
        });
        getRootPane().setDefaultButton(goBtn);

        card.add(check);
        card.add(Box.createVerticalStrut(6));
        card.add(title);
        card.add(Box.createVerticalStrut(14));
        card.add(message);
        card.add(Box.createVerticalStrut(20));
        card.add(line);
        card.add(Box.createVerticalStrut(22));
        card.add(goBtn);
        return card;
    }

    // ------------------------------------------------------- custom widgets

    private static class BackgroundPanel extends JPanel {
        private final BufferedImage image = load();

        private static BufferedImage load() {
            URL url = AccountCreatedFrame.class.getResource(BG_IMAGE);
            if (url == null) return null;
            try {
                return ImageIO.read(url);
            } catch (IOException e) {
                return null;
            }
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int w = getWidth(), h = getHeight();
            if (image != null) {
                // "cover": fill the window, crop the overflow
                double scale = Math.max((double) w / image.getWidth(), (double) h / image.getHeight());
                int iw = (int) (image.getWidth() * scale), ih = (int) (image.getHeight() * scale);
                g2.drawImage(image, (w - iw) / 2, (h - ih) / 2, iw, ih, null);
            } else {
                g2.setPaint(new GradientPaint(0, 0, new Color(20, 8, 12), 0, h, new Color(70, 16, 30)));
                g2.fillRect(0, 0, w, h);
            }
            g2.setColor(new Color(0, 0, 0, 70));
            g2.fillRect(0, 0, w, h);
            g2.dispose();
        }
    }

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

    /** Green circle with a check mark. */
    private static class CheckIcon extends JComponent {
        CheckIcon() {
            Dimension d = new Dimension(84, 84);
            setPreferredSize(d);
            setMinimumSize(d);
            setMaximumSize(d);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setColor(GREEN);
            g2.setStroke(new BasicStroke(5f));
            g2.drawOval(5, 5, 74, 74);

            Path2D tick = new Path2D.Float();
            tick.moveTo(24, 43);
            tick.lineTo(37, 56);
            tick.lineTo(60, 29);
            g2.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(tick);
            g2.dispose();
        }
    }

    private static class PillButton extends JButton {
        PillButton(String text) {
            super(text);
            setFont(new Font("Arial", Font.BOLD, 13));
            setForeground(Color.WHITE);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            Dimension d = new Dimension(190, 40);
            setPreferredSize(d);
            setMaximumSize(d);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            Color fill = MAROON;
            if (getModel().isPressed()) fill = MAROON.darker();
            else if (getModel().isRollover()) fill = new Color(112, 24, 46);

            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());

            g2.setColor(getForeground());
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            int x = (getWidth() - fm.stringWidth(getText())) / 2;
            int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(getText(), x, y);
            g2.dispose();
        }
    }
}