import Analytics.AnalyticsMenu;
import CategoryManagement.CategoryMenu;
import Database.DBConnection;
import Database.SchemaInitializer;
import InventoryManagement.InventoryMenu;
import InventoryManagement.InventoryService;
import ProductManagement.ProductMenu;
import PurchaseManagement.PurchaseMenu;
import SalesManagement.SaleMenu;
import SupplierManagement.SupplierMenu;
import UI.ConsoleUtils;
import UserManagement.User;
import UserManagement.UserMenu;
import UserManagement.UserService;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        try (Scanner sc = new Scanner(System.in)) {
            if (!ensureDatabaseConnection(sc)) {
                return;
            }

            UserService userService = new UserService();

            try {
                if (!userService.hasAnyUsers()) {
                    bootstrapFirstAdmin(sc, userService);
                }

                while (true) {
                    Optional<User> currentUser = promptAuthentication(sc, userService);

                    if (currentUser.isEmpty()) {
                        System.out.println("Exiting SmartShelf. Goodbye!");
                        return;
                    }

                    boolean continueApplication = runMainMenu(sc, currentUser.get());

                    if (!continueApplication) {
                        System.out.println("Exiting SmartShelf. Goodbye!");
                        return;
                    }
                }
            } catch (SQLException e) {
                System.err.println("Database error: " + e.getMessage());
            }
        }
    }

    private static boolean ensureDatabaseConnection(Scanner sc) {
        while (true) {
            try (Connection con = DBConnection.getConnection()) {
                SchemaInitializer.ensureSchema(con);
                System.out.println("Connected to SmartShelf database: " + con.getCatalog());
                return true;
            } catch (SQLException e) {
                if ("28000".equals(e.getSQLState())) {
                    System.out.println("MySQL authentication failed: " + e.getMessage());
                    System.out.print("Enter MySQL Username (default root, or 'exit' to quit): ");
                    String userInput = sc.nextLine().trim();

                    if (userInput.equalsIgnoreCase("exit")) {
                        return false;
                    }

                    System.out.print("Enter MySQL Password (press Enter for blank): ");
                    String passwordInput = sc.nextLine();

                    DBConnection.setRuntimeCredentials(
                            userInput.isEmpty() ? "root" : userInput,
                            passwordInput
                    );
                    continue;
                }

                System.err.println("Could not connect to SmartShelf MySQL database: " + e.getMessage());
                System.err.println("Verify MySQL is running, the 'smartshelf' database exists, and your database settings are correct.");
                return false;
            }
        }
    }

    private static void bootstrapFirstAdmin(Scanner sc, UserService userService) throws SQLException {
        System.out.println("\n========== FIRST-TIME SETUP ==========");
        System.out.println("No users exist in the database. Create the initial ADMIN account.");

        while (true) {
            try {
                String username = ConsoleUtils.readNonEmpty(sc, "New Admin Username: ");
                String password = ConsoleUtils.readNonEmpty(sc, "New Admin Password (min 8 chars): ");
                String confirmPassword = ConsoleUtils.readNonEmpty(sc, "Confirm Admin Password: ");

                userService.signUp(username, password, confirmPassword, "ADMIN");

                System.out.println("Admin account '" + username.trim() + "' created. Please log in.");
                return;
            } catch (IllegalArgumentException e) {
                System.out.println("Setup Error: " + e.getMessage());
            }
        }
    }

    private static Optional<User> promptAuthentication(Scanner sc, UserService userService)
            throws SQLException {
        while (true) {
            System.out.println("\n========== SMARTSHELF AUTHENTICATION ==========");
            System.out.println("1. Login");
            System.out.println("2. Sign Up");
            System.out.println("0. Exit");

            int choice = ConsoleUtils.readInt(sc, "Enter your choice: ");

            switch (choice) {
                case 1 -> {
                    Optional<User> user = promptLogin(sc, userService);
                    if (user.isPresent()) {
                        return user;
                    }
                }
                case 2 -> promptSignUp(sc, userService);
                case 0 -> {
                    return Optional.empty();
                }
                default -> System.out.println("Invalid choice. Please select 1, 2, or 0.");
            }
        }
    }

    private static void promptSignUp(Scanner sc, UserService userService) {
        System.out.println("\n========== SMARTSHELF SIGN UP ==========");
        System.out.println("Enter 'back' as username to cancel and return.");

        while (true) {
            try {
                String username = ConsoleUtils.readNonEmpty(sc, "New Username (max 50 chars): ");

                if (username.equalsIgnoreCase("back")) {
                    System.out.println("Sign up cancelled.");
                    return;
                }

                String password = ConsoleUtils.readNonEmpty(sc, "New Password (min 8 chars): ");
                String confirmPassword = ConsoleUtils.readNonEmpty(sc, "Confirm Password: ");

                System.out.print("Enter Role (STAFF / ADMIN, default STAFF): ");
                String role = sc.nextLine().trim();
                String resolvedRole = role.isEmpty() ? "STAFF" : role.toUpperCase();

                userService.signUp(username, password, confirmPassword, resolvedRole);

                System.out.println("Account '" + username.trim() + "' (" + resolvedRole
                        + ") created successfully! You can now log in.");
                return;
            } catch (IllegalArgumentException e) {
                System.out.println("Sign Up Error: " + e.getMessage());
            } catch (SQLException e) {
                System.out.println("Sign Up failed due to database error: " + e.getMessage());
                return;
            }
        }
    }

    private static Optional<User> promptLogin(Scanner sc, UserService userService)
            throws SQLException {
        System.out.println("\n========== SMARTSHELF LOGIN ==========");

        while (true) {
            System.out.print("Username (or 'back' to return, 'exit' to quit): ");
            String username = sc.nextLine().trim();

            if (username.equalsIgnoreCase("back")) {
                return Optional.empty();
            }

            if (username.equalsIgnoreCase("exit")) {
                return Optional.empty();
            }

            System.out.print("Password: ");
            String password = sc.nextLine();

            Optional<User> user = userService.login(username, password);

            if (user.isPresent()) {
                System.out.println("\nWelcome, " + user.get().getUsername()
                        + " (" + user.get().getRole() + ")");
                return user;
            }

            System.out.println("Invalid credentials or inactive account. Try again.");
        }
    }

    private static boolean runMainMenu(Scanner sc, User user) {
        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.getRole());
        printLowStockBanner();

        while (true) {
            System.out.println("\n========== SMARTSHELF BACKEND MENU ==========");
            System.out.println("User: " + user.getUsername() + " | Role: " + user.getRole());
            System.out.println("1. Category Management");
            System.out.println("2. Product Management");
            System.out.println("3. Supplier Management");
            System.out.println("4. Purchase Management");
            System.out.println("5. Sales Management");
            System.out.println("6. Inventory, Batches & Notifications");
            System.out.println("7. Analytics & Dashboard");

            if (isAdmin) {
                System.out.println("8. User Management (Admin)");
            }

            System.out.println("9. Logout");
            System.out.println("0. Exit");

            int choice = ConsoleUtils.readInt(sc, "Enter your choice: ");

            switch (choice) {
                case 1 -> CategoryMenu.run(sc);
                case 2 -> ProductMenu.run(sc, user.getRole());
                case 3 -> SupplierMenu.run(sc);
                case 4 -> PurchaseMenu.run(sc);
                case 5 -> SaleMenu.run(sc);
                case 6 -> InventoryMenu.run(sc);
                case 7 -> AnalyticsMenu.run(sc);
                case 8 -> {
                    if (isAdmin) {
                        UserMenu.run(sc);
                    } else {
                        System.out.println("Access denied. ADMIN role required.");
                    }
                }
                case 9 -> {
                    System.out.println("Logging out...");
                    return true;
                }
                case 0 -> {
                    return false;
                }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private static void printLowStockBanner() {
        try (Connection con = DBConnection.getConnection()) {
            Map<String, Integer> summary = new InventoryService().getLowStockSummary(con);

            int totalLow = summary.getOrDefault("totalLowStock", 0);

            if (totalLow > 0) {
                int outOfStock = summary.getOrDefault("outOfStock", 0);
                int critical = summary.getOrDefault("criticalStock", 0);

                System.out.printf(
                        "%n[LOW STOCK ALERT] %d product(s) at or below min stock "
                                + "(Out of Stock: %d, Critical: %d). Check option 6.%n",
                        totalLow, outOfStock, critical
                );
            }
        } catch (SQLException e) {
            System.err.println("Could not load low-stock alert: " + e.getMessage());
        }
    }
}
