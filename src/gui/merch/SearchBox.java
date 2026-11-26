package gui.merch;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;

/** Rounded grey search box with a magnifier and a placeholder. Calls onChange on every keystroke. */
public class SearchBox extends JTextField {

    private static final Color FILL = new Color(0xE2, 0xE1, 0xDD);
    private static final Color LINE = new Color(0xD0, 0xCF, 0xCB);
    private final String placeholder;

    public SearchBox(String placeholder, Runnable onChange) {
        this.placeholder = placeholder;
        setOpaque(false);
        setFont(new Font("Segoe UI", Font.PLAIN, 13));
        setForeground(Color.BLACK);
        setCaretColor(Color.BLACK);
        setBorder(new EmptyBorder(0, 38, 0, 12));
        setPreferredSize(new Dimension(230, 38));
        getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { onChange.run(); }
            @Override public void removeUpdate(DocumentEvent e) { onChange.run(); }
            @Override public void changedUpdate(DocumentEvent e) { onChange.run(); }
        });
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(FILL);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
        g2.setColor(LINE);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);

        int cy = getHeight() / 2;                 // magnifier
        g2.setColor(new Color(0x88, 0x88, 0x88));
        g2.setStroke(new BasicStroke(1.6f));
        g2.drawOval(13, cy - 8, 11, 11);
        g2.drawLine(22, cy + 1, 27, cy + 7);
        g2.dispose();

        super.paintComponent(g);

        if (getText().isEmpty()) {
            Graphics2D p = (Graphics2D) g.create();
            p.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            p.setFont(getFont().deriveFont(12f));
            p.setColor(new Color(0x88, 0x88, 0x88));
            FontMetrics fm = p.getFontMetrics();
            p.drawString(placeholder, 38, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            p.dispose();
        }
    }
}
