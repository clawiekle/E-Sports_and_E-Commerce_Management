package gui.team;

import javax.swing.*;
import java.awt.*;

/** JTable that displays a centered empty-state message when no teams match the search. */
public class TeamMessageTable extends JTable {
    private String emptyText = "";

    public TeamMessageTable(TeamTableModel model) { super(model); }

    public void setEmptyText(String text) {
        emptyText = text;
        repaint();
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (getRowCount() == 0 && emptyText != null && !emptyText.isEmpty()) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            g.setColor(new Color(0x77, 0x77, 0x77));
            FontMetrics metrics = g.getFontMetrics();
            int x = (getWidth() - metrics.stringWidth(emptyText)) / 2;
            int y = getHeight() / 2 + metrics.getAscent() / 2;
            g.drawString(emptyText, Math.max(8, x), y);
            g.dispose();
        }
    }
}
