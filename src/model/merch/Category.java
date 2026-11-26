package model.merch;

/** A product category (Apparel, Accessories, ...). Read from categories_table. */
public class Category {
    private int categoryID;
    private String categoryName;

    public Category(int categoryID, String categoryName) {
        this.categoryID = categoryID;
        this.categoryName = categoryName;
    }

    public int getCategoryID() { return categoryID; }
    public String getCategoryName() { return categoryName; }

    // the combo box in the product form shows this text
    @Override public String toString() { return categoryName; }
}
