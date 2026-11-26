package gui.merch;

import gui.Theme;

import javax.swing.*;
import java.awt.*;

/** Round avatar + a name at the top right of a screen ("Admin" or the fan's username). */
public class ProfileBadge extends JPanel {

    public ProfileBadge(String name) {
        setOpaque(false);
        setLayout(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        JComponent avatar = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0xD9, 0xD9, 0xE3));
                g2.fillOval(0, 0, 36, 36);
                g2.setColor(new Color(0x22, 0x22, 0x22));
                g2.fillOval(12, 7, 12, 12);                 // head
                g2.setClip(new java.awt.geom.Ellipse2D.Float(0, 0, 36, 36));
                g2.fillOval(7, 21, 22, 20);                 // shoulders
                g2.dispose();
            }
        };
        avatar.setPreferredSize(new Dimension(36, 36));
        JLabel label = new JLabel(name);
        label.setFont(Theme.BASE);
        add(avatar);
        add(label);
    }
}
