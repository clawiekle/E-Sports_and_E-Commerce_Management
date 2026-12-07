package model.merch;

import dsa.SinglyLinkedList;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A placed order (cash on delivery). The receipt screen is drawn from this. */
public class Order {
    private int orderID;
    private int userID;
    private String fullName;
    private String phone;
    private String address;
    private String city;
    private String province;
    private String paymentMethod = "Cash on Delivery";
    private BigDecimal shippingFee = BigDecimal.ZERO;
    private LocalDateTime createdAt;
    private final SinglyLinkedList items = new SinglyLinkedList(); // OrderItem

    public int getOrderID() { return orderID; }
    public void setOrderID(int orderID) { this.orderID = orderID; }

    public int getUserID() { return userID; }
    public void setUserID(int userID) { this.userID = userID; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getProvince() { return province; }
    public void setProvince(String province) { this.province = province; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public BigDecimal getShippingFee() { return shippingFee; }
    public void setShippingFee(BigDecimal shippingFee) { this.shippingFee = shippingFee; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    /** List of OrderItem (cast with (OrderItem) items.get(i)). */
    public SinglyLinkedList getItems() { return items; }

    /** Order number shown on the receipt, e.g. ES-2026-00012 (year of the order + running number). */
    public String getOrderNo() {
        int year = createdAt == null ? java.time.Year.now().getValue() : createdAt.getYear();
        return String.format("ES-%d-%05d", year, orderID);
    }

    public BigDecimal getSubtotal() {
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = 0; i < items.size(); i++) {
            sum = sum.add(((OrderItem) items.get(i)).getLineTotal());
        }
        return sum;
    }

    public BigDecimal getTotal() { return getSubtotal().add(shippingFee); }
}