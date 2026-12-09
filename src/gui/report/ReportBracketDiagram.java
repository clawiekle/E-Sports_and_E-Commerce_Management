package gui.report;

import dsa.BracketTree;
import dsa.MatchNode;
import gui.Theme;
import model.Team;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;

/**
 * Compact bracket for the Tournament Report (matches the report mockup): grey pill headings per round,
 * small white match cards with a maroon outline and a divider between the two teams, square maroon
 * connector lines, and a "WINNER" label with a gold crown above the maroon champion box.
 */
public class ReportBracketDiagram extends JPanel {

    private static final int CARD_W = 112, CARD_H = 46, SLOT_H = 66, COL_GAP = 34;
    private static final int WINNER_W = 104, WINNER_H = 42, LEFT = 10, TOP = 44;
    private static final Color PILL = new Color(0xD3, 0xD1, 0xCC);
    private static final Color CARD_LINE = new Color(0x6E, 0x1A, 0x2E);
    private static final Color DIVIDER = new Color(0xE0, 0xD6, 0xD6);
    private static final Color GOLD = new Color(0xF2, 0xB7, 0x2E);
    private static final Font PILL_FONT = new Font("Arial", Font.PLAIN, 9);
    private static final Font NAME_FONT = new Font("Arial", Font.PLAIN, 10);
    private static final Font WINNER_LABEL = new Font("Arial", Font.PLAIN, 9);
    private static final Font WINNER_FONT = new Font("Arial", Font.BOLD, 13);

    private final BracketTree tree;

    public ReportBracketDiagram(BracketTree tree) {
        this.tree = tree;
        setOpaque(false);
        int width = LEFT * 2 + tree.getRounds() * (CARD_W + COL_GAP) + WINNER_W;
        int height = TOP + (tree.getLeafCount() / 2) * SLOT_H + 10;
        setPreferredSize(new Dimension(width, height));
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        for (int round = 1; round <= tree.getRounds(); round++) {
            int x = columnX(round);
            g2.setColor(PILL);
            g2.fillRoundRect(x, 8, CARD_W - 16, 18, 4, 4);
            g2.setFont(PILL_FONT);
            g2.setColor(new Color(0x33, 0x33, 0x33));
            centered(g2, heading(round), x, CARD_W - 16, 8 + 13);
        }
        drawMatch(g2, tree.getRoot(), 0);
        drawWinner(g2);
        g2.dispose();
    }

    private String heading(int round) {
        int fromFinal = tree.getRounds() - round;
        if (fromFinal == 0) return "FINALS";
        if (fromFinal == 1) return "SEMI Finals";
        if (fromFinal == 2) return "QUARTER Finals";
        return "Round of " + (2 << fromFinal);
    }

    private int columnX(int round) { return LEFT + (round - 1) * (CARD_W + COL_GAP); }

    private int centerY(int round, int index) {
        int span = SLOT_H << (round - 1);
        return TOP + index * span + span / 2;
    }

    private void drawMatch(Graphics2D g2, MatchNode node, int index) {
        int round = node.getRound();
        int x = columnX(round);
        int cy = centerY(round, index);
        if (round > 1) {
            int prevRight = columnX(round - 1) + CARD_W;
            int mid = prevRight + COL_GAP / 2;
            int upper = centerY(round - 1, 2 * index);
            int lower = centerY(round - 1, 2 * index + 1);
            g2.setColor(new Color(0x33, 0x33, 0x33));
            g2.setStroke(new BasicStroke(1f));
            g2.drawLine(prevRight, upper, mid, upper);
            g2.drawLine(prevRight, lower, mid, lower);
            g2.drawLine(mid, upper, mid, lower);
            g2.drawLine(mid, cy, x, cy);
            drawMatch(g2, node.getLeft(), 2 * index);
            drawMatch(g2, node.getRight(), 2 * index + 1);
        }
        drawCard(g2, node, x, cy - CARD_H / 2);
    }

