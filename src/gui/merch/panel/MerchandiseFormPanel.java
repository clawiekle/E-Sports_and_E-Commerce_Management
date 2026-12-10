package gui.merch.panel;

import dsa.SinglyLinkedList;
import gui.merch.*;
import model.merch.*;
import protocol.merch.*;
import gui.Theme;
import model.Team;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.sql.SQLException;
import java.util.List;
import java.util.function.Consumer;

/** Admin: add a product, or edit an existing one when "existing" is given. */
public class MerchandiseFormPanel extends JPanel {

    private static final Color CARD_BG = new Color(226, 224, 220);
    private static final Color FIELD_BG = new Color(200, 198, 194);
    private static final String TEAM_HINT = "Select team";
    private static final String CATEGORY_HINT = "Select category";

    private final MerchandiseService service;
    private final Merchandise existing;
    private final Consumer<Team> onDone;

    // The dropdowns are filled from the database every time the form opens (never hard-coded).
    // The first item is only a hint; Team / Category objects follow.
    private final JComboBox<Object> teamBox = new JComboBox<>();
    private final JComboBox<Object> categoryBox = new JComboBox<>();
    private final PlaceholderField nameField = new PlaceholderField("Enter product name");
    private final PlaceholderField priceField = new PlaceholderField("0.00");
    private final PlaceholderField stockField = new PlaceholderField("0");
    private final PlaceholderArea descArea = new PlaceholderArea("Enter product description...");
    private final JLabel errorLabel = new JLabel(" ");

    private final gui.team.TeamLogoUploadPanel upload = new gui.team.TeamLogoUploadPanel();
    private File chosenFile;   // new picture picked in this form (null = keep the saved one when editing)

    public MerchandiseFormPanel(MerchandiseService service, Merchandise existing,
                                Consumer<Team> onDone, Runnable onCancel) {
        this.service = service;
        this.existing = existing;
        this.onDone = onDone;
        boolean edit = existing != null;

        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(25, 40, 25, 25));

