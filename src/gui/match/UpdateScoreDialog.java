package gui.match;

import gui.Theme;
import model.MatchEntry;
import model.Team;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;

/** "Update Score" dialog from the mockup: pick who won the current game, over a dimmed window. */
final class UpdateScoreDialog {

    private UpdateScoreDialog() { }

    /** Returns the chosen winner, or null when the admin cancels. */
    static Team ask(Component parent, MatchEntry match, int gameNo) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(parent), "Update Score",
                Dialog.ModalityType.DOCUMENT_MODAL);
        Team[] result = new Team[1];
        dialog.setUndecorated(true);
        dialog.setContentPane(content(match, gameNo,
                winner -> { result[0] = winner; dialog.dispose(); }, dialog::dispose));
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();

        JRootPane root = SwingUtilities.getRootPane(parent);
        Component previousGlass = root.getGlassPane();
        JComponent shade = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(new Color(0, 0, 0, 56));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        shade.addMouseListener(new MouseAdapter() { });
        root.setGlassPane(shade);
        shade.setVisible(true);
        try {
            dialog.setLocationRelativeTo(parent);
            dialog.setVisible(true);   // blocks until closed
        } finally {
            shade.setVisible(false);
            root.setGlassPane(previousGlass);
        }
        return result[0];
    }

    static JPanel content(MatchEntry match, int gameNo,
                          java.util.function.Consumer<Team> onSave, Runnable onCancel) {
        JPanel panel = new JPanel();
        panel.setBackground(Theme.CREAM);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.MAROON_LIGHT), new EmptyBorder(18, 22, 18, 22)));

        JLabel title = new JLabel("UPDATE SCORE");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        JLabel question = new JLabel("Game " + gameNo + "  ·  Who won this game?");
        question.setFont(Theme.BASE);

        Team[] chosen = new Team[1];
        Theme.Btn save = new Theme.Btn("Save Result", Theme.MAROON, Color.WHITE);
        save.setEnabled(false);
        save.addActionListener(e -> onSave.accept(chosen[0]));
        Theme.Btn cancel = new Theme.Btn("Cancel", Theme.CARD_GRAY, Theme.TEXT_DARK);
        cancel.addActionListener(e -> onCancel.run());

        panel.add(left(title));
        panel.add(Box.createVerticalStrut(10));
        panel.add(left(question));

        ButtonGroup group = new ButtonGroup();
        for (Team team : new Team[]{match.getTeam1(), match.getTeam2()}) {
            WinnerOption option = new WinnerOption(team.getTeamName());
            option.addActionListener(e -> {
                chosen[0] = team;
                save.setEnabled(true);
            });
            group.add(option);
            panel.add(Box.createVerticalStrut(10));
            panel.add(left(option));
        }

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(save);
        panel.add(Box.createVerticalStrut(16));
        panel.add(left(buttons));
        return panel;
    }

    private static JComponent left(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    /** Outlined box with a radio circle and the team name. */
    private static class WinnerOption extends JRadioButton {
        WinnerOption(String teamName) {
            super(teamName);
            setFont(Theme.BOLD);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            Dimension size = new Dimension(290, 42);
            setPreferredSize(size);
            setMaximumSize(size);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(Theme.CARD_GRAY);
            g2.fillRoundRect(0, 0, w - 1, h - 1, 8, 8);
            g2.setColor(Theme.MAROON_LIGHT);
            g2.setStroke(new BasicStroke(isSelected() ? 2f : 1f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, 8, 8);
            g2.setStroke(new BasicStroke(1.3f));
            g2.setColor(Theme.MAROON);
            g2.drawOval(12, h / 2 - 7, 14, 14);
            if (isSelected()) g2.fillOval(15, h / 2 - 4, 9, 9);
            g2.setColor(Theme.TEXT_DARK);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(getText(), 36, (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}
