package gui.merch;

import gui.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.PlainDocument;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** The flat, grey, rounded input look used by the checkout form: text field, +63 phone field and dropdown. */
public final class FormFields {
    private FormFields() {}

    private static final Color PLACEHOLDER = new Color(0x9A, 0x96, 0x90);
    private static final int FIELD_HEIGHT = 40;

    // ------------------------------------------------------------ text field

    /** Grey rounded text field that shows grey hint text while empty. */
    public static class Text extends JTextField {
        private final String hint;

        public Text(String hint) {
            this.hint = hint;
            setOpaque(false);
            setFont(Theme.BASE);
            setForeground(Color.BLACK);
            setCaretColor(Color.BLACK);
            setBorder(new EmptyBorder(8, 14, 8, 14));
            setPreferredSize(new Dimension(200, FIELD_HEIGHT));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, FIELD_HEIGHT));
        }

        @Override protected void paintComponent(Graphics g) {
            paintFill(g, this);
            super.paintComponent(g);
            if (getText().isEmpty()) paintHint(g, this, hint, getInsets().left);
        }
    }

    // ------------------------------------------------------------ phone field

    /** "+63" shown in front of a digits-only field. Accepts 9XXXXXXXXX or 09XXXXXXXXX (the 0 is what +63 replaces). */
    public static class Phone extends JTextField {
        private static final String PREFIX = "+63";
        private final String hint;

        public Phone(String hint) {
            this.hint = hint;
            setOpaque(false);
            setFont(Theme.BASE);
            setForeground(Color.BLACK);
            setCaretColor(Color.BLACK);
            int prefixWidth = getFontMetrics(Theme.BOLD).stringWidth(PREFIX);
            setBorder(new EmptyBorder(8, 14 + prefixWidth + 10, 8, 14));
            setPreferredSize(new Dimension(200, FIELD_HEIGHT));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, FIELD_HEIGHT));
            // digits only, at most 11 when it starts with 0 (09...) and 10 otherwise (9...)
            ((PlainDocument) getDocument()).setDocumentFilter(new DocumentFilter() {
                @Override public void insertString(FilterBypass fb, int off, String s, AttributeSet a) throws BadLocationException {
                    replace(fb, off, 0, s, a);
                }
                @Override public void replace(FilterBypass fb, int off, int len, String s, AttributeSet a) throws BadLocationException {
                    String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                    String next = current.substring(0, off) + (s == null ? "" : s) + current.substring(off + len);
                    String digits = next.trim().startsWith("+63") ? next.trim().substring(3).replaceAll("[^0-9]", "")
                            : next.replaceAll("[^0-9]", "");   // a pasted "+63 917 ..." drops its +63
                    int max = digits.startsWith("0") ? 11 : 10;
                    if (digits.length() > max) digits = digits.substring(0, max);
                    fb.replace(0, current.length(), digits, a);
                }
            });
        }

        @Override protected void paintComponent(Graphics g) {
            paintFill(g, this);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(Theme.BOLD);
            g2.setColor(Color.BLACK);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(PREFIX, 14, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
            super.paintComponent(g);
            if (getText().isEmpty()) paintHint(g, this, hint, getInsets().left);
        }
    }

    // ------------------------------------------------------------ dropdown

    /** Grey rounded dropdown. Item 0 is the grey placeholder ("Select your province"). */
    public static JComboBox<String> combo(String placeholder, String[] items) {
        JComboBox<String> box = new JComboBox<>();
        box.setUI(new FlatComboUI());
        box.setOpaque(false);
        box.setFont(Theme.BASE);
        box.setBorder(new EmptyBorder(0, 6, 0, 0));
        box.setPreferredSize(new Dimension(200, FIELD_HEIGHT));
        box.setMaximumSize(new Dimension(Integer.MAX_VALUE, FIELD_HEIGHT));
        box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        box.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                    boolean selected, boolean focus) {
                JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus);
                l.setBorder(new EmptyBorder(6, 10, 6, 10));
                l.setFont(Theme.BASE);
                boolean isPlaceholder = value != null && list.getModel().getSize() > 0 && value.equals(list.getModel().getElementAt(0));
                if (selected) {
                    l.setBackground(Theme.MAROON_DARK);
                    l.setForeground(Theme.INK);
                } else {
                    l.setBackground(Theme.PANEL_FILL);
                    l.setForeground(isPlaceholder ? PLACEHOLDER : Color.BLACK);
                }
                if (index == -1) {                 // the closed box: transparent over the grey fill
                    l.setOpaque(false);
                    l.setForeground(isPlaceholder ? PLACEHOLDER : Color.BLACK);
                    l.setBorder(new EmptyBorder(0, 8, 0, 0));
                }
                return l;
            }
        });
        setItems(box, placeholder, items);
        return box;
    }

    /** Replaces the choices (placeholder stays first) and selects the placeholder. */
    public static void setItems(JComboBox<String> box, String placeholder, String[] items) {
        DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
        model.addElement(placeholder);
        for (String s : items) model.addElement(s);
        box.setModel(model);
        box.setSelectedIndex(0);
    }

    /** The chosen value, or "" while the placeholder is still selected. */
    public static String selected(JComboBox<String> box) {
        return box.getSelectedIndex() <= 0 ? "" : (String) box.getSelectedItem();
    }

    /** Selects a value by name (used when the fan comes back from the next screen). */
    public static void select(JComboBox<String> box, String value) {
        if (value == null) return;
        for (int i = 1; i < box.getItemCount(); i++) {
            if (box.getItemAt(i).equals(value)) {
                box.setSelectedIndex(i);
                return;
            }
        }
    }

    private static class FlatComboUI extends BasicComboBoxUI {
        @Override protected JButton createArrowButton() {
            JButton b = new JButton() {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(0x55, 0x55, 0x55));
                    g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    int cx = getWidth() / 2, cy = getHeight() / 2;
                    g2.drawLine(cx - 4, cy - 2, cx, cy + 2);
                    g2.drawLine(cx, cy + 2, cx + 4, cy - 2);
                    g2.dispose();
                }
            };
            b.setContentAreaFilled(false);
            b.setBorderPainted(false);
            b.setFocusPainted(false);
            b.setPreferredSize(new Dimension(34, FIELD_HEIGHT));
            return b;
        }

        @Override public void paint(Graphics g, JComponent c) {
            paintFill(g, c);
            super.paint(g, c);
        }

        @Override public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
            // the rounded fill is already painted in paint()
        }

        @Override protected ComboPopup createPopup() {
            BasicComboPopup popup = new BasicComboPopup(comboBox);
            popup.setBorder(BorderFactory.createLineBorder(Theme.LINE_GRAY));
            return popup;
        }
    }

    // ------------------------------------------------------------ painting helpers

    private static void paintFill(Graphics g, JComponent c) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(c.isEnabled() ? Theme.FIELD_FILL : new Color(0xEE, 0xEA, 0xE2));
        g2.fill(new RoundRectangle2D.Float(0, 0, c.getWidth(), c.getHeight(), 10, 10));
        if (c.isFocusOwner() || (c instanceof JComboBox && ((JComboBox<?>) c).isPopupVisible())) {
            g2.setColor(Theme.MAROON_LIGHT);
            g2.setStroke(new BasicStroke(1.4f));
            g2.draw(new RoundRectangle2D.Float(0.7f, 0.7f, c.getWidth() - 1.4f, c.getHeight() - 1.4f, 10, 10));
        }
        g2.dispose();
    }

    private static void paintHint(Graphics g, JTextField c, String hint, int left) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(PLACEHOLDER);
        g2.setFont(c.getFont());
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(hint, left, (c.getHeight() - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }
}