package gui.merch;

import gui.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Maroon rounded banner with a title and a smaller line under it (top of the merchandise screens). */
public class Banner extends Theme.Card {

    public Banner(String title, String subtitle) {
        super(Theme.MAROON, 20);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(new EmptyBorder(18, 26, 18, 26));

        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.BOLD, 22));
        t.setForeground(Theme.INK);
        JLabel s = new JLabel(subtitle);
        s.setFont(Theme.BASE);
        s.setForeground(Theme.INK);
        s.setBorder(new EmptyBorder(4, 0, 0, 0));
        add(t);
        add(s);
    }

    // let the banner stretch across the full width inside a vertical BoxLayout
    @Override public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }
}
