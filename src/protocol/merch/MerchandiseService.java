package protocol.merch;

import database.ActivityDAO;
import database.merchandise.*;
import database.TeamDAO;
import dsa.SinglyLinkedList;
import model.merch.*;
import protocol.LoginResult;
import database.merchandise.*;
import database.*;
import model.*;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Locale;
import java.util.UUID;

/** Merchandise rules for admin (CRUD) and fan (browse). Returns an error String, null = success. */
public class MerchandiseService {

    /** Uploaded product images are copied here; only the relative path goes in the database. */
    public static final String IMAGE_FOLDER = "merch_images";
    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024; // 5 MB

    private final MerchandiseDAO merchandiseDAO = new MerchandiseDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final TeamDAO teamDAO = new TeamDAO();
    private final ActivityDAO activityDAO = new ActivityDAO();

    // ------------------------------------------------------------------- reading

    public SinglyLinkedList getTeamsWithMerchandise(String search) throws SQLException {
        return merchandiseDAO.getTeamsWithMerchandise(search == null ? "" : search.trim());
    }

    public SinglyLinkedList getByTeam(int teamId) throws SQLException { return merchandiseDAO.getByTeam(teamId); }

    public Merchandise getById(int merchId) throws SQLException { return merchandiseDAO.getById(merchId); }

    /** Every team (for the Team dropdown) - always straight from the database. */
    public SinglyLinkedList getTeams() throws SQLException { return teamDAO.getAllActive(""); }

    /** Every category (for the Category dropdown) - always straight from the database. */
    public SinglyLinkedList getCategories() throws SQLException { return categoryDAO.getAll(); }

    // ------------------------------------------------------------------- CRUD

    /** Adds a product. image is required. */
    public String create(int teamId, int categoryId, String name, String priceText, String stockText,
                         String description, File image) throws SQLException {
        String error = checkFields(teamId, categoryId, name, priceText, stockText, description, image != null);
        if (error == null && image != null) error = checkImage(image);
        if (error != null) return error;

        name = name.trim();
        error = checkDatabase(teamId, categoryId, name, 0);
        if (error != null) return error;

        String savedPath;
        try {
            savedPath = saveImage(image);
        } catch (IOException e) {
            return "Could not save the image: " + e.getMessage();
        }
        Merchandise m = new Merchandise(teamId, categoryId, name, new BigDecimal(priceText.trim()),
                Integer.parseInt(stockText.trim()), clean(description), savedPath);
        try {
            merchandiseDAO.add(m);
        } catch (SQLException e) {
            deleteImageQuietly(savedPath); // do not leave an orphan file behind
            throw e;
        }
        log("Product \"" + name + "\" was added");
        return null;
    }

    /** Edits a product. newImage = null keeps the current image. */
    public String update(Merchandise existing, int teamId, int categoryId, String name, String priceText,
                         String stockText, String description, File newImage) throws SQLException {
        boolean hasImage = newImage != null || (existing.getImagePath() != null && !existing.getImagePath().isEmpty());
        String error = checkFields(teamId, categoryId, name, priceText, stockText, description, hasImage);
        if (error == null && newImage != null) error = checkImage(newImage);
        if (error != null) return error;

        if (merchandiseDAO.getById(existing.getMerchID()) == null) return "This product no longer exists.";
        name = name.trim();
        error = checkDatabase(teamId, categoryId, name, existing.getMerchID());
        if (error != null) return error;

        String oldPath = existing.getImagePath();
        String path = oldPath;
        if (newImage != null) {
            try {
                path = saveImage(newImage);
            } catch (IOException e) {
                return "Could not save the image: " + e.getMessage();
            }
        }
        Merchandise m = new Merchandise(teamId, categoryId, name, new BigDecimal(priceText.trim()),
                Integer.parseInt(stockText.trim()), clean(description), path);
        m.setMerchID(existing.getMerchID());
        try {
            merchandiseDAO.update(m);
        } catch (SQLException e) {
            if (newImage != null) deleteImageQuietly(path);
            throw e;
        }
        if (newImage != null) deleteImageQuietly(oldPath); // old picture is no longer used
        log("Product \"" + name + "\" was updated");
        return null;
    }

    public String delete(Merchandise m) throws SQLException {
        if (merchandiseDAO.getById(m.getMerchID()) == null) return "This product no longer exists.";
        merchandiseDAO.delete(m.getMerchID());
        deleteImageQuietly(m.getImagePath());
        log("Product \"" + m.getName() + "\" was deleted");
        return null;
    }

    // ------------------------------------------------------------------- validation

