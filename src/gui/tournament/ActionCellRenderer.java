package gui.tournament;

import javax.swing.*;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.net.URL;

public class ActionCellRenderer extends JPanel implements TableCellRenderer {

    public ActionCellRenderer() {
        setLayout(new FlowLayout(FlowLayout.CENTER, 8, 5));
        add(makeBtn("/icons/edit.png", "\u270E", new Color(0x2B2B2B)));
        add(makeBtn("/icons/delete.png", "\uD83D\uDDD1", new Color(0xD9534F)));
    }

    private static JButton makeBtn(String iconPath, String fallback, Color fg) {
        JButton b = new JButton();
        URL url = ActionCellRenderer.class.getResource(iconPath);
        if (url != null) {
            b.setIcon(new ImageIcon(new ImageIcon(url).getImage()
                    .getScaledInstance(16, 16, Image.SCALE_SMOOTH)));
        } else {
            b.setText(fallback);
            b.setForeground(fg);
        }

        b.setPreferredSize(new Dimension(28, 28));
        b.setMargin(new Insets(0, 0, 0, 0));
        b.setFocusable(false);
        b.setBackground(new Color(0xF0F0F0));
        b.setBorder(BorderFactory.createLineBorder(new Color(0xBBBBBB)));
        return b;
    }

    @Override
    public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                   boolean focus, int row, int col) {
        setOpaque(sel);
        setBackground(TournamentPanel.SELECT_GRAY);
        return this;
    }
}