package main;

import gui.admin.AdminDashboardFrame;
import gui.LoginFrame;
import gui.fan.AccountCreatedFrame;
import gui.fan.merch.FanDashboardFrame;
import protocol.TokenService;
import model.Admin;
import model.Fan;
import model.User;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::showLogin);
    }

    private static void showLogin() {
        new LoginFrame(Main::routeByRole, Main::showAccountCreated).setVisible(true);
    }


    private static void routeByRole(User user) {
        if (user instanceof Admin) {
            openAdminUI((Admin) user);
        } else if (user instanceof Fan) {
            openFanUI((Fan) user);
        }
    }


    private static void openAdminUI(Admin admin) {
        new AdminDashboardFrame(admin, Main::showLogin).setVisible(true);
    }


    /** New fan: "Account created" screen first, then the dashboard (with the login reward). */
    private static void showAccountCreated(User user) {
        new AccountCreatedFrame(() -> routeByRole(user)).setVisible(true);
    }

    /** Every fan login: +5 tokens, dashboard opens, then the "+5 Tokens" overlay shows on top of it. */
    private static void openFanUI(Fan fan) {
        int reward = 0;
        try {
            reward = new TokenService().grantLoginReward(fan);
        } catch (java.sql.SQLException ex) {
            JOptionPane.showMessageDialog(null, "Could not add the login tokens: " + ex.getMessage(),
                    "Database error", JOptionPane.ERROR_MESSAGE);
        }
        FanDashboardFrame frame = new FanDashboardFrame(fan, Main::showLogin);
        frame.setVisible(true);
        if (reward > 0) frame.showTokenReward(reward);
    }
}