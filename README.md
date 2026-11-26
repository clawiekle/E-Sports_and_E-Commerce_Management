# E-Sports and E-Commerce Management System

A Java Swing desktop application for running e-sports tournaments and selling team merchandise. It has two portals, one for **Admins** and one for **Fans**, backed by a MySQL database.

## Features

### Admin Portal
- **Dashboard**: summary of teams, tournaments, matches, merchandise and recent activity
- **Tournament Management**: create, view and edit tournaments, with a single-elimination bracket diagram
- **Team Management** and **Match Management**: section placeholders for upcoming work
- **Merchandise Management**: add, edit and manage products, categories and teams' merchandise
- **Reports**: placeholder section

### Fan Portal
- **Dashboard**: fan profile and token balance
- **Merchandise**: browse by team and product, product details, cart, checkout and receipt
- **Token rewards**: fans earn tokens on login, shown in a "+N Tokens" popup
- **Tournaments / My Activity**: placeholder sections

### Login
- Role-based login: admins go to the Admin Portal, fans go to the Fan Portal
- Fans can register an account from the login screen

## Tech Stack
- Java (Swing GUI)
- MySQL with JDBC (MySQL Connector/J)
- Custom data structures in `src/dsa` (singly linked list, bracket tree)

## Project Structure

```
src/
├── main/       Main.java: entry point and role-based routing
├── model/      Entities: User, Admin, Fan, Team, Tournament, Match, Game, Standing
│   └── merch/  Merchandise, Category, Cart, CartItem, Order, OrderItem
├── dao/        Database access (JDBC): UserDAO, TeamDAO, TournamentDAO, MatchDAO, ...
│   └── merchandise/   Merchandise, category, order and dashboard queries
├── service/    Business logic: AuthService, TokenService, TournamentService, BracketService
│   └── merch/  Merchandise, order and dashboard services
├── dsa/        BracketTree, MatchNode, SinglyLinkedList
├── gui/        LoginFrame, Theme, Sidebar, BracketDiagram
│   ├── admin/      AdminDashboardFrame, DashboardPanel
│   ├── tournament/ Tournament list, form and view panels
│   ├── merch/      Shared merchandise components and admin panels (gui/merch/panel)
│   └── fan/        Fan dashboard, token overlay and fan merchandise screens (gui/fan/merch)
└── image/      logo.png, login_bg.png
```

The app follows a layered design: **GUI → Service → DAO → Database**.

## Requirements
- JDK 11 or newer
- MySQL Server (the app expects it on `localhost:3306`)
- MySQL Connector/J (JDBC driver) added to the project's libraries
- An IDE such as IntelliJ IDEA or VS Code (the project includes `.idea` and `.vscode` settings)

## Setup

1. **Create the database**
   ```sql
   CREATE DATABASE esports_db;
   ```
2. **Create the tables** that the DAOs use:
   `user_table`, `team_table`, `tournament_table`, `tournament_teams_table`, `match_table`, `games_table`, `categories_table`, `merchandise_table`, `orders_table`, `order_items_table`, `activity_log`
3. **Configure the connection** in `src/dao/DatabaseConnection.java`:
   ```java
   private static final String URL = "jdbc:mysql://localhost:3306/esports_db";
   private static final String USER = "root";
   private static final String PASSWORD = "";
   ```
4. **Add the MySQL Connector/J jar** to the project libraries.
5. **Add at least one admin account** to `user_table`. Fans can register from the login screen.

## Running
Run `main.Main` from your IDE. The login screen opens first.

- **Admin login** opens the Admin Portal.
- **Fan login** opens the Fan Portal on its dashboard.

## Notes
- Passwords are currently compared as plain text. Hash them before any real deployment.
- Git may warn that "LF will be replaced by CRLF" on Windows. This is harmless and does not affect the app.

## Status
Work in progress. Team Management, Match Management, Reports, and the fan Tournaments and My Activity sections are still placeholders.
