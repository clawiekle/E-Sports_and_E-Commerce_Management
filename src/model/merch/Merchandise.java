package model.merch;

import java.math.BigDecimal;

/** One merchandise product that belongs to a team. */
public class Merchandise {
    private int merchID;
    private int teamID;
    private String teamName;      // filled when read (joined from team_table)
    private int categoryID;       // 0 = no category
    private String categoryName;  // filled when read (joined from categories_table)
    private String name;
    private BigDecimal price;
    private int stock;
    private String description;
    private String imagePath;     // relative path of the saved image, may be null

    public Merchandise() {
    }

    // used when the admin adds or edits a product (id is set later when editing)
    public Merchandise(int teamID, int categoryID, String name, BigDecimal price,
                       int stock, String description, String imagePath) {
        this.teamID = teamID;
        this.categoryID = categoryID;
        this.name = name;
        this.price = price;
        this.stock = stock;
        this.description = description;
        this.imagePath = imagePath;
    }

    public int getMerchID() { return merchID; }
    public void setMerchID(int merchID) { this.merchID = merchID; }

    public int getTeamID() { return teamID; }
    public void setTeamID(int teamID) { this.teamID = teamID; }

    public String getTeamName() { return teamName; }
    public void setTeamName(String teamName) { this.teamName = teamName; }

    public int getCategoryID() { return categoryID; }
    public void setCategoryID(int categoryID) { this.categoryID = categoryID; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    @Override public String toString() { return name; }
}
