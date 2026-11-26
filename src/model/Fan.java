package model;

public class Fan extends User {

    private int tokens;

    public Fan(int userId, String username, String password) {
        this(userId, username, password, 0);
    }

    public Fan(int userId, String username, String password, int tokens) {
        super(userId, username, password, "FAN");
        this.tokens = tokens;
    }

    public int getTokens() { return tokens; }
    public void setTokens(int tokens) { this.tokens = tokens; }
}
