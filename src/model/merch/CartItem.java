package model.merch;

import java.math.BigDecimal;

/** One line in the fan's cart: a product and how many of it. */
public class CartItem {
    private final Merchandise product;
    private int quantity;
    private boolean selected = true; // ticked in the cart screen -> included in checkout

    public CartItem(Merchandise product, int quantity) {
        this.product = product;
        this.quantity = quantity;
    }

    public Merchandise getProduct() { return product; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public boolean isSelected() { return selected; }
    public void setSelected(boolean selected) { this.selected = selected; }

    public BigDecimal getLineTotal() {
        return product.getPrice().multiply(BigDecimal.valueOf(quantity));
    }
}