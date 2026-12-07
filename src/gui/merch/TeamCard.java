package gui.merch;

import gui.Theme;
import model.Team;
import model.merch.TeamSummary;
import gui.team.TeamLogo;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * "Select a team" card: grey card with a maroon outline, the team logo,
 * a small "Team" caption, the team name in big letters and a small "View product" button.
 */
public class TeamCard extends JPanel {

    private static final Color FILL = new Color(0xDD, 0xDC, 0xD8);

    public TeamCard(TeamSummary summary, String buttonText, Runnable onClick) {
        Team team = summary.getTeam();
        setOpaque(false);
        setLayout(new GridBagLayout());
        setBorder(new EmptyBorder(14, 14, 16, 14));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText(summary.getProductCount() + (summary.getProductCount() == 1 ? " product" : " products"));

        JPanel column = new JPanel();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));

        TeamLogo logo = new TeamLogo(team, 52);
        logo.setAlignmentX(CENTER_ALIGNMENT);

        JLabel caption = new JLabel("Team");
        caption.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        caption.setForeground(new Color(0x55, 0x55, 0x55));
        caption.setAlignmentX(CENTER_ALIGNMENT);

        JLabel name = new JLabel(team.getTeamName().toUpperCase());
        name.setFont(new Font("Segoe UI", Font.BOLD, 22));
        name.setForeground(Color.BLACK);
        name.setAlignmentX(CENTER_ALIGNMENT);

        JButton button = smallButton(buttonText + "  ▸");
        button.addActionListener(e -> onClick.run());
        button.setAlignmentX(CENTER_ALIGNMENT);

        column.add(logo);
        column.add(Box.createVerticalStrut(8));
        column.add(caption);
        column.add(name);
        column.add(Box.createVerticalStrut(16));
        column.add(button);
        add(column);

        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { onClick.run(); }
        });
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(0, 0, 0, 30));                         // light shadow
        g2.fillRoundRect(2, 3, getWidth() - 3, getHeight() - 3, 10, 10);
        g2.setColor(FILL);
        g2.fillRoundRect(0, 0, getWidth() - 3, getHeight() - 4, 10, 10);
        g2.setColor(Theme.MAROON);
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawRoundRect(0, 0, getWidth() - 4, getHeight() - 5, 10, 10);
        g2.dispose();
    }

    /** Small maroon pill button ("View product", "Add To Cart"). */
    public static JButton smallButton(String text) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                Color fill = !isEnabled() ? new Color(150, 140, 142)
                        : getModel().isPressed() ? Theme.MAROON_DEEP
                        : getModel().isRollover() ? Theme.MAROON_DARK : Theme.MAROON;
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.setColor(Theme.INK);
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                        (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        b.setFont(new Font("Segoe UI", Font.BOLD, 11));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        FontMetrics fm = b.getFontMetrics(b.getFont());
        Dimension d = new Dimension(fm.stringWidth(text) + 30, 26);
        b.setPreferredSize(d);
        b.setMaximumSize(d);
        return b;
    }
}