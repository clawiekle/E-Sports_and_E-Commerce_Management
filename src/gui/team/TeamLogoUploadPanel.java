package gui.team;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Reusable clickable/drag-and-drop logo upload area used by Add and Edit Team forms. */
public class TeamLogoUploadPanel extends JPanel {
    private File imageFile;
    private boolean compactEditMode;
    private Consumer<File> fileSelected;
    private String promptTitle = "Upload Team Logo";
    private static final Color FIELD = new Color(0xCC, 0xCB, 0xC7);

    public TeamLogoUploadPanel() {
        setOpaque(true);
        setBackground(FIELD);
        setPreferredSize(new Dimension(296, 235));
        setMinimumSize(new Dimension(180, 190));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 235));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent event) {
                Window window = SwingUtilities.getWindowAncestor(TeamLogoUploadPanel.this);
                Frame owner = window instanceof Frame ? (Frame) window : null;
                FileDialog dialog = new FileDialog(owner, "Choose Team Logo", FileDialog.LOAD);
                dialog.setFilenameFilter((directory, name) -> {
                    String lower = name.toLowerCase(Locale.ROOT);
                    return lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png");
                });
                dialog.setVisible(true);
                String fileName = dialog.getFile();
                String directory = dialog.getDirectory();
                dialog.dispose();
                if (fileName != null && directory != null && fileSelected != null) {
                    fileSelected.accept(new File(directory, fileName));
                }
            }
        });
        setToolTipText("Click to browse or drag and drop a JPG or PNG logo (maximum 5 MB)");
        setTransferHandler(new TransferHandler() {
            @Override public boolean canImport(TransferSupport support) {
                return support.isDataFlavorSupported(java.awt.datatransfer.DataFlavor.javaFileListFlavor);
            }
            @Override public boolean importData(TransferSupport support) {
                if (!canImport(support)) return false;
                try {
                    @SuppressWarnings("unchecked")
                    List<File> files = (List<File>) support.getTransferable().getTransferData(
                            java.awt.datatransfer.DataFlavor.javaFileListFlavor);
                    if (files != null && !files.isEmpty() && fileSelected != null) {
                        File dropped = files.get(0);
                        if (dropped.isFile()) {
                            fileSelected.accept(dropped);
                            return true;
                        }
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(TeamLogoUploadPanel.this,
                            "Could not read the dropped file: " + ex.getMessage(),
                            "Team Logo", JOptionPane.ERROR_MESSAGE);
                }
                return false;
            }
        });
    }

    /** Big text in the empty box, e.g. "Upload Product Image". */
    public void setPromptTitle(String title) {
        promptTitle = title;
        setToolTipText("Click to browse or drag and drop a JPG or PNG image (maximum 5 MB)");
        repaint();
    }

    public void setOnFileSelected(Consumer<File> action) { fileSelected = action; }
    public void setImageFile(File file) { imageFile = file; repaint(); }

    public void setEditMode(boolean editMode) {
        compactEditMode = editMode;
        if (editMode) {
            setPreferredSize(new Dimension(296, 165));
            setMinimumSize(new Dimension(180, 165));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 165));
        } else {
            setPreferredSize(new Dimension(296, 235));
            setMinimumSize(new Dimension(180, 190));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 235));
        }
        revalidate();
        repaint();
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int inset = 18;
        int x = inset, y = inset;
        int width = Math.max(1, getWidth() - inset * 2);
        int height = Math.max(1, getHeight() - inset * 2);
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                10f, new float[]{5f, 5f}, 0f));
        g.drawRoundRect(x, y, width, height, 2, 2);

        if (imageFile != null && imageFile.isFile()) {
            ImageIcon icon = new ImageIcon(imageFile.getAbsolutePath());
            int sourceWidth = Math.max(1, icon.getIconWidth());
            int sourceHeight = Math.max(1, icon.getIconHeight());
            int maxWidth = Math.max(1, width - 30), maxHeight = Math.max(1, height - 30);
            double scale = Math.min((double) maxWidth / sourceWidth, (double) maxHeight / sourceHeight);
            int drawWidth = Math.max(1, (int) (sourceWidth * scale));
            int drawHeight = Math.max(1, (int) (sourceHeight * scale));
            g.drawImage(icon.getImage(), (getWidth() - drawWidth) / 2,
                    (getHeight() - drawHeight) / 2, drawWidth, drawHeight, this);
        } else {
            drawUploadPrompt(g, x, y, width, height);
        }
        g.dispose();
    }

    private void drawUploadPrompt(Graphics2D g, int x, int y, int width, int height) {
        int centerX = getWidth() / 2;
        int iconSize = compactEditMode ? 32 : 42;
        int iconY = compactEditMode ? y + 12 : y + Math.max(12, (height - 150) / 2);
        int half = iconSize / 2;
        g.setColor(new Color(0x33, 0x33, 0x33));
        g.setStroke(new BasicStroke(1.3f));
        g.drawRoundRect(centerX - half, iconY, iconSize, iconSize, 7, 7);
        g.drawLine(centerX - half + 2, iconY + iconSize - 13, centerX - 8, iconY + iconSize - 24);
        g.drawLine(centerX - 8, iconY + iconSize - 24, centerX + 2, iconY + iconSize - 11);
        g.drawLine(centerX + 2, iconY + iconSize - 11, centerX + 12, iconY + iconSize - 20);
        g.drawLine(centerX + 12, iconY + iconSize - 20, centerX + half - 2, iconY + iconSize - 13);
        g.fillOval(centerX + 7, iconY + 7, 7, 7);

        g.setFont(new Font("Monospaced", Font.PLAIN, compactEditMode ? 17 : 21));
        g.setColor(new Color(0x66, 0x66, 0x66));
        String title = promptTitle;
        FontMetrics metrics = g.getFontMetrics();
        int titleY = compactEditMode ? iconY + 58 : iconY + 99;
        g.drawString(title, centerX - metrics.stringWidth(title) / 2, titleY);
        g.setFont(new Font("Monospaced", Font.PLAIN, compactEditMode ? 9 : 12));
        metrics = g.getFontMetrics();
        String line1 = "Click to browse or drag and drop";
        String line2 = "(JPG, PNG · Max 5MB)";
        int line1Y = compactEditMode ? iconY + 79 : iconY + 135;
        int line2Y = compactEditMode ? iconY + 93 : iconY + 153;
        g.drawString(line1, centerX - metrics.stringWidth(line1) / 2, line1Y);
        g.drawString(line2, centerX - metrics.stringWidth(line2) / 2, line2Y);
    }
}