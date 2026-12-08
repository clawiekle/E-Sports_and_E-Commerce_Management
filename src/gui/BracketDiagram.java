package gui;

import dsa.BracketTree;
import dsa.MatchNode;
import model.Team;

import javax.swing.*;
import java.awt.*;

/**
 * Draws the bracket tree like the mockup: one card per match (two teams with their scores),
 * a heading above every round, and the WINNER box to the right of the final.
 */
public class BracketDiagram extends JPanel {

    private static final int CARD_W = 190;
    private static final int CARD_H = 76;
    private static final int SLOT_H = 108;     // vertical space of one first-round match
    private static final int COL_GAP = 72;
    private static final int WINNER_W = 160;
    private static final int WINNER_H = 60;
    private static final int LEFT = 24;
    private static final int TOP = 44;        // room for the round headings

    private static final Color CARD_FILL = new Color(0xDA, 0xDA, 0xDA);

    private static final Font NAME_FONT = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font HEADING_FONT = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font WINNER_FONT = new Font("Segoe UI", Font.BOLD, 16);

    private final BracketTree tree;

    public BracketDiagram(BracketTree tree) {
        this.tree = tree;
        setBackground(Theme.CREAM);
        int firstRoundMatches = tree.getLeafCount() / 2;
        int width = LEFT * 2 + tree.getRounds() * (CARD_W + COL_GAP) + WINNER_W;
        int height = TOP + firstRoundMatches * SLOT_H + 16;
        setPreferredSize(new Dimension(width, height));
    }

    /** The bracket inside a scroll pane, centred both ways when it is smaller than the view. */
    public static JScrollPane inScroll(BracketTree tree) {
        JPanel holder = new JPanel(new GridBagLayout());
        holder.setBackground(Theme.CREAM);
        holder.setBorder(BorderFactory.createEmptyBorder(16, 8, 16, 8));
        holder.add(new BracketDiagram(tree));
        JScrollPane scroll = new JScrollPane(holder);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.CREAM);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getHorizontalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g2.setFont(HEADING_FONT);
        g2.setColor(Theme.TEXT_MUTED);
        for (int round = 1; round <= tree.getRounds(); round++) {
            drawCentered(g2, heading(round), columnX(round), CARD_W, 18);
        }

        drawMatch(g2, tree.getRoot(), 0);
        drawWinner(g2);
        g2.dispose();
    }

    private String heading(int round) {
        int fromFinal = tree.getRounds() - round;
        if (fromFinal == 0) return "Finals";
        if (fromFinal == 1) return "Semi Finals";
        if (fromFinal == 2) return "Quarter Finals";
        return "Round of " + (2 << fromFinal);
    }

    private int columnX(int round) { return LEFT + (round - 1) * (CARD_W + COL_GAP); }

    /** Vertical centre of the match at the given position (0 = top) within its round. */
    private int centerY(int round, int index) {
        int span = SLOT_H << (round - 1);
        return TOP + index * span + span / 2;
    }

    /** Walks the tree from the final down to the first round, drawing every match and its connectors. */
    private void drawMatch(Graphics2D g2, MatchNode node, int index) {
        int round = node.getRound();
        int x = columnX(round);
        int cy = centerY(round, index);

        if (round > 1) {
            int mid = x - COL_GAP / 2;
            int upper = centerY(round - 1, 2 * index);
            int lower = centerY(round - 1, 2 * index + 1);
            g2.setColor(Theme.MAROON);
            g2.setStroke(new BasicStroke(1f));
            g2.drawLine(mid - COL_GAP / 2, upper, mid, upper);
            g2.drawLine(mid - COL_GAP / 2, lower, mid, lower);
            g2.drawLine(mid, upper, mid, lower);
            g2.drawLine(mid, cy, x, cy);
            drawMatch(g2, node.getLeft(), 2 * index);
            drawMatch(g2, node.getRight(), 2 * index + 1);
        }
        drawCard(g2, node, x, cy - CARD_H / 2);
    }

    private void drawCard(Graphics2D g2, MatchNode node, int x, int y) {
        g2.setColor(CARD_FILL);
        g2.fillRoundRect(x, y, CARD_W, CARD_H, 8, 8);
        g2.setColor(Theme.MAROON_LIGHT);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(x, y, CARD_W, CARD_H, 8, 8);

        // only a first-round slot can be a bye; later empty slots are still to be decided
        boolean bye1 = node.getLeft().isLeaf() && node.getLeft().isBye();
        boolean bye2 = node.getRight().isLeaf() && node.getRight().isBye();
        drawRow(g2, x, y + 6, node.getTeam1(), bye1, node.isPlayed() ? String.valueOf(node.getScore1()) : "");
        drawRow(g2, x, y + CARD_H / 2 + 1, node.getTeam2(), bye2, node.isPlayed() ? String.valueOf(node.getScore2()) : "");
    }

    private void drawRow(Graphics2D g2, int x, int y, Team team, boolean bye, String score) {
        String name = bye ? "BYE" : team == null ? "TBD" : team.getTeamName();
        g2.setFont(NAME_FONT);
        g2.setColor(team == null ? Theme.TEXT_MUTED : Theme.TEXT_DARK);
        FontMetrics fm = g2.getFontMetrics();
        int baseline = y + (CARD_H / 2 - 8 - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(fit(fm, name, CARD_W - 44), x + 10, baseline);
        g2.drawString(score, x + CARD_W - 10 - fm.stringWidth(score), baseline);
    }

    private void drawWinner(Graphics2D g2) {
        int finalRight = columnX(tree.getRounds()) + CARD_W;
        int cy = centerY(tree.getRounds(), 0);
        int x = finalRight + COL_GAP;
        int y = cy - WINNER_H / 2;

        g2.setColor(Theme.MAROON);
        g2.setStroke(new BasicStroke(1f));
        g2.drawLine(finalRight, cy, x, cy);

        g2.setFont(HEADING_FONT);
        g2.setColor(Theme.TEXT_DARK);
        drawCentered(g2, "WINNER", x, WINNER_W, y - 8);

        g2.setColor(Theme.MAROON);
        g2.fillRoundRect(x, y, WINNER_W, WINNER_H, 8, 8);
        Team champion = tree.getChampion();
        String name = champion == null ? "TBD" : champion.getTeamName().toUpperCase();
        g2.setFont(WINNER_FONT);
        g2.setColor(Color.WHITE);
        FontMetrics fm = g2.getFontMetrics();
        drawCentered(g2, fit(fm, name, WINNER_W - 16), x, WINNER_W, y + (WINNER_H - fm.getHeight()) / 2 + fm.getAscent());
    }

    private static void drawCentered(Graphics2D g2, String text, int x, int width, int baseline) {
        g2.drawString(text, x + (width - g2.getFontMetrics().stringWidth(text)) / 2, baseline);
    }

    /** Shortens a long team name with "..." so it stays inside its box. */
    private static String fit(FontMetrics fm, String text, int width) {
        if (fm.stringWidth(text) <= width) return text;
        while (!text.isEmpty() && fm.stringWidth(text + "...") > width) text = text.substring(0, text.length() - 1);
        return text + "...";
    }
}