    /** Checks the form values only (no database). Returns an error message, or null when fine. */
    static String checkFields(int teamId, int categoryId, String name, String priceText, String stockText,
                              String description, boolean hasImage) {
        if (teamId <= 0) return "Please select a team.";
        if (categoryId <= 0) return "Please select a category.";
        if (name == null || name.trim().isEmpty()) return "Product name is required.";
        if (name.trim().length() > 50) return "Product name must be 50 characters or less.";

        if (priceText == null || priceText.trim().isEmpty()) return "Price is required.";
        BigDecimal price;
        try {
            price = new BigDecimal(priceText.trim());
        } catch (NumberFormatException e) {
            return "Price must be a number.";
        }
        if (price.signum() <= 0) return "Price must be greater than 0.";
        if (price.scale() > 2) return "Price can have at most 2 decimal places.";
        if (price.compareTo(new BigDecimal("99999999.99")) > 0) return "Price is too large.";

        if (stockText == null || stockText.trim().isEmpty()) return "Stock is required.";
        int stock;
        try {
            stock = Integer.parseInt(stockText.trim());
        } catch (NumberFormatException e) {
            return "Stock must be a whole number.";
        }
        if (stock < 0) return "Stock cannot be negative.";

        if (description != null && description.trim().length() > 255) return "Description must be 255 characters or less.";
        if (!hasImage) return "Please upload a product image.";
        return null;
    }

    /** Checks the chosen file: PNG or JPG, readable, at most 5 MB. */
    static String checkImage(File file) {
        String lower = file.getName().toLowerCase(Locale.ROOT);
        if (!(lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg"))) {
            return "Image must be a PNG or JPG file.";
        }
        if (!file.isFile() || !file.canRead()) return "The selected image could not be read.";
        if (file.length() > MAX_IMAGE_BYTES) return "Image must be 5 MB or smaller.";
        return null;
    }

    // team and category must exist, and a team cannot have two products with the same name
    private String checkDatabase(int teamId, int categoryId, String name, int excludeId) throws SQLException {
        if (!teamExists(teamId)) return "The selected team no longer exists.";
        if (!categoryDAO.exists(categoryId)) return "The selected category no longer exists.";
        if (merchandiseDAO.nameExists(teamId, name, excludeId)) return "This team already has a product with that name.";
        return null;
    }

    private boolean teamExists(int teamId) throws SQLException {
        SinglyLinkedList teams = teamDAO.getAll("");
        for (int i = 0; i < teams.size(); i++) {
            if (((model.Team) teams.get(i)).getTeamID() == teamId) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------- helpers

    /** Copies the image into merch_images under a random name and returns the relative path. */
    private String saveImage(File source) throws IOException {
        Path folder = Paths.get(IMAGE_FOLDER);
        Files.createDirectories(folder);
        String lower = source.getName().toLowerCase(Locale.ROOT);
        String ext = lower.endsWith(".png") ? ".png" : ".jpg";
        String fileName = UUID.randomUUID() + ext;
        Files.copy(source.toPath(), folder.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
        return IMAGE_FOLDER + "/" + fileName;
    }

    // only deletes files that live inside merch_images (never a path typed by someone)
    private void deleteImageQuietly(String relativePath) {
        if (relativePath == null || !relativePath.startsWith(IMAGE_FOLDER + "/") || relativePath.contains("..")) return;
        try {
            Files.deleteIfExists(Paths.get(relativePath));
        } catch (IOException ignored) {
        }
    }

    private String clean(String s) {
        if (s == null) return null;
        s = s.trim();
        return s.isEmpty() ? null : s;
    }

    // the product is already saved, so a logging problem must not turn it into an error
    private void log(String message) {
        try {
            activityDAO.log(message);
        } catch (SQLException ignored) {
        }
    }

    public static class AuthService {

        public static final int MIN_USERNAME = 3;
        public static final int MAX_USERNAME = 20;
        public static final int MIN_PASSWORD = 6;

        private final UserDAO userDAO = new UserDAO();

        public LoginResult login(String username, String password) throws SQLException {
            User user = userDAO.findByUsername(username.trim());
            if (user == null) {
                return new LoginResult(LoginResult.Status.USER_NOT_FOUND, null);
            }
            if (!user.getPassword().equals(password)) {
                return new LoginResult(LoginResult.Status.WRONG_PASSWORD, null);
            }
            return new LoginResult(LoginResult.Status.SUCCESS, user);
        }

        public boolean usernameExists(String username) throws SQLException {
            return username != null && userDAO.usernameExists(username.trim());
        }


        public String registerFan(String username, String password) throws SQLException {
            if (username == null || username.trim().isEmpty()) return "Enter a username.";
            username = username.trim();

            if (username.length() < MIN_USERNAME || username.length() > MAX_USERNAME) {
                return "Username must be " + MIN_USERNAME + "-" + MAX_USERNAME + " characters.";
            }
            if (!username.matches("[A-Za-z0-9_]+")) {
                return "Username can only use letters, numbers and _.";
            }
            if (password == null || password.length() < MIN_PASSWORD) {
                return "Password must be at least " + MIN_PASSWORD + " characters.";
            }
            if (userDAO.usernameExists(username)) {
                return "That username is already taken.";
            }

            try {
                userDAO.createFan(username, password);
            } catch (SQLIntegrityConstraintViolationException dup) {
                return "That username is already taken.";
            }
            return null;
        }
    }
}
