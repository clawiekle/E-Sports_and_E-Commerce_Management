package gui.team;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

/** Rounded search field with magnifier and placeholder text for the Team dashboard. */
public class TeamSearchField extends JTextField {
    private final String placeholder;
    private static final Color GRAY = new Color(0xE2, 0xE1, 0xDD);
    private static final Color GRID = new Color(0xD0, 0xCF, 0xCB);

    public TeamSearchField(String placeholder) {
        this.placeholder = placeholder;
        setOpaque(false);
        setFont(new Font("Segoe UI", Font.PLAIN, 13));
        setForeground(Color.BLACK);
        setCaretColor(Color.BLACK);
        setBorder(new EmptyBorder(0, 38, 0, 12));
        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent event) { repaint(); }
            @Override public void focusLost(FocusEvent event) { repaint(); }
        });
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(GRAY);
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
        g.setColor(GRID);
        g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
        int centerY = getHeight() / 2;
        g.setColor(new Color(0x88, 0x88, 0x88));
        g.setStroke(new BasicStroke(1.6f));
        g.drawOval(13, centerY - 8, 11, 11);
        g.drawLine(22, centerY + 1, 27, centerY + 7);
        g.dispose();
        super.paintComponent(graphics);

        if (getText().isEmpty() && !hasFocus()) {
            Graphics2D hint = (Graphics2D) graphics.create();
            hint.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            hint.setFont(getFont().deriveFont(12f));
            hint.setColor(new Color(0x88, 0x88, 0x88));
            FontMetrics metrics = hint.getFontMetrics();
            hint.drawString(placeholder, 38,
                    (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
            hint.dispose();
        }
    }
}
