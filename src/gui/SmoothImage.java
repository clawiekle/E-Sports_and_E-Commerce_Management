package gui;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;

/**
 * An image drawn sharply at any size. It keeps the full-resolution original and shrinks it to the
 * screen's real pixel size (so Windows display scaling such as 125% does not stretch a tiny copy).
 */
public class SmoothImage implements Icon {

    private final BufferedImage source;
    private final int width;
    private final int height;
    private BufferedImage cache;   // last shrunk copy, reused while the size stays the same

    private SmoothImage(BufferedImage source, int width, int height) {
        this.source = source;
        this.width = width;
        this.height = height;
    }

    /**
     * Loads a classpath image to fit inside maxWidth x maxHeight, keeping its proportions.
     * trim removes the empty transparent border first. Returns null when the file is missing.
     */
    public static SmoothImage load(String path, int maxWidth, int maxHeight, boolean trim) {
        URL url = SmoothImage.class.getResource(path);
        if (url == null) return null;
        try {
            BufferedImage img = ImageIO.read(url);
            if (img == null) return null;
            if (trim) img = trimmed(img);
            double scale = Math.min((double) maxWidth / img.getWidth(), (double) maxHeight / img.getHeight());
            return new SmoothImage(img, (int) Math.round(img.getWidth() * scale),
                    (int) Math.round(img.getHeight() * scale));
        } catch (IOException e) {
            return null;
        }
    }

    @Override public int getIconWidth() { return width; }
    @Override public int getIconHeight() { return height; }

    @Override public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        AffineTransform screen = g2.getTransform();
        int w = Math.max(1, (int) Math.round(width * screen.getScaleX()));
        int h = Math.max(1, (int) Math.round(height * screen.getScaleY()));
        if (cache == null || cache.getWidth() != w || cache.getHeight() != h) cache = shrink(source, w, h);

        // draw pixel for pixel on the screen, without a second round of scaling
        Point at = new Point();
        screen.transform(new Point(x, y), at);
        g2.setTransform(new AffineTransform());
        g2.drawImage(cache, at.x, at.y, null);
        g2.dispose();
    }

    /** Halves the image step by step; one big jump would skip pixels and look jagged. */
    private static BufferedImage shrink(BufferedImage img, int w, int h) {
        BufferedImage current = img;
        do {
            int nw = Math.max(w, current.getWidth() / 2);
            int nh = Math.max(h, current.getHeight() / 2);
            BufferedImage next = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = next.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(current, 0, 0, nw, nh, null);
            g.dispose();
            current = next;
        } while (current.getWidth() != w || current.getHeight() != h);
        return current;
    }

    /** The smallest part of the image that holds every visible pixel. */
    private static BufferedImage trimmed(BufferedImage img) {
        int left = img.getWidth(), top = img.getHeight(), right = -1, bottom = -1;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((img.getRGB(x, y) >>> 24) > 16) {
                    left = Math.min(left, x);
                    top = Math.min(top, y);
                    right = Math.max(right, x);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        return right < 0 ? img : img.getSubimage(left, top, right - left + 1, bottom - top + 1);
    }
}
