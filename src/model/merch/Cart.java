package model.merch;

import dsa.SinglyLinkedList;

import java.math.BigDecimal;

/**
 * The fan's shopping cart. Lives in memory only (it is not saved to the database
 * until checkout). Items are kept in our own SinglyLinkedList.
 */
public class Cart {
    private final SinglyLinkedList items = new SinglyLinkedList();

    /** The raw list of CartItem (cast with (CartItem) items.get(i)). */
    public SinglyLinkedList getItems() { return items; }

    public boolean isEmpty() { return items.isEmpty(); }

    /** Total number of pieces in the cart (shown on the Cart button). */
    public int totalQuantity() {
        int total = 0;
        for (int i = 0; i < items.size(); i++) {
            total += ((CartItem) items.get(i)).getQuantity();
        }
        return total;
    }

    public BigDecimal subtotal() {
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = 0; i < items.size(); i++) {
            sum = sum.add(((CartItem) items.get(i)).getLineTotal());
        }
        return sum;
    }

    /** Only the ticked lines (what checkout will buy). */
    public SinglyLinkedList selectedItems() {
        SinglyLinkedList out = new SinglyLinkedList();
        for (int i = 0; i < items.size(); i++) {
            CartItem it = (CartItem) items.get(i);
            if (it.isSelected()) out.add(it);
        }
        return out;
    }

    public BigDecimal selectedSubtotal() {
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = 0; i < items.size(); i++) {
            CartItem it = (CartItem) items.get(i);
            if (it.isSelected()) sum = sum.add(it.getLineTotal());
        }
        return sum;
    }

    public boolean hasSelection() { return selectedItems().size() > 0; }

    /** Removes the ticked lines (after they were ordered). */
    public void removeSelected() {
        for (int i = items.size() - 1; i >= 0; i--) {
            if (((CartItem) items.get(i)).isSelected()) items.remove(i);
        }
    }

    /** Adds a product. Returns an error message, or null when added. */
    public String add(Merchandise product, int quantity) {
        if (quantity < 1) return "Quantity must be at least 1.";
        int index = indexOf(product.getMerchID());
        int already = index >= 0 ? ((CartItem) items.get(index)).getQuantity() : 0;
        if (already + quantity > product.getStock()) {
            return "Only " + product.getStock() + " in stock for " + product.getName() + ".";
        }
        if (index >= 0) {
            ((CartItem) items.get(index)).setQuantity(already + quantity);
        } else {
            items.add(new CartItem(product, quantity));
        }
        return null;
    }

    /** Sets an exact quantity (the +/- buttons in the cart). Returns an error message or null. */
    public String setQuantity(int index, int quantity) {
        if (index < 0 || index >= items.size()) return "Item not found.";
        CartItem item = (CartItem) items.get(index);
        if (quantity < 1) return "Quantity must be at least 1.";
        if (quantity > item.getProduct().getStock()) {
            return "Only " + item.getProduct().getStock() + " in stock for " + item.getProduct().getName() + ".";
        }
        item.setQuantity(quantity);
        return null;
    }

    /** Removes the line at this index (uses SinglyLinkedList.remove). */
    public boolean remove(int index) { return items.remove(index); }

    public void clear() { items.clear(); }

    private int indexOf(int merchID) {
        for (int i = 0; i < items.size(); i++) {
            if (((CartItem) items.get(i)).getProduct().getMerchID() == merchID) return i;
        }
        return -1;
    }
}