    private void drawCard(Graphics2D g2, MatchNode node, int x, int y) {
        g2.setColor(Color.WHITE);
        g2.fillRoundRect(x, y, CARD_W, CARD_H, 8, 8);
        g2.setColor(CARD_LINE);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(x, y, CARD_W, CARD_H, 8, 8);
        g2.setColor(DIVIDER);
        g2.drawLine(x + 6, y + CARD_H / 2, x + CARD_W - 6, y + CARD_H / 2);

        boolean bye1 = node.getLeft().isLeaf() && node.getLeft().isBye();
        boolean bye2 = node.getRight().isLeaf() && node.getRight().isBye();
        row(g2, x, y, node.getTeam1(), bye1, node.isPlayed() ? String.valueOf(node.getScore1()) : "");
        row(g2, x, y + CARD_H / 2, node.getTeam2(), bye2, node.isPlayed() ? String.valueOf(node.getScore2()) : "");
    }

    private void row(Graphics2D g2, int x, int y, Team team, boolean bye, String score) {
        String name = bye ? "BYE" : team == null ? "TBD" : team.getTeamName();
        g2.setFont(NAME_FONT);
        g2.setColor(team == null ? Theme.TEXT_MUTED : Color.BLACK);
        FontMetrics fm = g2.getFontMetrics();
        int base = y + (CARD_H / 2 - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(fit(fm, name, CARD_W - 30), x + 8, base);
        g2.drawString(score, x + CARD_W - 8 - fm.stringWidth(score), base);
    }

    private void drawWinner(Graphics2D g2) {
        int finalRight = columnX(tree.getRounds()) + CARD_W;
        int cy = centerY(tree.getRounds(), 0);
        int x = finalRight + COL_GAP;
        int y = cy - WINNER_H / 2;
        g2.setColor(new Color(0x33, 0x33, 0x33));
        g2.drawLine(finalRight, cy, x, cy);

        g2.setFont(WINNER_LABEL);
        FontMetrics fm = g2.getFontMetrics();
        int labelW = fm.stringWidth("WINNER");
        int lx = x + (WINNER_W - labelW - 14) / 2;
        g2.setColor(new Color(0x33, 0x33, 0x33));
        g2.drawString("WINNER", lx, y - 6);
        crown(g2, lx + labelW + 4, y - 15, 10, 8);

        g2.setColor(new Color(0x4A, 0x0A, 0x18));
        g2.fillRoundRect(x, y, WINNER_W, WINNER_H, 8, 8);
        Team champ = tree.getChampion();
        String name = champ == null ? "TBD" : champ.getTeamName().toUpperCase();
        g2.setFont(WINNER_FONT);
        g2.setColor(Color.WHITE);
        fm = g2.getFontMetrics();
        centered(g2, fit(fm, name, WINNER_W - 12), x, WINNER_W, y + (WINNER_H - fm.getHeight()) / 2 + fm.getAscent());
    }

    private static void crown(Graphics2D g2, int x, int y, int w, int h) {
        Path2D p = new Path2D.Float();
        p.moveTo(x, y + h);
        p.lineTo(x, y + h * 0.3);
        p.lineTo(x + w * 0.28, y + h * 0.6);
        p.lineTo(x + w * 0.5, y);
        p.lineTo(x + w * 0.72, y + h * 0.6);
        p.lineTo(x + w, y + h * 0.3);
        p.lineTo(x + w, y + h);
        p.closePath();
        g2.setColor(GOLD);
        g2.fill(p);
    }

    private static void centered(Graphics2D g2, String s, int x, int w, int base) {
        g2.drawString(s, x + (w - g2.getFontMetrics().stringWidth(s)) / 2, base);
    }

    private static String fit(FontMetrics fm, String text, int width) {
        if (fm.stringWidth(text) <= width) return text;
        while (!text.isEmpty() && fm.stringWidth(text + "...") > width) text = text.substring(0, text.length() - 1);
        return text + "...";
    }
}