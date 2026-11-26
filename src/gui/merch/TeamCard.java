package gui.merch;

import gui.Theme;
import model.Team;
import model.merch.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Card for one team: round initials badge, name, game, product count and an action button. */
public class TeamCard extends Theme.Card {

    public TeamCard(TeamSummary summary, String buttonText, Runnable onClick) {
        super(Theme.CARD_GRAY, 20);
        Team team = summary.getTeam();
        setLayout(new BorderLayout(0, 10));
        setBorder(new EmptyBorder(20, 20, 18, 20));

        // round badge with the first letters of the team name
        String initials = initials(team.getTeamName());
        JComponent badge = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(Theme.MAROON);
                g2.fillOval(0, 0, 64, 64);
                g2.setColor(Theme.INK);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 22));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(initials, (64 - fm.stringWidth(initials)) / 2, (64 - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        badge.setPreferredSize(new Dimension(64, 64));
        JPanel badgeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        badgeRow.setOpaque(false);
        badgeRow.add(badge);

        JLabel name = new JLabel(team.getTeamName());
        name.setFont(new Font("Segoe UI", Font.BOLD, 18));
        name.setForeground(Color.BLACK);
        JLabel game = new JLabel(team.getGameName() == null ? " " : team.getGameName());
        game.setFont(Theme.BASE);
        game.setForeground(Theme.TEXT_MUTED);
        int n = summary.getProductCount();
        JLabel count = new JLabel(n + (n == 1 ? " product" : " products"));
        count.setFont(Theme.BOLD);
        count.setForeground(Theme.MAROON);

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        name.setAlignmentX(LEFT_ALIGNMENT);
        game.setAlignmentX(LEFT_ALIGNMENT);
        count.setAlignmentX(LEFT_ALIGNMENT);
        info.add(name);
        info.add(Box.createVerticalStrut(2));
        info.add(game);
        info.add(Box.createVerticalStrut(8));
        info.add(count);

        JButton button = new Theme.Btn(buttonText, Theme.MAROON, Theme.INK);
        button.addActionListener(e -> onClick.run());
        JPanel buttonRow = new JPanel(new BorderLayout());
        buttonRow.setOpaque(false);
        buttonRow.add(button, BorderLayout.CENTER);

        add(badgeRow, BorderLayout.NORTH);
        add(info, BorderLayout.CENTER);
        add(buttonRow, BorderLayout.SOUTH);
    }

    // "Team Alpha" -> "TA", "Falcons" -> "FA"
    static String initials(String name) {
        if (name == null || name.trim().isEmpty()) return "?";
        String[] words = name.trim().split("\\s+");
        String s = words.length > 1 ? "" + words[0].charAt(0) + words[1].charAt(0)
                : name.trim().substring(0, Math.min(2, name.trim().length()));
        return s.toUpperCase();
    }
}
