package gui.fan.merch;

import gui.PlaceholderPanel;
import gui.Theme;
import gui.fan.FanDashboardPanel;
import gui.fan.TokenRewardOverlay;
import gui.admin.AdminDashboardFrame.Logo;
import gui.admin.AdminDashboardFrame.NavButton;
import model.Fan;
import gui.fan.tournament.FanTournamentPanel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Fan shell. Uses the same maroon sidebar widgets as the admin frame (NavButton, Logo),
 * so both sides look uniform. Only Merchandise is built so far; the rest are placeholders.
 */
public class FanDashboardFrame extends JFrame {

    private static final String DASHBOARD = "dashboard";
    private static final String TOURNAMENTS = "tournaments";
    private static final String MERCH = "merch";
    private static final String ACTIVITY = "activity";

    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final FanDashboardPanel dashboardPanel;
    private final FanMerchandisePanel merchandisePanel;
    private final FanTournamentPanel tournamentPanel;
    private final FanActivityPanel activityPanel;
    private final List<String> navKeys = new ArrayList<>();
    private final List<NavButton> navButtons = new ArrayList<>();
    private final Runnable onLogout;
    private final Fan fan;

    public FanDashboardFrame(Fan fan, Runnable onLogout) {
        super("ESPORTS - Fan Portal");
        this.fan = fan;
        this.onLogout = onLogout;
        this.dashboardPanel = new FanDashboardPanel(fan);
        this.merchandisePanel = new FanMerchandisePanel(fan);
        this.tournamentPanel = new FanTournamentPanel(fan);
        this.activityPanel = new FanActivityPanel(fan, merchandisePanel, () -> {
            showSection(MERCH);
            merchandisePanel.showCart();
        });
        this.tournamentPanel.setOnSupportTeam(team -> {
            showSection(MERCH);
            merchandisePanel.showProducts(team);
        });
        this.dashboardPanel.setOnViewTournament(t -> {
            showSection(TOURNAMENTS);
            tournamentPanel.open(t);
        });

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1120, 700);
        setMinimumSize(new Dimension(960, 620));
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);        // open maximized: fill the whole screen
        setLayout(new BorderLayout());

        content.setBackground(Theme.CREAM);
        content.add(dashboardPanel, DASHBOARD);
        content.add(tournamentPanel, TOURNAMENTS);
        content.add(merchandisePanel, MERCH);
        content.add(activityPanel, ACTIVITY);

        add(buildSidebar(), BorderLayout.WEST);
        add(content, BorderLayout.CENTER);

        showSection(DASHBOARD); // a fan lands on the dashboard after logging in
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setBackground(Theme.MAROON);
        sidebar.setPreferredSize(new Dimension(250, 0));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(new EmptyBorder(0, 12, 0, 12));

        sidebar.add(Box.createVerticalStrut(24));
        sidebar.add(buildBrand());
        sidebar.add(Box.createVerticalStrut(28));

        addNav(sidebar, DASHBOARD, "Dashboard", "dashboard");
        addNav(sidebar, TOURNAMENTS, "Tournaments", "tournament");
        addNav(sidebar, MERCH, "Merchandise", "merch");
        addNav(sidebar, ACTIVITY, "My Activity", "reports");

        sidebar.add(Box.createVerticalGlue());

        JLabel general = new JLabel("GENERAL");
        general.setFont(Theme.CAPTION);
        general.setForeground(Theme.SIDEBAR_MUTED);
        general.setBorder(new EmptyBorder(0, 18, 6, 0));
        general.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(general);

        NavButton logout = new NavButton("Logout", "logout");
        logout.addActionListener(e -> logout());
        sidebar.add(logout);

        sidebar.add(Box.createVerticalStrut(24));
        return sidebar;
    }

    /** Logo on the left, "E-SPORTS" with "FAN PORTAL" underneath (same layout as the admin brand). */
    private JPanel buildBrand() {
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brand.setOpaque(false);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        brand.add(new Logo());

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel name = new JLabel("E-SPORTS");
        name.setFont(Theme.BRAND);
        name.setForeground(Theme.INK);
        JLabel sub = new JLabel("FAN PORTAL");
        sub.setFont(Theme.SMALL);
        sub.setForeground(Theme.INK);
        text.add(name);
        text.add(sub);
        brand.add(text);
        return brand;
    }

    private void addNav(JPanel sidebar, String key, String text, String iconName) {
        NavButton button = new NavButton(text, iconName);
        button.addActionListener(e -> showSection(key));
        navKeys.add(key);
        navButtons.add(button);
        sidebar.add(button);
        sidebar.add(Box.createVerticalStrut(6));
    }

    private void showSection(String key) {
        for (int i = 0; i < navButtons.size(); i++) {
            navButtons.get(i).setActive(navKeys.get(i).equals(key));
        }
        cards.show(content, key);
        if (DASHBOARD.equals(key)) dashboardPanel.refresh();
        if (TOURNAMENTS.equals(key)) tournamentPanel.refresh();
        if (MERCH.equals(key)) merchandisePanel.refresh(); // reload from the database each time it opens
        if (ACTIVITY.equals(key)) activityPanel.refresh();
    }

    /** Darkens the dashboard and shows the "+N Tokens" popup; the X reveals the dashboard again. */
    public void showTokenReward(int amount) {
        TokenRewardOverlay.show(this, amount, dashboardPanel::refresh);
    }

    private void logout() {
        gui.ConfirmCard.show(this, "Log Out?", "Are you sure you want to log out of the fan portal?", "Log Out", () -> {
            new dao.ActivityDAO().logUserQuietly(fan, dao.ActivityDAO.LOGOUT, "logged out");
            onLogout.run(); // opens the login screen first so the app never runs without a window
            dispose();
        });
    }
}