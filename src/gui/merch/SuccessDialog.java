package gui.merch;

import gui.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Small modal "it worked" box with a drawn check mark (no emoji) and a Done button. */
public final class SuccessDialog {
    private SuccessDialog() {}

    public static void show(Component parent, String title, String message) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);

        JComponent check = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.MAROON);
                g2.fillOval(0, 0, 64, 64);
                g2.setColor(Theme.INK);
                g2.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawPolyline(new int[]{18, 28, 47}, new int[]{33, 43, 22}, 3);
                g2.dispose();
            }
        };
        check.setPreferredSize(new Dimension(64, 64));

        JPanel checkRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        checkRow.setOpaque(false);
        checkRow.add(check);

        JLabel heading = new JLabel(title, SwingConstants.CENTER);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 20));
        JLabel text = new JLabel("<html><div style='text-align:center;width:240px'>" + escape(message) + "</div></html>",
                SwingConstants.CENTER);
        text.setFont(Theme.BASE);

        JButton done = new Theme.Btn("Done", Theme.MAROON, Theme.INK);
        done.addActionListener(e -> dialog.dispose());
        JPanel doneRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        doneRow.setOpaque(false);
        doneRow.add(done);

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setBackground(Theme.CREAM);
        body.setBorder(new EmptyBorder(26, 34, 26, 34));
        JPanel top = new JPanel(new BorderLayout(0, 14));
        top.setOpaque(false);
        top.add(checkRow, BorderLayout.NORTH);
        top.add(heading, BorderLayout.CENTER);
        body.add(top, BorderLayout.NORTH);
        body.add(text, BorderLayout.CENTER);
        body.add(doneRow, BorderLayout.SOUTH);

        dialog.setContentPane(body);
        dialog.getRootPane().setDefaultButton(done);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
