package gui.tournament;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;

public class StatusCellRenderer extends DefaultTableCellRenderer {

    static Color colorFor(String status) {
        switch (status.trim().toLowerCase()) {
            case "ongoing":   return Color.decode("#975E26");
            case "upcoming":  return Color.decode("#2F6DB5");
            case "completed": return Color.decode("#3E7D4F");
            case "cancelled":
            case "canceled":  return Color.decode("#A83232");
            default:          return Color.GRAY;
        }
    }

    @Override
    public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                   boolean focus, int row, int col) {
        String status = v == null ? "" : v.toString();

        JLabel badge = new JLabel(status, SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(colorFor(status));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        badge.setOpaque(false);
        badge.setForeground(Color.WHITE);
        badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        badge.setPreferredSize(new Dimension(84, 22));

        JPanel wrap = new JPanel(new GridBagLayout()); // centers the badge in the cell
        wrap.setOpaque(sel);
        wrap.setBackground(TournamentPanel.SELECT_GRAY);
        wrap.add(badge);
        return wrap;
    }
}