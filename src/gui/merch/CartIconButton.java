package gui.merch;

import gui.Theme;

import javax.swing.*;
import java.awt.*;
import java.util.function.IntSupplier;

/** Small outlined cart icon with a red number dot when the cart is not empty. */
public class CartIconButton extends JButton {

    private final IntSupplier count;

    public CartIconButton(IntSupplier count) {
        this.count = count;
        setPreferredSize(new Dimension(36, 34));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setToolTipText("View cart");
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // outlined square like the design
        g2.setColor(getModel().isRollover() ? new Color(0xEE, 0xE3, 0xE5) : Theme.CREAM);
        g2.fillRect(4, 6, 26, 24);
        g2.setColor(Theme.MAROON);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRect(4, 6, 26, 24);

        // cart
        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine(9, 12, 12, 12);
        g2.drawLine(12, 12, 14, 22);
        g2.drawLine(14, 22, 24, 22);
        g2.drawLine(13, 15, 26, 15);
        g2.drawLine(26, 15, 24, 20);
        g2.drawLine(24, 20, 14, 20);
        g2.fillOval(14, 24, 3, 3);
        g2.fillOval(22, 24, 3, 3);

        int n = count.getAsInt();
        if (n > 0) {
            String text = n > 9 ? "9+" : String.valueOf(n);
            g2.setColor(new Color(0xD3, 0x2F, 0x2F));
            g2.fillOval(getWidth() - 14, 0, 13, 13);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 8));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, getWidth() - 14 + (13 - fm.stringWidth(text)) / 2,
                    (13 - fm.getHeight()) / 2 + fm.getAscent());
        }
        g2.dispose();
    }
}