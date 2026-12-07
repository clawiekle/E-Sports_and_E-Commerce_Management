package gui.team;

import dao.DatabaseConnection;
import dao.TeamManagementDAO;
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
    private static final Color GRAY = new Color(0xE2, 0xE1, 0xDD);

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

        JPanel body = new JPanel(new GridLayout(1, 2, 1, 0));
        body.setBackground(new Color(0xD0, 0xCF, 0xCB));
        JPanel left = new JPanel();
        left.setBackground(GRAY);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setBorder(new EmptyBorder(18, 16, 18, 16));
        JPanel right = new JPanel();
        right.setBackground(GRAY);
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        right.setBorder(new EmptyBorder(18, 22, 18, 22));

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
        if (existing != null) addStatusSelector(left, selectedStatus);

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

        body.add(left);
        body.add(right);
        add(body, BorderLayout.CENTER);

        JButton cancel = new Theme.Btn("Cancel", GRAY, Color.BLACK);
        cancel.addActionListener(e -> onCancel.run());
        JButton save = new Theme.Btn(existing == null ? "Add Team" : "Save Changes",
                Theme.MAROON, Theme.INK);
        save.addActionListener(e -> saveTeam(teamName, gameCombo, playerFields, logoPath, selectedStatus));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        actions.setOpaque(false);
        actions.add(cancel);
        actions.add(save);
        add(actions, BorderLayout.SOUTH);

    }

    private JTextField[] playerFields;

    private void addPlayersSection(JPanel right) {
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        heading.setAlignmentX(Component.CENTER_ALIGNMENT);
        heading.setPreferredSize(new Dimension(FORM_FIELD_WIDTH, 30));
        heading.setMinimumSize(new Dimension(FORM_FIELD_WIDTH, 30));
        heading.setMaximumSize(new Dimension(FORM_FIELD_WIDTH, 30));
        JLabel playersTitle = new JLabel("TEAM PLAYERS", SwingConstants.CENTER);
        playersTitle.setFont(new Font("Segoe UI", Font.BOLD, 20));
        playersTitle.setForeground(Color.BLACK);
        heading.add(playersTitle, BorderLayout.CENTER);
        right.add(heading);
        right.add(Box.createVerticalStrut(22));

        playerFields = new JTextField[5];
        for (int i = 0; i < playerFields.length; i++) {
            playerFields[i] = createTextField("Enter player " + (i + 1));
            addPlayerField(right, "Enter Player Name " + (i + 1) + " *", playerFields[i]);
        }
    }

    private JTextField[] getPlayerFields(JPanel ignored) {
        return playerFields;
    }

    private JComboBox<GameChoice> createGameCombo() {
        JComboBox<GameChoice> combo = new JComboBox<>();
        combo.setFont(Theme.BASE);
        combo.setBackground(new Color(0xCC, 0xCB, 0xC7));
        combo.setPreferredSize(new Dimension(FORM_FIELD_WIDTH, 42));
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
                if (value == null && index == -1) {
                    setText("Select a game");
                    setForeground(new Color(0x88, 0x88, 0x88));
                }
                return this;
            }
        });
        return combo;
    }

    private JTextField createTextField(String placeholder) {
        JTextField field = new HintTextField(placeholder);
        field.setFont(Theme.BASE);
        field.setBackground(new Color(0xCC, 0xCB, 0xC7));
        field.setBorder(new EmptyBorder(9, 12, 9, 12));
        field.setPreferredSize(new Dimension(FORM_FIELD_WIDTH, 42));
        field.setMinimumSize(new Dimension(FORM_FIELD_WIDTH, 42));
        field.setMaximumSize(new Dimension(FORM_FIELD_WIDTH, 42));
        return field;
    }

    private void addStatusSelector(JPanel left, String[] selectedStatus) {
        JPanel statusRow = new JPanel(new GridLayout(1, 2, 12, 0));
        statusRow.setOpaque(false);
        statusRow.setAlignmentX(Component.CENTER_ALIGNMENT);
        statusRow.setPreferredSize(new Dimension(FORM_FIELD_WIDTH, 36));
        statusRow.setMinimumSize(new Dimension(FORM_FIELD_WIDTH, 36));
        statusRow.setMaximumSize(new Dimension(FORM_FIELD_WIDTH, 36));

        ButtonGroup group = new ButtonGroup();
        JToggleButton active = TeamStatusChoice.create("Active", new Color(0x3E, 0x7D, 0x4F));
        JToggleButton inactive = TeamStatusChoice.create("Inactive", new Color(0xC9, 0x4B, 0x4B));
        group.add(active);
        group.add(inactive);
        boolean isActive = !"Inactive".equalsIgnoreCase(selectedStatus[0]);
        active.setSelected(isActive);
        inactive.setSelected(!isActive);
        active.addActionListener(e -> selectedStatus[0] = "Active");
        inactive.addActionListener(e -> selectedStatus[0] = "Inactive");
        statusRow.add(active);
        statusRow.add(inactive);

        JLabel label = new JLabel("Team Status");
        label.setFont(new Font("Segoe UI", Font.BOLD, 13));
        label.setForeground(Color.BLACK);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        left.add(label);
        left.add(Box.createVerticalStrut(7));
        left.add(statusRow);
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
            JOptionPane.showMessageDialog(this,
                    (existing == null ? "Team created!" : "Team updated!")
                            + "\nTeam ID: TEAM-" + String.format("%04d", id));
            onSaved.accept(id);
        } catch (SQLException ex) {
            onError.accept("Could not save team: " + ex.getMessage());
        }
    }

    private void addField(JPanel parent, String label, JComponent input) {
        String safeLabel = label.replace("&", "&amp;");
        if (safeLabel.endsWith("*")) {
            safeLabel = safeLabel.substring(0, safeLabel.length() - 1)
                    + "<font color='#D32F2F'>*</font>";
        }
        JLabel fieldLabel = new JLabel("<html>" + safeLabel + "</html>");
        fieldLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        fieldLabel.setForeground(Color.BLACK);
        fieldLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        fieldLabel.setPreferredSize(new Dimension(FORM_FIELD_WIDTH, fieldLabel.getPreferredSize().height));
        fieldLabel.setMaximumSize(new Dimension(FORM_FIELD_WIDTH, fieldLabel.getPreferredSize().height));

        int height = input.getPreferredSize().height;
        input.setPreferredSize(new Dimension(FORM_FIELD_WIDTH, height));
        input.setMinimumSize(new Dimension(FORM_FIELD_WIDTH, height));
        input.setMaximumSize(new Dimension(FORM_FIELD_WIDTH, height));
        input.setAlignmentX(Component.CENTER_ALIGNMENT);
        parent.add(fieldLabel);
        parent.add(Box.createVerticalStrut(7));
        parent.add(input);
        parent.add(Box.createVerticalStrut(20));
    }

    private void addPlayerField(JPanel parent, String label, JTextField input) {
        String safeLabel = label.replace("&", "&amp;");
        if (safeLabel.endsWith("*")) {
            safeLabel = safeLabel.substring(0, safeLabel.length() - 1)
                    + "<font color='#D32F2F'>*</font>";
        }
        JPanel item = new JPanel();
        item.setOpaque(false);
        item.setLayout(new BoxLayout(item, BoxLayout.Y_AXIS));
        item.setAlignmentX(Component.CENTER_ALIGNMENT);
        item.setPreferredSize(new Dimension(270, 70));
        item.setMaximumSize(new Dimension(270, 70));
        JLabel fieldLabel = new JLabel("<html>" + safeLabel + "</html>");
        fieldLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        fieldLabel.setForeground(Color.BLACK);
        fieldLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setPreferredSize(new Dimension(270, 38));
        input.setMinimumSize(new Dimension(270, 38));
        input.setMaximumSize(new Dimension(270, 38));
        item.add(fieldLabel);
        item.add(Box.createVerticalStrut(6));
        item.add(input);
        parent.add(item);
        parent.add(Box.createVerticalStrut(17));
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