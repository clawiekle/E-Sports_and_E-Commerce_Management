package gui.team;

import javax.swing.*;
import java.awt.*;

/** Factory for the green Active and red Inactive choices on the Edit Team form. */
public final class TeamStatusChoice {
    private TeamStatusChoice() { }

    public static JToggleButton create(String text, Color color) {
        JToggleButton choice = new JToggleButton(text) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // same light fill / dark text as the StatusPill once chosen
                Color[] pill = gui.StatusPill.colors(getText());
                int h = getHeight() - 1;
                g.setColor(isSelected() ? pill[0] : new Color(0xF0, 0xEF, 0xEB));
                g.fillRoundRect(0, 0, getWidth() - 1, h, h, h);
                g.setColor(pill[1]);
                g.setStroke(new BasicStroke(isSelected() ? 1.8f : 1.2f));
                g.drawRoundRect(0, 0, getWidth() - 1, h, h, h);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        choice.setFont(new Font("Arial", Font.BOLD, 12));
        choice.setForeground(gui.StatusPill.colors(text)[1]);
        choice.setOpaque(false);
        choice.setContentAreaFilled(false);
        choice.setFocusPainted(false);
        choice.setBorderPainted(false);
        choice.setPreferredSize(new Dimension(129, 36));
        choice.setMinimumSize(new Dimension(100, 36));
        choice.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        // text keeps the pill colour whether chosen or not
        return choice;
    }
}