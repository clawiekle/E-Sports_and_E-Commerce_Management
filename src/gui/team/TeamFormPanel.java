package gui.team;

import database.DatabaseConnection;
import database.TeamManagementDAO;
import gui.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Separate Add/Edit Team form. The compact logo and status selector are edit-only. */
public class TeamFormPanel extends JPanel {
    private static final int FORM_FIELD_WIDTH = 270;
    private static final int FIELD_H = 40;                       // every input has the same height
    private static final Color GRAY = new Color(0xE2, 0xE1, 0xDD);
    private static final Color FIELD_FILL = new Color(0xF7, 0xF5, 0xF0);
    private static final Color FIELD_LINE = new Color(0xC9, 0xC4, 0xBC);
    private static final Font LABEL_FONT = new Font("Arial", Font.BOLD, 13);
    private static final Font INPUT_FONT = new Font("Arial", Font.PLAIN, 14);

    private final TeamManagementDAO dao;
    private final TeamManagementDAO.TeamData existing;
    private final Runnable onCancel;
    private final Consumer<Integer> onSaved;
    private final Consumer<String> onError;

    public TeamFormPanel(TeamManagementDAO dao, TeamManagementDAO.TeamData existing,
                         Runnable onCancel, Consumer<Integer> onSaved,
                         Consumer<String> onError) {
        this.dao = dao;
        this.existing = existing;
        this.onCancel = onCancel;
        this.onSaved = onSaved;
        this.onError = onError;
        buildForm();
    }

    private void buildForm() {
        setLayout(new BorderLayout(0, 18));
        setOpaque(false);
        setBorder(new EmptyBorder(25, 25, 25, 25));

        JLabel title = new JLabel(existing == null ? "ADD TEAM" : "EDIT TEAM");
        title.setFont(Theme.TITLE);
        title.setForeground(Color.BLACK);
        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.add(title, BorderLayout.WEST);
        titleRow.add(new TeamAdminBadge(), BorderLayout.EAST);
        add(titleRow, BorderLayout.NORTH);

        // two matching rounded cards; both start with a heading at the same height and their fields
        // stretch to the card width, so the left and right columns line up
        JPanel body = new JPanel(new GridLayout(1, 2, 18, 0));
        body.setOpaque(false);
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        addSectionHeading(left, "TEAM DETAILS");

        JTextField teamName = createTextField("Enter team name");
        JComboBox<GameChoice> gameCombo = createGameCombo();
        final String[] logoPath = {existing == null ? null : existing.logoPath};
        TeamLogoUploadPanel logoUpload = new TeamLogoUploadPanel();
        logoUpload.setEditMode(existing != null);
        if (logoPath[0] != null) {
            File currentLogo = new File(logoPath[0]);
            if (currentLogo.exists()) logoUpload.setImageFile(currentLogo);
        }
        logoUpload.setOnFileSelected(selected -> handleLogoSelection(selected, logoPath, logoUpload));

        addField(left, "Team Name *", teamName);
        addField(left, "Select Game *", gameCombo);
        addField(left, "Team Logo *", logoUpload);

        final String[] selectedStatus = {existing == null ? "Active" : existing.status};
        if (existing != null) addStatusSelector(left, selectedStatus, teamName);

        addPlayersSection(right);
        JTextField[] playerFields = getPlayerFields(right);

        if (existing != null) {
            teamName.setText(existing.name);
            for (int i = 0; i < gameCombo.getItemCount(); i++) {
                if (gameCombo.getItemAt(i).id == existing.gameId) {
                    gameCombo.setSelectedIndex(i);
                    break;
                }
            }
            for (int i = 0; i < Math.min(playerFields.length, existing.players.size()); i++) {
                playerFields[i].setText(existing.players.get(i));
            }
        }

        body.add(card(left));
        body.add(card(right));

        JButton cancel = new Theme.Btn("Cancel", GRAY, Color.BLACK);
        cancel.addActionListener(e -> onCancel.run());
        JButton save = new Theme.Btn(existing == null ? "Add Team" : "Save Changes",
                Theme.MAROON, Theme.INK);
        save.addActionListener(e -> saveTeam(teamName, gameCombo, playerFields, logoPath, selectedStatus));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        actions.setOpaque(false);
        actions.add(cancel);
        actions.add(save);

        // cards are as tall as their content, with the buttons right under them; the page scrolls
        // when the window is too short
        JPanel stack = new JPanel(new BorderLayout(0, 16));
        stack.setOpaque(false);
        stack.add(body, BorderLayout.NORTH);
        stack.add(actions, BorderLayout.CENTER);
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(stack, BorderLayout.NORTH);
        JScrollPane page = new JScrollPane(holder);
        page.setBorder(null);
        page.setOpaque(false);
        page.getViewport().setOpaque(false);
        page.getVerticalScrollBar().setUnitIncrement(16);
        page.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        add(page, BorderLayout.CENTER);

    }

