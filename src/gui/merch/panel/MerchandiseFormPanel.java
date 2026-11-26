package gui.merch.panel;

import dsa.SinglyLinkedList;
import gui.merch.*;
import model.merch.*;
import service.merch.*;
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

    private final ProductImage preview = new ProductImage(12);
    private final CardLayout uploadCards = new CardLayout();
    private final JPanel uploadBody = new JPanel(uploadCards);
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
        card.setLayout(new GridLayout(1, 2));
        card.add(buildLeft());
        card.add(buildRight());

        JScrollPane scroll = new JScrollPane(card, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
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
        center.add(errorLabel, BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 0));
        buttons.setOpaque(false);
        JButton cancel = new Theme.Btn("Cancel", Theme.MAROON_LIGHT, Theme.INK);
        JButton submit = new Theme.Btn(edit ? "Save Changes" : "Add Product", Theme.MAROON, Color.WHITE);
        cancel.addActionListener(e -> onCancel.run());
        submit.addActionListener(e -> submit());
        buttons.add(cancel);
        buttons.add(submit);
        add(buttons, BorderLayout.SOUTH);

        loadDropdowns();
        fill();
    }

    // ------------------------------------------------------------ columns

    private JPanel buildLeft() {
        JPanel p = column();
        addRow(p, "Team", styleCombo(teamBox));
        addRow(p, "Category", styleCombo(categoryBox));
        addRow(p, "Product Name", style(nameField));
        addRow(p, "Price", style(priceField));
        addRow(p, "Stock", style(stockField));
        return p;
    }

    private JPanel buildRight() {
        JPanel p = column();

        JLabel upload = new JLabel("Product Image");
        upload.setFont(Theme.BOLD);
        upload.setAlignmentX(LEFT_ALIGNMENT);
        p.add(upload);
        p.add(Box.createVerticalStrut(6));
        p.add(buildUploadBox());
        p.add(Box.createVerticalStrut(18));

        JLabel desc = new JLabel("Description");
        desc.setFont(Theme.BOLD);
        desc.setAlignmentX(LEFT_ALIGNMENT);
        p.add(desc);
        p.add(Box.createVerticalStrut(6));
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        descArea.setFont(Theme.BASE);
        descArea.setBackground(FIELD_BG);
        descArea.setForeground(Color.BLACK);
        descArea.setBorder(new EmptyBorder(8, 10, 8, 10));
        JScrollPane sp = new JScrollPane(descArea, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.setAlignmentX(LEFT_ALIGNMENT);
        sp.setPreferredSize(new Dimension(200, 110));
        sp.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        p.add(sp);
        return p;
    }

    private JPanel column() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(24, 28, 24, 28));
        return p;
    }

    private void addRow(JPanel p, String label, JComponent field) {
        JLabel l = new JLabel(label);
        l.setFont(Theme.BOLD);
        l.setAlignmentX(LEFT_ALIGNMENT);
        field.setAlignmentX(LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        field.setPreferredSize(new Dimension(200, 40));
        p.add(l);
        p.add(Box.createVerticalStrut(6));
        p.add(field);
        p.add(Box.createVerticalStrut(16));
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

    private JComponent buildUploadBox() {
        JPanel hint = new JPanel();
        hint.setOpaque(false);
        hint.setLayout(new BoxLayout(hint, BoxLayout.Y_AXIS));
        JLabel a = new JLabel("Click to upload or drag and drop");
        a.setFont(Theme.BOLD);
        JLabel b = new JLabel("PNG or JPG, up to 5 MB");
        b.setFont(Theme.SMALL);
        b.setForeground(Theme.TEXT_MUTED);
        a.setAlignmentX(CENTER_ALIGNMENT);
        b.setAlignmentX(CENTER_ALIGNMENT);
        hint.add(Box.createVerticalGlue());
        hint.add(a);
        hint.add(Box.createVerticalStrut(4));
        hint.add(b);
        hint.add(Box.createVerticalGlue());

        uploadBody.setOpaque(false);
        uploadBody.setBorder(new EmptyBorder(8, 8, 8, 8));
        uploadBody.add(hint, "HINT");
        uploadBody.add(preview, "PREVIEW");

        // dashed border box
        JPanel box = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(FIELD_BG);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.setColor(new Color(0x88, 0x84, 0x80));
                g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                        new float[]{6f, 5f}, 0f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
                g2.dispose();
            }
        };
        box.setOpaque(false);
        box.add(uploadBody, BorderLayout.CENTER);
        box.setAlignmentX(LEFT_ALIGNMENT);
        box.setPreferredSize(new Dimension(200, 170));
        box.setMaximumSize(new Dimension(Integer.MAX_VALUE, 170));
        box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        // click to choose a file
        MouseAdapter click = new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { chooseFile(); }
        };
        for (Component c : new Component[]{box, uploadBody, hint, preview}) c.addMouseListener(click);

        // drag and drop a file onto the box
        TransferHandler drop = new TransferHandler() {
            @Override public boolean canImport(TransferSupport s) { return s.isDataFlavorSupported(DataFlavor.javaFileListFlavor); }
            @Override public boolean importData(TransferSupport s) {
                if (!canImport(s)) return false;
                try {
                    List<?> files = (List<?>) s.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
                    if (!files.isEmpty()) setChosenFile((File) files.get(0));
                    return true;
                } catch (Exception ex) {
                    return false;
                }
            }
        };
        for (JComponent c : new JComponent[]{box, uploadBody, hint, preview}) c.setTransferHandler(drop);
        return box;
    }

    private void chooseFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("PNG or JPG images", "png", "jpg", "jpeg"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            setChosenFile(chooser.getSelectedFile());
        }
    }

    // the service does the real validation (type and size) when the form is submitted
    private void setChosenFile(File file) {
        chosenFile = file;
        preview.setFile(file);
        uploadCards.show(uploadBody, "PREVIEW");
        errorLabel.setText(" ");
    }

    // ------------------------------------------------------------ data

    private void loadDropdowns() {
        try {
            teamBox.addItem(TEAM_HINT);
            SinglyLinkedList teams = service.getTeams();
            for (int i = 0; i < teams.size(); i++) teamBox.addItem(teams.get(i));

            categoryBox.addItem(CATEGORY_HINT);
            SinglyLinkedList categories = service.getCategories();
            for (int i = 0; i < categories.size(); i++) categoryBox.addItem(categories.get(i));

            if (teams.isEmpty()) errorLabel.setText("There are no teams yet. Add a team first.");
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
            preview.setPath(existing.getImagePath());
            uploadCards.show(uploadBody, "PREVIEW");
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
                errorLabel.setText(error);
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
