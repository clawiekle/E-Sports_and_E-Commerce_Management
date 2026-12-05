package gui.team;

import javax.swing.*;
import javax.swing.table.TableCellRenderer;
import java.awt.*;

/** Renders the edit and delete icon buttons in the dashboard Actions column. */
public class TeamActionsRenderer extends JPanel implements TableCellRenderer {
    public TeamActionsRenderer() {
        setLayout(new FlowLayout(FlowLayout.CENTER, 8, 5));
        setOpaque(false);
        add(makeButton("/icons/edit.png", "\u270E", new Color(0x2B, 0x2B, 0x2B)));
        add(makeButton("/icons/delete.png", "\uD83D\uDDD1", new Color(0xD9, 0x4A, 0x4A)));
    }

    private JButton makeButton(String iconPath, String fallback, Color foreground) {
        JButton button = new JButton();
        java.net.URL url = getClass().getResource(iconPath);
        if (url != null) {
            ImageIcon icon = new ImageIcon(url);
            button.setIcon(new ImageIcon(icon.getImage().getScaledInstance(16, 16, Image.SCALE_SMOOTH)));
        } else {
            button.setText(fallback);
            button.setForeground(foreground);
            button.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 16));
        }
        button.setPreferredSize(new Dimension(34, 28));
        button.setMargin(new Insets(0, 0, 0, 0));
        button.setFocusable(false);
        button.setBackground(new Color(0xF0, 0xF0, 0xF0));
        button.setBorder(BorderFactory.createLineBorder(new Color(0xBB, 0xBB, 0xBB)));
        return button;
    }

    @Override public Component getTableCellRendererComponent(JTable table, Object value,
            boolean selected, boolean focus, int row, int column) {
        setOpaque(selected);
        setBackground(new Color(0xCE, 0xCD, 0xC8));
        return this;
    }
}
