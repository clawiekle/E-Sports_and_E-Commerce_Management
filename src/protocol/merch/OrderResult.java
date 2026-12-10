package protocol.merch;

import model.merch.*;

/** Outcome of placing an order, same idea as LoginResult: an error message or the saved order. */
public class OrderResult {

    private final String error; // null when the order was placed
    private final Order order;  // only set when error == null

    public OrderResult(String error, Order order) {
        this.error = error;
        this.order = order;
    }

    public boolean isSuccess() { return error == null; }
    public String getError() { return error; }
    public Order getOrder() { return order; }
}
