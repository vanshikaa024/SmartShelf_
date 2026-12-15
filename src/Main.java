import Analytics.AnalyticsMenu;
import CategoryManagement.CategoryMenu;
import Database.DBConnection;
<<<<<<< HEAD
import Database.SchemaInitializer;
import InventoryManagement.InventoryMenu;
import InventoryManagement.InventoryService;
=======
import InventoryManagement.InventoryMenu;
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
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
<<<<<<< HEAD
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;


public class Main {

    public static void main(String[] args) {
        UserService userService = new UserService();

        try (Scanner sc = new Scanner(System.in)) {
            if (!ensureDatabaseConnection(sc)) {
                return;
            }

=======
import java.util.Optional;
import java.util.Scanner;

/**
 * Entry point for the SmartShelf terminal-based Java backend application.
 */
public class Main {

    public static void main(String[] args) {
        try (Connection con = DBConnection.getConnection()) {
            System.out.println("Connected to SmartShelf database: " + con.getCatalog());
        } catch (SQLException e) {
            System.err.println("Could not connect to SmartShelf MySQL database: " + e.getMessage());
            System.err.println("Verify MySQL is running and SMARTSHELF_DB_URL / USER / PASSWORD settings are valid.");
            return;
        }

        UserService userService = new UserService();

        try (Scanner sc = new Scanner(System.in)) {
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
            if (!userService.hasAnyUsers()) {
                bootstrapFirstAdmin(sc, userService);
            }

            while (true) {
<<<<<<< HEAD
                Optional<User> currentUser = promptAuthentication(sc, userService);
=======
                Optional<User> currentUser = promptLogin(sc, userService);
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
                if (currentUser.isEmpty()) {
                    System.out.println("Exiting SmartShelf. Goodbye!");
                    return;
                }
                boolean logout = runMainMenu(sc, currentUser.get());
                if (!logout) {
                    System.out.println("Exiting SmartShelf. Goodbye!");
                    return;
                }
            }
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
        }
    }

<<<<<<< HEAD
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
                    DBConnection.setRuntimeCredentials(userInput.isEmpty() ? "root" : userInput, passwordInput);
                    continue;
                }
                System.err.println("Could not connect to SmartShelf MySQL database: " + e.getMessage());
                System.err.println("Verify MySQL is running, database 'smartshelf' exists (run src/Database/Smartshelf.sql), and SMARTSHELF_DB_URL / USER / PASSWORD settings are valid.");
                return false;
            }
        }
    }

    private static void bootstrapFirstAdmin(Scanner sc, UserService userService) {
=======
    private static void bootstrapFirstAdmin(Scanner sc, UserService userService) throws SQLException {
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
        System.out.println("\n========== FIRST-TIME SETUP ==========");
        System.out.println("No users exist in the database. Create the initial ADMIN account.");
        while (true) {
            try {
                String username = ConsoleUtils.readNonEmpty(sc, "New Admin Username: ");
                String password = ConsoleUtils.readNonEmpty(sc, "New Admin Password (min 8 chars): ");
<<<<<<< HEAD
                String confirmPassword = ConsoleUtils.readNonEmpty(sc, "Confirm Admin Password: ");
                userService.signUp(username, password, confirmPassword, "ADMIN");
                System.out.println("Admin account '" + username.trim() + "' created. Please log in.");
                return;
            } catch (IllegalArgumentException e) {
                System.out.println("Setup Error: " + e.getMessage());
            } catch (SQLException e) {
                System.out.println("Setup Database Error: " + e.getMessage());
            }
        }
    }

    private static Optional<User> promptAuthentication(Scanner sc, UserService userService) throws SQLException {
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
                System.out.println("Account '" + username.trim() + "' (" + resolvedRole + ") created successfully! You can now log in.");
                return;
            } catch (IllegalArgumentException e) {
                System.out.println("Sign Up Error: " + e.getMessage());
            } catch (SQLException e) {
                System.out.println("Sign Up failed due to database error: " + e.getMessage());
=======
                userService.createUser(username, password, "ADMIN");
                System.out.println("Admin account '" + username + "' created. Please log in.");
                return;
            } catch (IllegalArgumentException e) {
                System.out.println("Setup Error: " + e.getMessage());
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
            }
        }
    }

    private static Optional<User> promptLogin(Scanner sc, UserService userService) throws SQLException {
        System.out.println("\n========== SMARTSHELF LOGIN ==========");
        while (true) {
<<<<<<< HEAD
            System.out.print("Username (or 'back' to return, 'exit' to quit): ");
            String username = sc.nextLine().trim();
            if (username.equalsIgnoreCase("back")) {
                return Optional.empty();
            }
            if (username.equalsIgnoreCase("exit")) {
                System.out.println("Exiting SmartShelf. Goodbye!");
                System.exit(0);
=======
            System.out.print("Username (or 'exit' to quit): ");
            String username = sc.nextLine().trim();
            if (username.equalsIgnoreCase("exit")) {
                return Optional.empty();
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
            }
            System.out.print("Password: ");
            String password = sc.nextLine();
            Optional<User> user = userService.login(username, password);
            if (user.isPresent()) {
                System.out.println("\nWelcome, " + user.get().getUsername() + " (" + user.get().getRole() + ")");
                return user;
            }
            System.out.println("Invalid credentials or inactive account. Try again.");
        }
    }

    private static boolean runMainMenu(Scanner sc, User user) {
        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.getRole());
<<<<<<< HEAD
        printLowStockBanner();
=======
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
        int choice;
        do {
            System.out.println("\n========== SMARTSHELF BACKEND MENU ==========");
            System.out.println("User: " + user.getUsername() + " | Role: " + user.getRole());
            System.out.println("1. Category Management");
            System.out.println("2. Product Management");
            System.out.println("3. Supplier Management");
            System.out.println("4. Purchase Management");
            System.out.println("5. Sales Management");
<<<<<<< HEAD
            System.out.println("6. Inventory, Batches & Notifications");
=======
            System.out.println("6. Inventory & Notifications");
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
            System.out.println("7. Analytics & Dashboard");
            if (isAdmin) {
                System.out.println("8. User Management (Admin)");
            }
            System.out.println("9. Logout");
            System.out.println("0. Exit");

            choice = ConsoleUtils.readInt(sc, "Enter your choice: ");
            switch (choice) {
                case 1 -> CategoryMenu.run(sc);
<<<<<<< HEAD
                case 2 -> ProductMenu.run(sc, user.getRole());
=======
                case 2 -> ProductMenu.run(sc);
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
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
        } while (true);
    }
<<<<<<< HEAD

    private static void printLowStockBanner() {
        try (Connection con = DBConnection.getConnection()) {
            Map<String, Integer> summary = new InventoryService().getLowStockSummary(con);
            int totalLow = summary.getOrDefault("totalLowStock", 0);
            if (totalLow > 0) {
                int outOfStock = summary.getOrDefault("outOfStock", 0);
                int critical = summary.getOrDefault("criticalStock", 0);
                System.out.printf("%n[LOW STOCK ALERT] %d product(s) at or below min stock (Out of Stock: %d, Critical: %d). Check option 6 -> 1.%n",
                        totalLow, outOfStock, critical);
            }
        } catch (SQLException e) {
            // Non-fatal: keep main menu accessible even if alert banner query fails
        }
    }
=======
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
}
