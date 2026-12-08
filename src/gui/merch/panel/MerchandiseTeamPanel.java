package gui.merch.panel;

import dsa.SinglyLinkedList;
import gui.Theme;
import gui.merch.Money;
import gui.merch.ProductImage;
import gui.merch.ProfileBadge;
import gui.merch.SearchBox;
import model.Team;
import model.merch.Merchandise;
import service.merch.MerchandiseService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.RoundRectangle2D;
import java.sql.SQLException;
import java.util.function.Consumer;

/** Admin: all products of one team shown in a table (Image, Name, Category, Price, Stock, Status, Actions). */
public class MerchandiseTeamPanel extends JPanel {

    private static final Color TABLE_GRAY = new Color(0xE2, 0xE1, 0xDD);
    private static final Color GRID = new Color(0xD0, 0xCF, 0xCB);
    private static final Color SELECTED = new Color(0xCE, 0xCD, 0xC8);
    private static final int ACTIONS_COL = 6;

    private final MerchandiseService service;
    private final Team team;
    private final Consumer<Merchandise> onEdit;
    private final Runnable onEmpty;
    private final SearchBox searchBox = new SearchBox("Search product...", this::applyFilter);
    private final ProductTableModel model = new ProductTableModel();
    private final JTable table = new JTable(model) {
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getRowCount() == 0) {                       // empty message when the search matches nothing
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                g2.setColor(Theme.TEXT_MUTED);
                String text = "No product found.";
                g2.drawString(text, (getWidth() - g2.getFontMetrics().stringWidth(text)) / 2, 40);
                g2.dispose();
            }
        }
    };
    private SinglyLinkedList allProducts = new SinglyLinkedList();

    public MerchandiseTeamPanel(MerchandiseService service, Team team, Runnable onBack,
                                Consumer<Merchandise> onEdit, Runnable onAdd, Runnable onEmpty) {
        this.service = service;
        this.team = team;
        this.onEdit = onEdit;
        this.onEmpty = onEmpty;

        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(25, 25, 25, 25));

        // ---- top row: back arrow + title ............ admin badge
        JLabel title = new JLabel("TEAM MERCHANDISE");
        title.setFont(Theme.TITLE);
        title.setForeground(Color.BLACK);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);
        left.add(buildBackButton(onBack));
        left.add(title);
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(left, BorderLayout.WEST);
        bar.add(new ProfileBadge("Admin"), BorderLayout.EAST);

        // ---- second row: team banner ............ search + add product
        JButton addBtn = new Theme.Btn("+ Add Product", Theme.MAROON, Theme.INK);
        addBtn.addActionListener(e -> onAdd.run());
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        tools.setOpaque(false);
        tools.add(searchBox);
        tools.add(addBtn);
        JPanel toolsHolder = new JPanel(new GridBagLayout());   // keeps the tools vertically centred on the banner
        toolsHolder.setOpaque(false);
        toolsHolder.add(tools);

        JPanel row = new JPanel(new BorderLayout(16, 0));
        row.setOpaque(false);
        row.add(buildBanner(), BorderLayout.CENTER);
        row.add(toolsHolder, BorderLayout.EAST);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        bar.setAlignmentX(LEFT_ALIGNMENT);
        row.setAlignmentX(LEFT_ALIGNMENT);
        top.add(bar);
        top.add(Box.createVerticalStrut(16));
        top.add(row);
        add(top, BorderLayout.NORTH);

        add(buildTableCard(), BorderLayout.CENTER);
        reload();
    }

    // ------------------------------------------------------------------ pieces

    private JButton buildBackButton(Runnable onBack) {
        JButton back = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? new Color(0xD0, 0xCF, 0xCB) : new Color(0xE2, 0xE1, 0xDD));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(new Color(0x55, 0x55, 0x55));
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int cx = getWidth() / 2, cy = getHeight() / 2;
                g2.drawLine(cx + 3, cy - 7, cx - 3, cy);
                g2.drawLine(cx - 3, cy, cx + 3, cy + 7);
                g2.dispose();
            }
        };
        back.setPreferredSize(new Dimension(40, 40));
        back.setContentAreaFilled(false);
        back.setBorderPainted(false);
        back.setFocusPainted(false);
        back.setRolloverEnabled(true);
        back.setToolTipText("Back");
        back.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        back.addActionListener(e -> onBack.run());
        return back;
    }

    /** Maroon rounded banner: "TEAM CRIMSON" with a small "Official Merchandise" line, both centred. */
    private JPanel buildBanner() {
        Theme.Card banner = new Theme.Card(Theme.MAROON, 20);
        banner.setLayout(new BoxLayout(banner, BoxLayout.Y_AXIS));
        banner.setBorder(new EmptyBorder(14, 26, 14, 26));

        JLabel name = new JLabel("TEAM " + team.getTeamName().toUpperCase());
        name.setFont(new Font("Segoe UI", Font.BOLD, 22));
        name.setForeground(Theme.INK);
        name.setAlignmentX(CENTER_ALIGNMENT);
        JLabel sub = new JLabel("Official Merchandise");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        sub.setForeground(Theme.INK);
        sub.setAlignmentX(CENTER_ALIGNMENT);
        banner.add(name);
        banner.add(sub);
        return banner;
    }

    private JPanel buildTableCard() {
        configureTable();
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);

        // rounded grey card; the clip keeps the maroon header inside the rounded corners
        Theme.Card card = new Theme.Card(TABLE_GRAY, 18) {
            @Override protected void paintChildren(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setClip(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 18, 18));
                super.paintChildren(g2);
                g2.dispose();
            }
        };
        card.setLayout(new BorderLayout());
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private void configureTable() {
        table.setOpaque(false);
        table.setRowHeight(62);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setForeground(Color.BLACK);
        table.setGridColor(GRID);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);

        // header: maroon bar with cream text
        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(0, 44));
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value,
                                                                     boolean selected, boolean focus, int row, int column) {
                super.getTableCellRendererComponent(t, value, false, false, row, column);
                setOpaque(true);
                setBackground(Theme.MAROON);
                setForeground(Theme.INK);
                setFont(new Font("Segoe UI", Font.BOLD, 13));
                setHorizontalAlignment(SwingConstants.CENTER);
                return this;
            }
        });

        // body cells
        DefaultTableCellRenderer center = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value,
                                                                     boolean selected, boolean focus, int row, int column) {
                super.getTableCellRendererComponent(t, value, selected, false, row, column);
                setOpaque(selected);
                setBackground(SELECTED);
                setForeground(Color.BLACK);
                setHorizontalAlignment(SwingConstants.CENTER);
                return this;
            }
        };
        table.setDefaultRenderer(Object.class, center);
        table.getColumnModel().getColumn(0).setCellRenderer(new ImageRenderer());
        table.getColumnModel().getColumn(5).setCellRenderer(new StatusRenderer());
        table.getColumnModel().getColumn(ACTIONS_COL).setCellRenderer(new ActionsRenderer());

        int[] widths = {90, 200, 120, 110, 80, 120, 120};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        // click the left half of the Actions cell = edit, right half = delete (same as Team Management)
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                int col = table.columnAtPoint(e.getPoint());
                if (row < 0 || col != ACTIONS_COL) return;
                Merchandise m = model.getAt(table.convertRowIndexToModel(row));
                Rectangle cell = table.getCellRect(row, col, false);
                if (e.getX() < cell.x + cell.width / 2) onEdit.accept(m);
                else delete(m);
            }
        });
        table.addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                table.setCursor(table.columnAtPoint(e.getPoint()) == ACTIONS_COL
                        ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            }
        });
    }

    // -------------------------------------------------------------------- data

    private void reload() {
        try {
            allProducts = service.getByTeam(team.getTeamID());
        } catch (SQLException ex) {
            allProducts = new SinglyLinkedList();
            JOptionPane.showMessageDialog(this, "Could not load products: " + ex.getMessage(),
                    "Database error", JOptionPane.ERROR_MESSAGE);
        }
        applyFilter();
    }

    /** Shows only the products whose name or category contains the search text. */
    private void applyFilter() {
        String text = searchBox.getText().trim().toLowerCase();
        SinglyLinkedList shown = new SinglyLinkedList();
        for (int i = 0; i < allProducts.size(); i++) {
            Merchandise m = (Merchandise) allProducts.get(i);
            String category = m.getCategoryName() == null ? "" : m.getCategoryName().toLowerCase();
            if (text.isEmpty() || m.getName().toLowerCase().contains(text) || category.contains(text)) {
                shown.add(m);
            }
        }
        model.setRows(shown);
    }

    private void delete(Merchandise m) {
        int choice = JOptionPane.showConfirmDialog(this, "Delete \"" + m.getName() + "\"? This cannot be undone.",
                "Delete product", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;
        try {
            String error = service.delete(m);
            if (error != null) {
                JOptionPane.showMessageDialog(this, error, "Delete product", JOptionPane.WARNING_MESSAGE);
            }
            if (service.getByTeam(team.getTeamID()).isEmpty()) {
                onEmpty.run();   // the team has no products left -> back to the team list
            } else {
                reload();
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Could not delete the product: " + ex.getMessage(),
                    "Database error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ------------------------------------------------------------ table model

    private static class ProductTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"Image", "Product Name", "Category", "Price", "Stock", "Status", "Actions"};
        private SinglyLinkedList rows = new SinglyLinkedList();

        void setRows(SinglyLinkedList rows) {
            this.rows = rows;
            fireTableDataChanged();
        }

        Merchandise getAt(int row) { return (Merchandise) rows.get(row); }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return COLUMNS.length; }
        @Override public String getColumnName(int c) { return COLUMNS[c]; }

        @Override public Object getValueAt(int row, int col) {
            Merchandise m = getAt(row);
            switch (col) {
                case 0: return m.getImagePath();
                case 1: return m.getName();
                case 2: return m.getCategoryName() == null ? "-" : m.getCategoryName();
                case 3: return Money.format(m.getPrice());
                case 4: return m.getStock();
                case 5: return m.getStock() > 0 ? "In Stock" : "Out of Stock";
                default: return "";
            }
        }
    }

    // --------------------------------------------------------------- renderers

    /**
     * Edit and delete icon buttons, same look as the other tables (Team / Tournament Management)
     * but centred vertically so they line up with the picture and status in the taller rows.
     */
    private static class ActionsRenderer extends JPanel implements TableCellRenderer {
        ActionsRenderer() {
            setLayout(new GridBagLayout());               // centres the buttons both ways
            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
            buttons.setOpaque(false);
            buttons.add(makeButton("/icons/edit.png", "\u270E", new Color(0x2B, 0x2B, 0x2B)));
            buttons.add(makeButton("/icons/delete.png", "\uD83D\uDDD1", new Color(0xD9, 0x4A, 0x4A)));
            add(buttons);
        }

        private JButton makeButton(String iconPath, String fallback, Color foreground) {
            JButton button = new JButton();
            java.net.URL url = getClass().getResource(iconPath);
            if (url != null) {
                button.setIcon(new ImageIcon(new ImageIcon(url).getImage().getScaledInstance(16, 16, Image.SCALE_SMOOTH)));
            } else {
                button.setText(fallback);
                button.setForeground(foreground);
                button.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 16));
            }
            button.setPreferredSize(new Dimension(34, 28));
            button.setMargin(new Insets(0, 0, 0, 0));
            button.setFocusable(false);
            button.setBackground(new Color(0xF0, 0xF0, 0xF0));
            button.setBorder(BorderFactory.createLineBorder(new Color(0xBB, 0xBB, 0xBB)));
            return button;
        }

        @Override public Component getTableCellRendererComponent(JTable t, Object value,
                                                                 boolean selected, boolean focus, int row, int column) {
            setOpaque(selected);
            setBackground(SELECTED);
            return this;
        }
    }

    /** Small rounded product picture (or the placeholder when there is none). */
    private static class ImageRenderer implements TableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object value,
                                                                 boolean selected, boolean focus, int row, int column) {
            ProductImage image = new ProductImage(8);
            image.setPath(value == null ? null : value.toString());
            image.setPreferredSize(new Dimension(52, 46));
            JPanel wrapper = new JPanel(new GridBagLayout());
            wrapper.setOpaque(selected);
            wrapper.setBackground(SELECTED);
            wrapper.add(image);
            return wrapper;
        }
    }

    /** Green "In Stock" / red "Out of Stock" pill. */
    private static class StatusRenderer implements TableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object value,
                                                                 boolean selected, boolean focus, int row, int column) {
            String status = value == null ? "" : value.toString();
            JLabel badge = new JLabel(status, SwingConstants.CENTER) {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor("In Stock".equals(status) ? new Color(0x3E, 0x7D, 0x4F) : new Color(0xC9, 0x4B, 0x4B));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            badge.setOpaque(false);
            badge.setForeground(Color.WHITE);
            badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
            badge.setPreferredSize(new Dimension(88, 22));
            JPanel wrapper = new JPanel(new GridBagLayout());
            wrapper.setOpaque(selected);
            wrapper.setBackground(SELECTED);
            wrapper.add(badge);
            return wrapper;
        }
    }
}