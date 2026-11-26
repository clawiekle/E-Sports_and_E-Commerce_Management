package model.merch;

import java.math.BigDecimal;

/** One purchased line of an order. Name and price are copied from the product at purchase time. */
public class OrderItem {
    private int merchID;
    private String merchName;
    private BigDecimal unitPrice;
    private int quantity;

    public OrderItem(int merchID, String merchName, BigDecimal unitPrice, int quantity) {
        this.merchID = merchID;
        this.merchName = merchName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    public int getMerchID() { return merchID; }
    public String getMerchName() { return merchName; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }

    public void setMerchName(String merchName) { this.merchName = merchName; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

    public BigDecimal getLineTotal() { return unitPrice.multiply(BigDecimal.valueOf(quantity)); }
}
