package UserManagement;

import UI.ConsoleUtils;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

/**
 * Terminal menu for administrator user management.
 */
public class UserMenu {

    private static final UserService service = new UserService();

    public static void run(Scanner sc) {
        int choice;
        do {
            System.out.println("\n========== USER MANAGEMENT ==========");
            System.out.println("1. Create User");
            System.out.println("2. View All Users");
            System.out.println("3. Activate / Deactivate User");
            System.out.println("4. Back");
            choice = ConsoleUtils.readInt(sc, "Enter your choice: ");

            try {
                switch (choice) {
                    case 1 -> createUser(sc);
                    case 2 -> viewUsers();
                    case 3 -> toggleUserStatus(sc);
                    case 4 -> System.out.println("Returning to main menu...");
                    default -> System.out.println("Invalid choice.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Validation Error: " + e.getMessage());
            } catch (SQLException e) {
                System.out.println("User operation failed: " + e.getMessage());
            }
        } while (choice != 4);
    }

    private static void createUser(Scanner sc) throws SQLException {
        String username = ConsoleUtils.readNonEmpty(sc, "Enter Username: ");
        String password = ConsoleUtils.readNonEmpty(sc, "Enter Password (min 8 chars): ");
        System.out.print("Enter Role (ADMIN / STAFF, default STAFF): ");
        String role = sc.nextLine().trim();
        service.createUser(username, password, role.isEmpty() ? "STAFF" : role);
        System.out.println("User created successfully!");
    }

    private static void viewUsers() throws SQLException {
        List<User> users = service.listUsers();
        System.out.println("\n========== USERS ==========");
        if (users.isEmpty()) {
            System.out.println("No users found.");
            return;
        }
        for (User u : users) {
            System.out.printf("ID: %d | Username: %s | Role: %s | Active: %s%n",
                    u.getUserId(), u.getUsername(), u.getRole(), u.isActive());
        }
    }

    private static void toggleUserStatus(Scanner sc) throws SQLException {
        int userId = ConsoleUtils.readPositiveInt(sc, "Enter User ID: ");
        boolean active = ConsoleUtils.confirm(sc, "Set status to ACTIVE? (Y = Active / N = Inactive): ");
        if (service.setUserStatus(userId, active)) {
            System.out.println("User status updated.");
        } else {
            System.out.println("User not found.");
        }
    }
}
