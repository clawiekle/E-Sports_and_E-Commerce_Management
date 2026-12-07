package gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Warning box shown in the middle of a panel ("Stock is required.", ...).
 * It closes by itself after 3 seconds or when it is clicked.
 */
public final class CenterNotice {

    private static JComponent current;
    private static Timer timer;

    private CenterNotice() { }

    public static void show(JComponent over, String message) {
        JRootPane root = SwingUtilities.getRootPane(over);
        if (root == null) {   // not on screen yet
            JOptionPane.showMessageDialog(over, message, "Notice", JOptionPane.WARNING_MESSAGE);
            return;
        }
        hide();
        JLayeredPane layer = root.getLayeredPane();

        JLabel text = new JLabel("<html><div style='text-align:center;width:300px;'>" + message + "</div></html>",
                SwingConstants.CENTER);
        text.setFont(new Font("Segoe UI", Font.BOLD, 15));
        text.setForeground(Theme.MAROON);

        JLabel icon = new JLabel("!", SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.MAROON);
                g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        icon.setFont(new Font("Segoe UI", Font.BOLD, 18));
        icon.setForeground(Color.WHITE);
        icon.setPreferredSize(new Dimension(32, 32));
        JPanel iconRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        iconRow.setOpaque(false);
        iconRow.add(icon);

        JPanel box = new JPanel(new BorderLayout(0, 10)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0, 0, 0, 40));
                g2.fillRoundRect(3, 4, getWidth() - 4, getHeight() - 4, 18, 18);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth() - 4, getHeight() - 5, 18, 18);
                g2.setColor(Theme.MAROON);
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(1, 1, getWidth() - 6, getHeight() - 7, 18, 18);
                g2.dispose();
            }
        };
        box.setOpaque(false);
        box.setBorder(new EmptyBorder(18, 28, 22, 32));
        box.add(iconRow, BorderLayout.NORTH);
        box.add(text, BorderLayout.CENTER);
        box.setSize(box.getPreferredSize());

        Point center = SwingUtilities.convertPoint(over, over.getWidth() / 2, over.getHeight() / 2, layer);
        box.setLocation(center.x - box.getWidth() / 2, center.y - box.getHeight() / 2);
        box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        box.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { hide(); }
        });

        current = box;
        layer.add(box, JLayeredPane.POPUP_LAYER);
        layer.revalidate();
        layer.repaint();
        Toolkit.getDefaultToolkit().beep();

        timer = new Timer(3000, e -> hide());
        timer.setRepeats(false);
        timer.start();
    }

    public static void hide() {
        if (timer != null) timer.stop();
        if (current != null && current.getParent() != null) {
            Container parent = current.getParent();
            parent.remove(current);
            parent.repaint();
        }
        current = null;
    }
}