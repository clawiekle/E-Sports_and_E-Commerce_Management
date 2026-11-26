package service.merch;

import dao.ActivityDAO;
import dao.merchandise.*;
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
        if (!phone.trim().matches("[0-9+\\- ]{7,20}")) return "Please enter a valid phone number.";
        if (address.trim().length() > 255) return "Address must be 255 characters or less.";
        if (city.trim().length() > 100) return "City must be 100 characters or less.";
        if (province.trim().length() > 100) return "Province must be 100 characters or less.";
        return null;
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
        order.setPhone(phone.trim());
        order.setAddress(address.trim());
        order.setCity(city.trim());
        order.setProvince(province.trim());
        order.setShippingFee(SHIPPING_FEE);
        order.setCreatedAt(LocalDateTime.now().withNano(0)); // date and time shown on the receipt
        for (int i = 0; i < cartItems.size(); i++) {
            CartItem ci = (CartItem) cartItems.get(i);
            order.getItems().add(new OrderItem(ci.getProduct().getMerchID(), ci.getProduct().getName(),
                    ci.getProduct().getPrice(), ci.getQuantity()));
        }

        String problem = orderDAO.place(order);
        if (problem != null) return new OrderResult(problem, null);

        // the order is already saved, so a logging problem must not make it look failed
        try {
            activityDAO.log("Order " + order.getOrderNo() + " was placed by " + user.getUsername());
        } catch (SQLException ignored) {
        }
        return new OrderResult(null, order);
    }

    private static boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
}
