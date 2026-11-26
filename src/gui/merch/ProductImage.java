package gui.merch;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Shows a product picture cropped to fill the box. When there is no picture
 * (or the file is missing) a simple drawn placeholder is shown instead.
 */
public class ProductImage extends JComponent {

    private static final int MAX_SIDE = 600;                       // big pictures are shrunk once
    private static final List<String> CACHE_PATHS = new ArrayList<>();
    private static final List<BufferedImage> CACHE_IMAGES = new ArrayList<>();

    private BufferedImage image;
    private final int arc;

    public ProductImage(int arc) {
        this.arc = arc;
    }

    /** Loads a saved picture by its relative path (e.g. merch_images/abc.png). null clears it. */
    public void setPath(String path) {
        image = (path == null || path.isEmpty()) ? null : load(path, true);
        repaint();
    }

    /** Previews a file the admin just picked (not saved yet). */
    public void setFile(File file) {
        image = file == null ? null : load(file.getPath(), false);
        repaint();
    }

    private static BufferedImage load(String path, boolean cache) {
        synchronized (CACHE_PATHS) {
            if (cache) {
                int idx = CACHE_PATHS.indexOf(path);
                if (idx >= 0) return CACHE_IMAGES.get(idx);
            }
        }
        BufferedImage result = null;
        try {
            File f = new File(path);
            if (f.isFile()) {
                BufferedImage src = ImageIO.read(f);
                if (src != null) result = shrink(src);
            }
        } catch (Exception ignored) {
            // unreadable picture -> placeholder
        }
        if (cache && result != null) {
            synchronized (CACHE_PATHS) {
                int idx = CACHE_PATHS.indexOf(path);
                if (idx >= 0) {
                    CACHE_IMAGES.set(idx, result);
                } else {
                    CACHE_PATHS.add(path);
                    CACHE_IMAGES.add(result);
                }
            }
        }
        return result;
    }

    private static BufferedImage shrink(BufferedImage src) {
        int longest = Math.max(src.getWidth(), src.getHeight());
        if (longest <= MAX_SIDE) return src;
        double scale = (double) MAX_SIDE / longest;
        int w = Math.max(1, (int) (src.getWidth() * scale));
        int h = Math.max(1, (int) (src.getHeight() * scale));
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int w = getWidth(), h = getHeight();
        g2.setClip(new RoundRectangle2D.Float(0, 0, w, h, arc, arc));
        g2.setColor(new Color(0xD3, 0xD0, 0xCB));
        g2.fillRect(0, 0, w, h);

        if (image != null) {
            // "cover" fit: scale so the box is full, crop the overflow
            double scale = Math.max((double) w / image.getWidth(), (double) h / image.getHeight());
            int dw = (int) Math.ceil(image.getWidth() * scale);
            int dh = (int) Math.ceil(image.getHeight() * scale);
            g2.drawImage(image, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
        } else {
            // placeholder: sun and two hills
            int s = Math.min(w, h) / 3;
            int cx = w / 2, cy = h / 2;
            g2.setColor(new Color(0xB5, 0xB1, 0xAB));
            g2.fillOval(cx + s / 3, cy - s, s / 2, s / 2);
            g2.fillPolygon(new int[]{cx - s, cx - s / 3, cx + s / 3}, new int[]{cy + s / 2, cy - s / 3, cy + s / 2}, 3);
            g2.fillPolygon(new int[]{cx - s / 5, cx + s / 3, cx + s}, new int[]{cy + s / 2, cy, cy + s / 2}, 3);
        }
        g2.dispose();
    }
}