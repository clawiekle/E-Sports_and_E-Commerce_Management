package gui.team;

import database.DatabaseConnection;
import gui.Theme;
import model.Team;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.Map;

/**
 * Round team badge: shows the logo uploaded in Team Management (team_table.team_logo),
 * or the team's initials ("CR") when the team has no logo yet.
 */
public class TeamLogo extends JComponent {

    private static final Map<Integer, BufferedImage> CACHE = new HashMap<>();
    private static final Map<Integer, Boolean> MISSING = new HashMap<>();

    private final BufferedImage image;
    private final String initials;
    private final int size;

    public TeamLogo(Team team, int size) {
        this.size = size;
        this.image = load(team.getTeamID());
        this.initials = initials(team.getTeamName());
        setPreferredSize(new Dimension(size, size));
        setMinimumSize(new Dimension(size, size));
        setMaximumSize(new Dimension(size, size));
    }

    /** Forget cached logos (call after a team logo was changed). */
    public static void clearCache() {
        CACHE.clear();
        MISSING.clear();
    }

    private static BufferedImage load(int teamId) {
        if (CACHE.containsKey(teamId)) return CACHE.get(teamId);
        if (MISSING.containsKey(teamId)) return null;
        BufferedImage result = null;
        try {
            Connection conn = DatabaseConnection.getConnection();
            try (PreparedStatement ps = conn.prepareStatement("SELECT team_logo FROM team_table WHERE teamID = ?")) {
                ps.setInt(1, teamId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String path = rs.getString(1);
                        if (path != null && new File(path).isFile()) result = ImageIO.read(new File(path));
                    }
                }
            }
        } catch (Exception ignored) {
            // no team_logo column yet, or unreadable file -> initials
        }
        if (result != null) CACHE.put(teamId, result);
        else MISSING.put(teamId, true);
        return result;
    }

    static String initials(String name) {
        if (name == null || name.trim().isEmpty()) return "?";
        String[] words = name.trim().split("\\s+");
        String s = words.length > 1 ? "" + words[0].charAt(0) + words[1].charAt(0)
                : name.trim().substring(0, Math.min(2, name.trim().length()));
        return s.toUpperCase();
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int x = (getWidth() - size) / 2, y = (getHeight() - size) / 2;

        if (image != null) {
            g2.setColor(Color.WHITE);
            g2.fillOval(x, y, size, size);
            g2.setClip(new Ellipse2D.Float(x, y, size, size));
            double scale = Math.max((double) size / image.getWidth(), (double) size / image.getHeight());
            int w = (int) (image.getWidth() * scale), h = (int) (image.getHeight() * scale);
            g2.drawImage(image, x + (size - w) / 2, y + (size - h) / 2, w, h, null);
            g2.setClip(null);
            g2.setColor(Theme.MAROON);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawOval(x, y, size - 1, size - 1);
        } else {
            g2.setColor(Theme.MAROON);
            g2.fillOval(x, y, size, size);
            g2.setColor(Theme.INK);
            g2.setFont(new Font("Segoe UI", Font.BOLD, Math.max(11, size / 3)));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(initials, x + (size - fm.stringWidth(initials)) / 2,
                    y + (size - fm.getHeight()) / 2 + fm.getAscent());
        }
        g2.dispose();
    }
}