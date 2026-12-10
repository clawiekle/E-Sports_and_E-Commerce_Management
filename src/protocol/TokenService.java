package protocol;

import database.UserDAO;
import model.Fan;

import java.sql.SQLException;

/** Token rules for fans (login reward, later: support / merch spending). */
public class TokenService {

    public static final int LOGIN_REWARD = 5;

    private final UserDAO userDAO = new UserDAO();

    /** Gives the fan the login reward, refreshes the Fan object and returns the amount given. */
    public int grantLoginReward(Fan fan) throws SQLException {
        userDAO.addTokens(fan.getUserId(), LOGIN_REWARD);
        fan.setTokens(userDAO.getTokens(fan.getUserId()));
        new database.ActivityDAO().logUserQuietly(fan, database.ActivityDAO.TOKENS, "earned +" + LOGIN_REWARD + " login tokens");
        return LOGIN_REWARD;
    }
}