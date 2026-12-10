package protocol.merch;

import database.ActivityDAO;
import database.merchandise.*;
import dsa.SinglyLinkedList;
import model.merch.*;
import model.User;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;

/** Checkout (cash on delivery): validates the shipping details and places the order. */
public class OrderService {

    /** Flat delivery fee added to every order. */
    public static final BigDecimal SHIPPING_FEE = new BigDecimal("50.00");

    private final OrderDAO orderDAO = new OrderDAO();
    private final ActivityDAO activityDAO = new ActivityDAO();

    /** Checks the shipping form. Returns an error message, or null when it is fine. */
    static String checkInput(String fullName, String phone, String address, String city, String province) {
        if (isBlank(fullName) || isBlank(phone) || isBlank(address) || isBlank(city) || isBlank(province)) {
            return "Please fill in all required shipping fields.";
        }
        if (fullName.trim().length() > 100) return "Full name must be 100 characters or less.";
        if (normalizePhone(phone) == null) return "Please enter a valid Philippine mobile number (+63 followed by 10 digits).";
        if (address.trim().length() > 255) return "Address must be 255 characters or less.";
        if (!DavaoRegion.isValid(province.trim(), city.trim())) {
            return "Please choose a province and city/municipality from the Davao Region.";
        }
        return null;
    }

    /**
     * Turns what the fan typed into +63XXXXXXXXXX, or null when it is not a valid mobile number.
     * Accepts 9171234567, 09171234567 (the leading 0 is what +63 replaces) and +639171234567.
     */
    public static String normalizePhone(String raw) {
        if (raw == null) return null;
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.length() == 12 && digits.startsWith("63")) digits = digits.substring(2);
        else if (digits.length() == 11 && digits.startsWith("0")) digits = digits.substring(1);
        if (!digits.matches("9[0-9]{9}")) return null;
        return "+63" + digits;
    }

    /** +639171234567 -> "+63 917 123 4567" for display. */
    public static String formatPhone(String normalized) {
        if (normalized == null || !normalized.matches("\\+63[0-9]{10}")) return normalized;
        return normalized.substring(0, 3) + " " + normalized.substring(3, 6) + " "
                + normalized.substring(6, 9) + " " + normalized.substring(9);
    }

    /**
     * Places the order. cartItems is the cart's list of CartItem. Prices and stock are
     * re-checked against the database inside OrderDAO.place, so the screen cannot cheat.
     */
    public OrderResult placeOrder(User user, String fullName, String phone, String address,
                                  String city, String province, SinglyLinkedList cartItems) throws SQLException {
        if (cartItems == null || cartItems.isEmpty()) return new OrderResult("Your cart is empty.", null);
        String error = checkInput(fullName, phone, address, city, province);
        if (error != null) return new OrderResult(error, null);

        Order order = new Order();
        order.setUserID(user.getUserId());
        order.setFullName(fullName.trim());
        order.setPhone(normalizePhone(phone));
        order.setAddress(address.trim());
        order.setCity(city.trim());
        order.setProvince(province.trim());
        order.setShippingFee(SHIPPING_FEE);
        order.setCreatedAt(LocalDateTime.now().withNano(0)); // date and time shown on the receipt
        for (int i = 0; i < cartItems.size(); i++) {
            CartItem ci = (CartItem) cartItems.get(i);
            OrderItem line = new OrderItem(ci.getProduct().getMerchID(), ci.getProduct().getName(),
                    ci.getProduct().getPrice(), ci.getQuantity());
            line.setImagePath(ci.getProduct().getImagePath());       // so the receipt can show the picture
            line.setCategoryName(ci.getProduct().getCategoryName());
            order.getItems().add(line);
        }

        String problem = orderDAO.place(order);
        if (problem != null) return new OrderResult(problem, null);

        // the order is already saved, so a logging problem must not make it look failed
        try {
            int units = 0;
            for (int i = 0; i < order.getItems().size(); i++) units += ((OrderItem) order.getItems().get(i)).getQuantity();
            activityDAO.logUser(user, ActivityDAO.PURCHASE, "purchased " + units + " item(s) - order "
                    + order.getOrderNo() + ", total " + gui.merch.Money.format(order.getTotal()));
        } catch (SQLException ignored) {
        }
        return new OrderResult(null, order);
    }

    private static boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
}