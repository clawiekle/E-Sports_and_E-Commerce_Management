package gui.team;

import javax.swing.*;
import javax.swing.table.TableCellRenderer;
import java.awt.*;

/** Renders Active/Inactive as rounded green/red badges in the dashboard table. */
public class TeamStatusRenderer implements TableCellRenderer {
    @Override public Component getTableCellRendererComponent(JTable table, Object value,
            boolean selected, boolean focus, int row, int column) {
        String status = value == null ? "" : value.toString();
        JLabel badge = new JLabel(status, SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color badgeColor = status.equalsIgnoreCase("Active") ? new Color(0x3E, 0x7D, 0x4F)
                        : status.equalsIgnoreCase("Inactive") ? new Color(0xC9, 0x4B, 0x4B)
                        : new Color(0x77, 0x77, 0x77);
                g.setColor(badgeColor);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        badge.setOpaque(false);
        badge.setForeground(Color.WHITE);
        badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        badge.setPreferredSize(new Dimension(84, 22));

        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setOpaque(selected);
        wrapper.setBackground(new Color(0xCE, 0xCD, 0xC8));
        wrapper.add(badge);
        return wrapper;
    }
}
