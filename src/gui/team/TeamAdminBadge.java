package gui.team;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;

/** Small Admin avatar/name component shown in the Team screens. */
public class TeamAdminBadge extends JPanel {
    public TeamAdminBadge() {
        setOpaque(false);
        setLayout(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        JComponent avatar = new JComponent() {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(0xD9, 0xD9, 0xE3));
                g.fillOval(0, 0, 36, 36);
                g.setColor(new Color(0x22, 0x22, 0x22));
                g.fillOval(12, 7, 12, 12);
                g.setClip(new Ellipse2D.Float(0, 0, 36, 36));
                g.fillOval(7, 21, 22, 20);
                g.dispose();
            }
        };
        avatar.setPreferredSize(new Dimension(36, 36));
        JLabel name = new JLabel("Admin");
        name.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        add(avatar);
        add(name);
    }
}
