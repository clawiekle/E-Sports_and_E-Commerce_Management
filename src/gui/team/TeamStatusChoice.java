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
                g.setColor(isSelected() ? color : new Color(0xF0, 0xEF, 0xEB));
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g.setColor(color);
                g.setStroke(new BasicStroke(1.2f));
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        choice.setFont(new Font("Segoe UI", Font.BOLD, 12));
        choice.setForeground(color);
        choice.setOpaque(false);
        choice.setContentAreaFilled(false);
        choice.setFocusPainted(false);
        choice.setBorderPainted(false);
        choice.setPreferredSize(new Dimension(129, 36));
        choice.setMinimumSize(new Dimension(100, 36));
        choice.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        choice.addItemListener(e -> choice.setForeground(choice.isSelected() ? Color.WHITE : color));
        return choice;
    }
}
