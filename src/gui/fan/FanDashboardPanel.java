package gui.fan;

import gui.Theme;
import gui.merch.ProfileBadge;
import model.Fan;
import model.Tournament;
import java.util.function.Consumer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Fan "Dashboard" section: welcome header, token balance, merch ordered and teams supported. */
public class FanDashboardPanel extends JPanel {

    private final Fan fan;
    private final JLabel tokensValue = new JLabel("0", SwingConstants.CENTER);
    private final FeaturedTournamentCard featured = new FeaturedTournamentCard();

    public FanDashboardPanel(Fan fan) {
        this.fan = fan;
        setLayout(new BorderLayout(0, 22));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(25, 25, 25, 25));

        JLabel title = new JLabel("WELCOME, FAN!");
        title.setFont(Theme.TITLE);
        title.setForeground(Color.BLACK);
        JLabel tagline = new JLabel("Stay updated, support your team, and be part of the action!");
        tagline.setFont(Theme.CAPTION);
        tagline.setForeground(Theme.TEXT_MUTED);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(title);
        titles.add(tagline);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(titles, BorderLayout.WEST);
        top.add(new ProfileBadge(fan.getUsername()), BorderLayout.EAST);

        JPanel cards = new JPanel(new GridLayout(1, 3, 18, 0));
        cards.setOpaque(false);
        cards.setPreferredSize(new Dimension(10, 130));
        cards.add(statCard("Available Tokens", tokensValue, "Use tokens to support your team"));
        cards.add(statCard("Merch Ordered", valueLabel("--"), "No merch ordered yet."));
        cards.add(statCard("My Support", valueLabel("--"), "No teams supported yet."));

        JPanel north = new JPanel(new BorderLayout(0, 22));
        north.setOpaque(false);
        north.add(top, BorderLayout.NORTH);
        north.add(cards, BorderLayout.CENTER);
        north.add(featured, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);

        refresh();
    }

    /** Reloads the numbers from the Fan object (called whenever the section is opened). */
    public void refresh() {
        tokensValue.setText(String.valueOf(fan.getTokens()));
        featured.reload();
    }

    public void setOnViewTournament(Consumer<Tournament> onView) {
        featured.setOnView(onView);
    }

    private JLabel valueLabel(String text) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(Theme.VALUE);
        l.setForeground(Theme.TEXT_DARK);
        return l;
    }

    private JPanel statCard(String caption, JLabel value, String note) {
        Theme.Card card = new Theme.Card(Theme.CARD_GRAY, 14);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(14, 12, 12, 12));

        JLabel c = new JLabel(caption, SwingConstants.CENTER);
        c.setFont(Theme.BASE);
        c.setForeground(Theme.TEXT_DARK);
        value.setFont(Theme.VALUE);
        value.setForeground(Theme.TEXT_DARK);
        JLabel n = new JLabel(note, SwingConstants.CENTER);
        n.setFont(Theme.CAPTION);
        n.setForeground(Theme.TEXT_MUTED);

        card.add(c, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        card.add(n, BorderLayout.SOUTH);
        return card;
    }
}
