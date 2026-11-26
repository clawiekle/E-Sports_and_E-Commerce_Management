package gui.merch;

import javax.swing.*;
import java.awt.*;

/**
 * Lays out equal-size cells in rows, and picks the number of columns from the
 * width it is given. So the cards wrap instead of forcing a horizontal scrollbar.
 */
public class WrapGridLayout implements LayoutManager {

    private final int minCellWidth;
    private final int cellHeight;
    private final int gap;

    public WrapGridLayout(int minCellWidth, int cellHeight, int gap) {
        this.minCellWidth = minCellWidth;
        this.cellHeight = cellHeight;
        this.gap = gap;
    }

    private int columns(int width) {
        return Math.max(1, (width + gap) / (minCellWidth + gap));
    }

    @Override public void addLayoutComponent(String name, Component comp) {}
    @Override public void removeLayoutComponent(Component comp) {}

    @Override public Dimension preferredLayoutSize(Container parent) {
        Insets in = parent.getInsets();
        int width = parent.getWidth() > 0 ? parent.getWidth() - in.left - in.right : minCellWidth;
        int cols = columns(width);
        int rows = (parent.getComponentCount() + cols - 1) / cols;
        int height = rows == 0 ? 0 : rows * cellHeight + (rows - 1) * gap;
        return new Dimension(minCellWidth, height + in.top + in.bottom);
    }

    @Override public Dimension minimumLayoutSize(Container parent) {
        Insets in = parent.getInsets();
        return new Dimension(minCellWidth + in.left + in.right, 0);
    }

    @Override public void layoutContainer(Container parent) {
        Insets in = parent.getInsets();
        int width = parent.getWidth() - in.left - in.right;
        int cols = columns(width);
        int cellW = (width - (cols - 1) * gap) / cols;
        for (int i = 0; i < parent.getComponentCount(); i++) {
            int row = i / cols, col = i % cols;
            parent.getComponent(i).setBounds(in.left + col * (cellW + gap), in.top + row * (cellHeight + gap),
                    cellW, cellHeight);
        }
    }

    /** Puts a grid panel in a scroll pane that follows the window width (so it never scrolls sideways). */
    public static JScrollPane scroll(JPanel grid) {
        class Holder extends JPanel implements Scrollable {
            Holder() { super(new BorderLayout()); setOpaque(false); }
            @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
            @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 24; }
            @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 120; }
            @Override public boolean getScrollableTracksViewportWidth() { return true; }
            @Override public boolean getScrollableTracksViewportHeight() { return false; }
        }
        Holder holder = new Holder();
        holder.add(grid, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(holder, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(24);
        return sp;
    }
}