        JLabel heading = new JLabel(edit ? "EDIT PRODUCT" : "ADD PRODUCT");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 26));
        heading.setBorder(new EmptyBorder(0, 0, 10, 0));
        add(heading, BorderLayout.NORTH);

        Theme.Card card = new Theme.Card(CARD_BG, 14);
        buildCard(card);

        // the card is as tall as its fields, with the buttons right under it (same as the other forms)
        JPanel stack = new JPanel(new BorderLayout(0, 16));
        stack.setOpaque(false);
        stack.add(card, BorderLayout.NORTH);
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(stack, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(holder, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(20);

        errorLabel.setForeground(new Color(170, 30, 30));
        errorLabel.setFont(Theme.BOLD);
        errorLabel.setBorder(new EmptyBorder(8, 4, 0, 0));
        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.add(scroll, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        buttons.setOpaque(false);
        JButton cancel = new Theme.Btn("Cancel", new Color(0xE2, 0xE1, 0xDD), Color.BLACK);
        JButton submit = new Theme.Btn(edit ? "Save Changes" : "Add Product", Theme.MAROON, Color.WHITE);
        cancel.addActionListener(e -> onCancel.run());
        submit.addActionListener(e -> submit());
        buttons.add(cancel);
        buttons.add(submit);
        stack.add(buttons, BorderLayout.CENTER);

        loadDropdowns();
        fill();
    }

    // ------------------------------------------------------------ columns

    /**
     * Two columns on one grid, so the rows line up:
     *   Team          | Product Image (spans Team .. Price, big enough for the picture)
     *   Category      |
     *   Product Name  |
     *   Price         |
     *   Stock         | Description   <- same row as Stock
     */
    private void buildCard(JPanel card) {
        card.setLayout(new GridBagLayout());
        card.setBorder(new EmptyBorder(24, 28, 24, 28));
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.weightx = 1;
        c.insets = new Insets(0, 0, 16, 28);

        String[] labels = {"Team", "Category", "Product Name", "Price (₱)", "Stock"};
        JComponent[] fields = {styleCombo(teamBox), styleCombo(categoryBox), style(nameField),
                style(priceField), style(stockField)};
        for (int i = 0; i < labels.length; i++) {
            c.gridx = 0;
            c.gridy = i;
            c.weighty = 0;
            // every left field keeps the normal 40 px height: Price used to stretch to the height of the
            // product image next to it, and Stock to the height of Description
            c.fill = GridBagConstraints.HORIZONTAL;
            card.add(row(labels[i], fields[i], 40), c);
        }
        c.fill = GridBagConstraints.BOTH;

        // product image: spans the first four rows
        upload.setPromptTitle("Upload Product Image");
        upload.setBackground(FIELD_BG);
        upload.setPreferredSize(new Dimension(280, 250));
        upload.setMinimumSize(new Dimension(220, 220));
        upload.setOnFileSelected(this::setChosenFile);
        JPanel imageCol = new JPanel(new BorderLayout(0, 6));
        imageCol.setOpaque(false);
        imageCol.add(boldLabel("Product Image"), BorderLayout.NORTH);
        imageCol.add(upload, BorderLayout.CENTER);
        c.gridx = 1;
        c.gridy = 0;
        c.gridheight = 4;
        c.weighty = 0;                       // the image no longer stretches the Price row
        c.insets = new Insets(0, 0, 16, 0);
        card.add(imageCol, c);

        // description: same row as Stock
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        descArea.setFont(Theme.BASE);
        descArea.setBackground(FIELD_BG);
        descArea.setForeground(Color.BLACK);
        descArea.setBorder(new EmptyBorder(8, 10, 8, 10));
        JScrollPane sp = new JScrollPane(descArea, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        c.gridy = 4;
        c.gridheight = 1;
        c.weighty = 0;
        card.add(row("Description", sp, 96), c);   // only the description box is taller

    }

    /** Label above a field of the given height. */
    private JPanel row(String label, JComponent field, int height) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        field.setPreferredSize(new Dimension(200, height));
        p.add(boldLabel(label), BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private static JLabel boldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.BOLD);
        l.setForeground(Color.BLACK);
        return l;
    }

    private JTextField style(JTextField f) {
        f.setFont(Theme.BASE);
        f.setBackground(FIELD_BG);
        f.setForeground(Color.BLACK);
        f.setBorder(new EmptyBorder(0, 10, 0, 10));
        return f;
    }

    private JComboBox<Object> styleCombo(JComboBox<Object> box) {
        box.setFont(Theme.BASE);
        box.setBackground(FIELD_BG);
        box.setForeground(Color.BLACK);
        box.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value,
                                                                    int index, boolean isSelected, boolean hasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, hasFocus);
                boolean hint = value instanceof String;   // the placeholder item
                setForeground(isSelected ? Color.WHITE : (hint ? Theme.TEXT_MUTED : Color.BLACK));
                setBackground(isSelected ? Theme.MAROON : Color.WHITE);
                return this;
            }
        });
        return box;
    }

    // ------------------------------------------------------------ upload box

    // the service does the real validation (type and size) when the form is submitted
    private void setChosenFile(File file) {
        chosenFile = file;
        upload.setImageFile(file);
    }

    // ------------------------------------------------------------ data

    private void loadDropdowns() {
        try {
            teamBox.addItem(TEAM_HINT);
            SinglyLinkedList teams = service.getTeams();
            for (int i = 0; i < teams.size(); i++) teamBox.addItem(teams.get(i));
            // editing a product whose team is Inactive: keep that team in the list (new products stay blocked)
            if (existing != null) {
                boolean listed = false;
                for (int i = 0; i < teams.size(); i++) {
                    if (((Team) teams.get(i)).getTeamID() == existing.getTeamID()) listed = true;
                }
                if (!listed) teamBox.addItem(new Team(existing.getTeamID(), existing.getTeamName(), "", 0, ""));
            }

            categoryBox.addItem(CATEGORY_HINT);
            SinglyLinkedList categories = service.getCategories();
            for (int i = 0; i < categories.size(); i++) categoryBox.addItem(categories.get(i));

            if (teams.isEmpty()) SwingUtilities.invokeLater(() -> gui.CenterNotice.show(this, "There are no teams yet. Add a team first."));
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Could not load teams and categories: " + ex.getMessage(),
                    "Database error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // edit mode: put the saved values in the fields
    private void fill() {
        if (existing == null) return;
        for (int i = 0; i < teamBox.getItemCount(); i++) {
            Object o = teamBox.getItemAt(i);
            if (o instanceof Team && ((Team) o).getTeamID() == existing.getTeamID()) teamBox.setSelectedIndex(i);
        }
        for (int i = 0; i < categoryBox.getItemCount(); i++) {
            Object o = categoryBox.getItemAt(i);
            if (o instanceof Category && ((Category) o).getCategoryID() == existing.getCategoryID()) categoryBox.setSelectedIndex(i);
        }
        nameField.setText(existing.getName());
        priceField.setText(existing.getPrice().toPlainString());
        stockField.setText(String.valueOf(existing.getStock()));
        descArea.setText(existing.getDescription() == null ? "" : existing.getDescription());
        if (existing.getImagePath() != null) {
            File saved = new File(existing.getImagePath());
            if (saved.isFile()) upload.setImageFile(saved);
        }
    }

    private void submit() {
        Object team = teamBox.getSelectedItem();
        Object category = categoryBox.getSelectedItem();
        int teamId = team instanceof Team ? ((Team) team).getTeamID() : 0;
        int categoryId = category instanceof Category ? ((Category) category).getCategoryID() : 0;
        try {
            String error = existing == null
                    ? service.create(teamId, categoryId, nameField.getText(), priceField.getText(),
                    stockField.getText(), descArea.getText(), chosenFile)
                    : service.update(existing, teamId, categoryId, nameField.getText(), priceField.getText(),
                    stockField.getText(), descArea.getText(), chosenFile);
            if (error != null) {
                gui.CenterNotice.show(this, error);
                return;
            }
            SuccessDialog.show(this, existing == null ? "Product Added" : "Product Updated",
                    "\"" + nameField.getText().trim() + "\" was saved successfully.");
            onDone.accept((Team) team);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Could not save the product: " + ex.getMessage(),
                    "Database error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ------------------------------------------------------------ placeholder inputs

    private static class PlaceholderField extends JTextField {
        private final String placeholder;
        PlaceholderField(String placeholder) { this.placeholder = placeholder; }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setFont(getFont());
                g2.setColor(new Color(0x70, 0x6E, 0x6A));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(placeholder, getInsets().left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        }
    }

    private static class PlaceholderArea extends JTextArea {
        private final String placeholder;
        PlaceholderArea(String placeholder) { this.placeholder = placeholder; }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setFont(getFont());
                g2.setColor(new Color(0x70, 0x6E, 0x6A));
                g2.drawString(placeholder, getInsets().left, getInsets().top + g2.getFontMetrics().getAscent());
                g2.dispose();
            }
        }
    }
}