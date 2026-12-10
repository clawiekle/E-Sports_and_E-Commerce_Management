package gui.fan.merch;

import gui.Theme;
import gui.merch.FormFields;
import protocol.merch.DavaoRegion;
import protocol.merch.OrderService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Fan checkout, step 1: Shipping Information. PROCEED checks the form and opens the
 * payment / order summary screen. Phone is entered after a fixed "+63"; city and province
 * are dropdowns limited to the Davao Region.
 */
class FanCheckoutPanel extends JPanel {

    private static final String PROVINCE_HINT = "Select your province";
    private static final String CITY_HINT = "Select your city/municipality";
    private static final String CITY_WAIT_HINT = "Select your province first";

    private final FanMerchandisePanel controller;
    private final JTextField nameField = new FormFields.Text("Enter your full name");
    private final JTextField phoneField = new FormFields.Phone("9XX XXX XXXX");
    private final JTextField addressField = new FormFields.Text("Enter your address");
    private final JComboBox<String> cityBox = FormFields.combo(CITY_WAIT_HINT, new String[0]);
    private final JComboBox<String> provinceBox = FormFields.combo(PROVINCE_HINT, DavaoRegion.provinces());

    FanCheckoutPanel(FanMerchandisePanel controller, ShippingInfo previous) {
        this.controller = controller;
        setLayout(new BorderLayout());
        setOpaque(false);

        JPanel page = FanMerchandisePanel.page();
        page.add(controller.createTopBar("CHECKOUT", controller::showCart), BorderLayout.NORTH);

        JScrollPane scroll = FanMerchandisePanel.topScroll(buildCard());
        page.add(scroll, BorderLayout.CENTER);

        JButton proceed = new Theme.Btn("PROCEED", Theme.MAROON, Theme.INK);
        proceed.setPreferredSize(new Dimension(150, 38));
        proceed.addActionListener(e -> proceed());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        south.setOpaque(false);
        south.add(proceed);
        page.add(south, BorderLayout.SOUTH);
        add(page, BorderLayout.CENTER);

        // the city list follows the chosen province
        cityBox.setEnabled(false);
        provinceBox.addActionListener(e -> loadCities(null));

        if (previous != null) {
            nameField.setText(previous.fullName);
            phoneField.setText(previous.phone.substring(3));   // the +63 is already drawn in the field
            addressField.setText(previous.address);
            FormFields.select(provinceBox, previous.province);
            loadCities(previous.city);
        }
    }

    // ------------------------------------------------------------ form

    private JComponent buildCard() {
        Theme.Card card = new Theme.Card(Theme.PANEL_FILL, 20) {
            @Override protected void paintBorder(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.LINE_GRAY);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                g2.dispose();
            }
        };
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(20, 24, 22, 24));

        JLabel title = new JLabel("Shipping Information");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(Color.BLACK);
        title.setAlignmentX(LEFT_ALIGNMENT);
        card.add(title);
        card.add(Box.createVerticalStrut(18));

        addField(card, "Full Name", nameField);
        addField(card, "Phone Number", phoneField);
        addField(card, "Address", addressField);
        // province first: the city list depends on it
        addField(card, "Province", provinceBox);
        addField(card, "City/Municipality", cityBox);
        noHover(provinceBox);
        noHover(cityBox);
        return card;
    }

    /**
     * Turns off the hover highlight in the dropdown list: only a click selects an item, so the
     * maroon highlight stays on the chosen province/city instead of following the mouse.
     */
    private static void noHover(JComboBox<String> box) {
        Object child = box.getUI().getAccessibleChild(box, 0);
        if (!(child instanceof javax.swing.plaf.basic.ComboPopup)) return;
        JList<?> list = ((javax.swing.plaf.basic.ComboPopup) child).getList();
        for (java.awt.event.MouseMotionListener l : list.getMouseMotionListeners()) list.removeMouseMotionListener(l);
        box.setCursor(Cursor.getDefaultCursor());
        list.setCursor(Cursor.getDefaultCursor());
    }

    private void addField(JPanel card, String label, JComponent field) {
        JLabel l = new JLabel("<html>" + label + " <font color='#D63333'>*</font></html>");
        l.setFont(Theme.BOLD.deriveFont(12f));
        l.setForeground(new Color(0x33, 0x33, 0x33));
        l.setAlignmentX(LEFT_ALIGNMENT);
        field.setAlignmentX(LEFT_ALIGNMENT);
        card.add(l);
        card.add(Box.createVerticalStrut(6));
        card.add(field);
        card.add(Box.createVerticalStrut(16));
    }

    /** Fills the city dropdown for the chosen province (and re-selects a city when coming back). */
    private void loadCities(String keep) {
        String province = FormFields.selected(provinceBox);
        if (province.isEmpty()) {
            FormFields.setItems(cityBox, CITY_WAIT_HINT, new String[0]);
            cityBox.setEnabled(false);
            return;
        }
        FormFields.setItems(cityBox, CITY_HINT, DavaoRegion.citiesOf(province));
        cityBox.setEnabled(true);
        FormFields.select(cityBox, keep);
    }

    // ------------------------------------------------------------ action

    private void proceed() {
        String name = nameField.getText().trim();
        String address = addressField.getText().trim();
        String province = FormFields.selected(provinceBox);
        String city = FormFields.selected(cityBox);

        if (name.isEmpty() || phoneField.getText().trim().isEmpty() || address.isEmpty()
                || city.isEmpty() || province.isEmpty()) {
            controller.warn("Please fill in all required shipping fields.");
            return;
        }
        if (name.length() > 100) { controller.warn("Full name must be 100 characters or less."); return; }
        if (address.length() > 255) { controller.warn("Address must be 255 characters or less."); return; }
        String phone = OrderService.normalizePhone(phoneField.getText());
        if (phone == null) {
            controller.warn("Please enter a valid Philippine mobile number: +63 followed by 10 digits "
                    + "(for example 0917 123 4567 or 917 123 4567).");
            phoneField.requestFocusInWindow();
            return;
        }
        controller.showPayment(new ShippingInfo(name, phone, address, city, province));
    }
}