    private JTextField[] playerFields;

    private void addPlayersSection(JPanel right) {
        addSectionHeading(right, "TEAM PLAYERS");

        playerFields = new JTextField[5];
        for (int i = 0; i < playerFields.length; i++) {
            playerFields[i] = createTextField("Enter player " + (i + 1));
            addField(right, "Player " + (i + 1) + " *", playerFields[i]);
        }
    }

    private JTextField[] getPlayerFields(JPanel ignored) {
        return playerFields;
    }

    private JComboBox<GameChoice> createGameCombo() {
        JComboBox<GameChoice> combo = new JComboBox<>();
        combo.setFont(INPUT_FONT);
        combo.setBackground(FIELD_FILL);
        combo.setBorder(BorderFactory.createLineBorder(FIELD_LINE, 1, true));
        combo.setPreferredSize(new Dimension(FORM_FIELD_WIDTH, FIELD_H));
        combo.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {   // flat look, same as the text fields
            @Override protected JButton createArrowButton() {
                JButton b = new JButton() {
                    @Override protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(new Color(0x55, 0x55, 0x55));
                        int cx = getWidth() / 2, cy = getHeight() / 2;
                        g2.fillPolygon(new int[]{cx - 5, cx + 5, cx}, new int[]{cy - 2, cy - 2, cy + 4}, 3);
                        g2.dispose();
                    }
                };
                b.setBorder(BorderFactory.createEmptyBorder());
                b.setContentAreaFilled(false);
                b.setFocusPainted(false);
                return b;
            }
            @Override public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                g.setColor(FIELD_FILL);
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }
        });
        try (Statement statement = DatabaseConnection.getConnection().createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT gameID,game_name FROM games_table ORDER BY game_name")) {
            while (result.next()) combo.addItem(new GameChoice(result.getInt(1), result.getString(2)));
        } catch (SQLException ex) {
            onError.accept("Could not load games: " + ex.getMessage());
        }
        combo.setSelectedIndex(-1);   // nothing chosen yet -> shows "Select a game"
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value,
                                                                    int index, boolean isSelected, boolean hasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, hasFocus);
                setOpaque(true);
                setFont(INPUT_FONT);
                // explicit colours for every row, so the options are always readable
                if (index == -1) {                       // the closed box
                    setBackground(FIELD_FILL);
                    setForeground(Color.BLACK);
                    setBorder(new EmptyBorder(0, 8, 0, 8));
                } else {                                  // a row of the open list
                    setBackground(isSelected ? Theme.MAROON : Color.WHITE);
                    setForeground(isSelected ? Color.WHITE : Color.BLACK);
                    setBorder(new EmptyBorder(6, 10, 6, 10));
                }
                if (value == null && index == -1) {
                    setText("Select a game");
                    setForeground(new Color(0x88, 0x88, 0x88));
                }
                return this;
            }
        });
        combo.setMaximumRowCount(8);
        combo.setLightWeightPopupEnabled(false);   // own window: the form's painted cards can't cover the list
        return combo;
    }

    private JTextField createTextField(String placeholder) {
        JTextField field = new HintTextField(placeholder);
        field.setFont(INPUT_FONT);
        field.setBackground(FIELD_FILL);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FIELD_LINE, 1, true), new EmptyBorder(8, 12, 8, 12)));
        field.setPreferredSize(new Dimension(FORM_FIELD_WIDTH, FIELD_H));
        return field;
    }

    private void addStatusSelector(JPanel left, String[] selectedStatus, JTextField teamName) {
        JPanel statusRow = new JPanel(new GridLayout(1, 2, 12, 0));
        statusRow.setOpaque(false);
        statusRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        statusRow.setPreferredSize(new Dimension(FORM_FIELD_WIDTH, 36));
        statusRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

        ButtonGroup group = new ButtonGroup();
        JToggleButton active = TeamStatusChoice.create("Active", new Color(0x3E, 0x7D, 0x4F));
        JToggleButton inactive = TeamStatusChoice.create("Inactive", new Color(0xC9, 0x4B, 0x4B));
        group.add(active);
        group.add(inactive);
        boolean isActive = !"Inactive".equalsIgnoreCase(selectedStatus[0]);
        active.setSelected(isActive);
        inactive.setSelected(!isActive);
        active.addActionListener(e -> selectedStatus[0] = "Active");
        inactive.addActionListener(e -> {
            if ("Inactive".equals(selectedStatus[0])) return;      // already inactive, nothing to confirm
            active.setSelected(true);                               // stays Active unless the person confirms
            requestInactive(teamName.getText().trim(), () -> {
                inactive.setSelected(true);
                selectedStatus[0] = "Inactive";
            });
        });
        statusRow.add(active);
        statusRow.add(inactive);

        JLabel label = new JLabel("Team Status");
        label.setFont(LABEL_FONT);
        label.setForeground(Color.BLACK);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        left.add(label);
        left.add(Box.createVerticalStrut(7));
        left.add(statusRow);
    }

    /** Checks the team's tournaments, then asks for confirmation before it is set as Inactive. */
    private void requestInactive(String teamNameText, Runnable onConfirm) {
        String name = teamNameText.isEmpty() ? "this team" : "\"" + teamNameText + "\"";
        List<String> openTournaments = new ArrayList<>();
        if (existing != null) {
            try {
                List<String> blocking = dao.getBlockingTournaments(existing.id);
                if (!blocking.isEmpty()) {
                    gui.CenterNotice.show(this, name + " can't be set as Inactive right now.\n\n"
                            + "It is playing in a tournament that is ongoing or about to start, so its matches are already set:\n"
                            + joinNames(blocking) + "\n\nYou can set it as Inactive after the tournament ends.");
                    return;
                }
                openTournaments = dao.getOpenTournaments(existing.id);
            } catch (SQLException ex) {
                onError.accept("Could not check this team's tournaments: " + ex.getMessage());
                return;
            }
        }
        StringBuilder sb = new StringBuilder("Are you sure you want to set " + name + " as Inactive?\n");
        if (!openTournaments.isEmpty()) {
            sb.append("\n\u2022 It will be removed from these upcoming tournaments: ").append(joinNames(openTournaments));
        }
        sb.append("\n\u2022 It can't be added to new tournaments, and no new merchandise can be added.");
        sb.append("\n\u2022 Its existing merchandise and team information stay saved.");
        sb.append("\n\u2022 Set it back to Active to add it back to those tournaments (if they haven't started "
                + "and still have a free slot) and to add merchandise again.");
        gui.ConfirmCard.show(this, "Set Team as Inactive?", sb.toString(), "Set as Inactive", onConfirm);
    }

    private static String joinNames(List<String> names) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < names.size() && i < 5; i++) sb.append(i == 0 ? "" : ", ").append(names.get(i));
        if (names.size() > 5) sb.append(" and ").append(names.size() - 5).append(" more");
        return sb.toString();
    }

    private void handleLogoSelection(File selected, String[] logoPath, TeamLogoUploadPanel logoUpload) {
        if (selected.length() > 5L * 1024 * 1024) {
            onError.accept("Please choose an image that is 5 MB or smaller.");
            return;
        }
        String lower = selected.getName().toLowerCase(Locale.ROOT);
        if (!(lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg"))) {
            onError.accept("Choose a JPG or PNG image.");
            return;
        }
        try {
            File directory = new File("team_logos");
            if (!directory.exists() && !directory.mkdirs()) {
                throw new java.io.IOException("Could not create team_logos folder.");
            }
            File destination = new File(directory, System.currentTimeMillis() + "_" + selected.getName());
            Files.copy(selected.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
            logoPath[0] = destination.getPath();
            logoUpload.setImageFile(destination);
        } catch (Exception ex) {
            onError.accept("Could not copy logo: " + ex.getMessage());
        }
    }

    private void saveTeam(JTextField teamName, JComboBox<GameChoice> gameCombo,
                          JTextField[] players, String[] logoPath, String[] selectedStatus) {
        String name = teamName.getText().trim();
        GameChoice selectedGame = (GameChoice) gameCombo.getSelectedItem();
        List<String> roster = new ArrayList<>();
        for (JTextField field : players) {
            if (!field.getText().trim().isEmpty()) roster.add(field.getText().trim());
        }
        if (name.isEmpty()) { onError.accept("Enter a team name."); return; }
        if (selectedGame == null) { onError.accept("Select a game."); return; }
        if (logoPath[0] == null || logoPath[0].trim().isEmpty()) { onError.accept("Upload a team logo."); return; }
        if (roster.isEmpty()) { onError.accept("Enter at least one player name."); return; }
        try {
            int id = dao.save(name, selectedGame.id, roster, logoPath[0], selectedStatus[0],
                    existing == null ? null : existing.id);
            java.awt.Window window = SwingUtilities.getWindowAncestor(this);
            onSaved.accept(id);   // back to the team list, then show the card over it
            gui.ConfirmCard.success(window, existing == null ? "Team Created!" : "Team Updated!",
                    "\"" + name + "\" was saved.\nTeam ID: TEAM-" + String.format("%04d", id), null);
        } catch (SQLException ex) {
            onError.accept("Could not save team: " + ex.getMessage());
        }
    }

    /** Label (with a red * when required) above an input that fills the card's width. */
    private void addField(JPanel parent, String label, JComponent input) {
        String safeLabel = label.replace("&", "&amp;");
        if (safeLabel.endsWith("*")) {
            safeLabel = safeLabel.substring(0, safeLabel.length() - 1)
                    + "<font color='#D32F2F'>*</font>";
        }
        JLabel fieldLabel = new JLabel("<html>" + safeLabel + "</html>");
        fieldLabel.setFont(LABEL_FONT);
        fieldLabel.setForeground(Color.BLACK);
        fieldLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        int height = input.getPreferredSize().height;
        input.setPreferredSize(new Dimension(FORM_FIELD_WIDTH, height));
        input.setMinimumSize(new Dimension(120, height));
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(fieldLabel);
        parent.add(Box.createVerticalStrut(6));
        parent.add(input);
        parent.add(Box.createVerticalStrut(16));
    }

    /** Bold section title with a thin line under it, at the top of each card. */
    private static void addSectionHeading(JPanel parent, String text) {
        JLabel t = new JLabel(text);
        t.setFont(new Font("Arial", Font.BOLD, 16));
        t.setForeground(Theme.MAROON);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel line = new JPanel();
        line.setBackground(FIELD_LINE);
        line.setAlignmentX(Component.LEFT_ALIGNMENT);
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        line.setPreferredSize(new Dimension(10, 1));
        parent.add(t);
        parent.add(Box.createVerticalStrut(8));
        parent.add(line);
        parent.add(Box.createVerticalStrut(16));
    }

    /** Wraps a column in a rounded grey card with padding; the column keeps a comfortable maximum width. */
    private static JComponent card(JPanel column) {
        Theme.Card c = new Theme.Card(GRAY, 14);
        c.setLayout(new BorderLayout());
        c.setBorder(new EmptyBorder(22, 28, 22, 28));
        c.add(column, BorderLayout.CENTER);
        return c;
    }

    /** Text field that shows a grey hint (e.g. "Enter team name") while it is empty. */
    private static class HintTextField extends JTextField {
        private final String hint;
        HintTextField(String hint) { this.hint = hint; }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setFont(getFont());
                g2.setColor(new Color(0x88, 0x88, 0x88));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(hint, getInsets().left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        }
    }
}