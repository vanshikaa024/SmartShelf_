package InventoryManagement;

<<<<<<< HEAD
import BatchManagement.BatchMenu;
=======
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
import Database.DBConnection;
import NotificationManagement.Notification;
import NotificationManagement.NotificationDAO;
import UI.ConsoleUtils;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
<<<<<<< HEAD
 * Terminal menu for inventory alerts, batch inspection, stock movement audit logs, and notifications.
=======
 * Terminal menu for inventory alerts, stock movement audit logs, and notifications.
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
 */
public class InventoryMenu {

    private static final InventoryService inventoryService = new InventoryService();
    private static final StockMovementDAO movementDAO = new StockMovementDAO();
    private static final NotificationDAO notificationDAO = new NotificationDAO();

    public static void run(Scanner sc) {
        int choice;
        do {
<<<<<<< HEAD
            System.out.println("\n========== INVENTORY, BATCHES & NOTIFICATIONS ==========");
            System.out.println("1. View Low Stock Alerts");
            System.out.println("2. View Expired Batches");
            System.out.println("3. View Near-Expiry Batches");
=======
            System.out.println("\n========== INVENTORY & NOTIFICATIONS ==========");
            System.out.println("1. View Low Stock Products");
            System.out.println("2. View Expired Products");
            System.out.println("3. View Near-Expiry Products");
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
            System.out.println("4. View Damaged Products");
            System.out.println("5. View Stock History by Product ID");
            System.out.println("6. Generate & View Unread Notifications");
            System.out.println("7. Mark Notification as Read");
<<<<<<< HEAD
            System.out.println("8. Update Product Minimum Stock Threshold");
            System.out.println("9. Batch Management (View / Expiry / Damage Write-off)");
            System.out.println("10. Back");
            choice = ConsoleUtils.readInt(sc, "Enter your choice: ");

            if (choice == 9) {
                BatchMenu.run(sc);
                continue;
            }
            if (choice == 10) {
                System.out.println("Returning to main menu...");
                break;
            }

            try (Connection con = DBConnection.getConnection()) {
                switch (choice) {
                    case 1 -> showLowStockAlerts(con);
                    case 2 -> printProductAlerts("EXPIRED BATCHES", inventoryService.getExpiredProducts(con));
                    case 3 -> {
                        int days = ConsoleUtils.readNonNegativeInt(sc, "Enter warning window (days): ");
                        printProductAlerts("NEAR-EXPIRY BATCHES (" + days + " days)",
=======
            System.out.println("8. Back");
            choice = ConsoleUtils.readInt(sc, "Enter your choice: ");

            try (Connection con = DBConnection.getConnection()) {
                switch (choice) {
                    case 1 -> printProductAlerts("LOW STOCK PRODUCTS", inventoryService.getLowStockProducts(con));
                    case 2 -> printProductAlerts("EXPIRED PRODUCTS", inventoryService.getExpiredProducts(con));
                    case 3 -> {
                        int days = ConsoleUtils.readNonNegativeInt(sc, "Enter warning window (days): ");
                        printProductAlerts("NEAR-EXPIRY PRODUCTS (" + days + " days)",
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
                                inventoryService.getNearExpiryProducts(con, days));
                    }
                    case 4 -> printProductAlerts("DAMAGED PRODUCTS", inventoryService.getDamagedProducts(con));
                    case 5 -> viewStockHistory(sc, con);
                    case 6 -> generateAndShowNotifications(sc, con);
                    case 7 -> markNotificationRead(sc, con);
<<<<<<< HEAD
                    case 8 -> updateMinStockThreshold(sc, con);
=======
                    case 8 -> System.out.println("Returning to main menu...");
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
                    default -> System.out.println("Invalid choice.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Validation Error: " + e.getMessage());
            } catch (SQLException e) {
                System.out.println("Inventory operation failed: " + e.getMessage());
            }
<<<<<<< HEAD
        } while (choice != 10);
    }

    private static void showLowStockAlerts(Connection con) throws SQLException {
        List<Map<String, Object>> alerts = inventoryService.getLowStockProducts(con);
        Map<String, Integer> summary = inventoryService.getLowStockSummary(con);

        notificationDAO.resolveStaleLowStockNotifications(con);
        for (Map<String, Object> p : alerts) {
            notificationDAO.upsertUnread(
                    con,
                    (Integer) p.get("product_id"),
                    "LOW_STOCK",
                    InventoryService.buildLowStockMessage(
                            String.valueOf(p.get("product_name")),
                            (Integer) p.get("stock"),
                            (Integer) p.get("min_stock")
                    )
            );
        }

        System.out.println("\n========== LOW STOCK ALERTS ==========");
        if (alerts.isEmpty()) {
            System.out.println("All active products are above minimum sellable stock levels.");
            return;
        }
        System.out.printf("Total Alerts: %d | Out of Stock: %d | Critical: %d | Low: %d%n",
                summary.getOrDefault("totalLowStock", alerts.size()),
                summary.getOrDefault("outOfStock", 0),
                summary.getOrDefault("criticalStock", 0),
                summary.getOrDefault("lowStock", 0));
        System.out.println("---------------------------------------------------------------------");
        for (Map<String, Object> p : alerts) {
            System.out.printf("[%s] ID: %s | %s (%s) | Sellable: %s (Physical: %s) / Min: %s | Deficit: %s | Suggested Reorder: %s (Est. Cost: %s)%n",
                    p.get("alert_level"),
                    p.get("product_id"),
                    p.get("product_name"),
                    p.get("category_name"),
                    p.get("stock"),
                    p.get("physical_stock"),
                    p.get("min_stock"),
                    p.get("deficit"),
                    p.get("suggested_reorder"),
                    p.get("restock_cost"));
        }
    }

    private static void updateMinStockThreshold(Scanner sc, Connection con) throws SQLException {
        int productId = ConsoleUtils.readPositiveInt(sc, "Enter Product ID: ");
        int minStock = ConsoleUtils.readNonNegativeInt(sc, "Enter New Minimum Stock Threshold: ");
        if (inventoryService.updateMinStock(con, productId, minStock)) {
            System.out.println("Minimum stock threshold updated and low-stock alert synced.");
        } else {
            System.out.println("Product not found.");
        }
=======
        } while (choice != 8);
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
    }

    private static void printProductAlerts(String title, List<Map<String, Object>> products) {
        System.out.println("\n========== " + title + " ==========");
        if (products.isEmpty()) {
            System.out.println("None.");
            return;
        }
        for (Map<String, Object> p : products) {
<<<<<<< HEAD
            Object batchId = p.get("batch_id");
            if (batchId != null) {
                System.out.printf("Product #%s (%s) | Batch #%s (%s) | Qty: %s | Expiry: %s | Condition: %s%n",
                        p.get("product_id"), p.get("product_name"),
                        batchId, p.get("batch_number"),
                        p.get("stock"), p.get("expiry_date"), p.get("product_condition"));
            } else {
                System.out.printf("ID: %s | %s | Stock: %s (Min: %s) | Expiry: %s | Condition: %s%n",
                        p.get("product_id"), p.get("product_name"), p.get("stock"),
                        p.get("min_stock"), p.get("expiry_date"), p.get("product_condition"));
            }
=======
            System.out.printf("ID: %s | %s | Stock: %s (Min: %s) | Expiry: %s | Condition: %s%n",
                    p.get("product_id"), p.get("product_name"), p.get("stock"),
                    p.get("min_stock"), p.get("expiry_date"), p.get("product_condition"));
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
        }
    }

    private static void viewStockHistory(Scanner sc, Connection con) throws SQLException {
        int productId = ConsoleUtils.readPositiveInt(sc, "Enter Product ID: ");
        List<StockMovement> movements = movementDAO.findByProductId(con, productId);
        System.out.println("\n========== STOCK HISTORY FOR PRODUCT #" + productId + " ==========");
        if (movements.isEmpty()) {
            System.out.println("No stock movements recorded.");
            return;
        }
        for (StockMovement m : movements) {
<<<<<<< HEAD
            System.out.printf("%s | Type: %-10s | Batch: %s | Qty: %d | %d -> %d | Purchase: %s | Sale: %s | %s%n",
                    m.getCreatedAt(),
                    m.getTransactionType(),
                    m.getBatchId() == null ? "-" : "#" + m.getBatchId(),
                    m.getQuantity(),
                    m.getPreviousStock(),
                    m.getUpdatedStock(),
                    m.getPurchaseId(),
                    m.getSaleId(),
                    m.getRemarks());
=======
            System.out.printf("%s | Type: %-10s | Qty: %d | %d -> %d | Purchase: %s | Sale: %s | %s%n",
                    m.getCreatedAt(), m.getTransactionType(), m.getQuantity(),
                    m.getPreviousStock(), m.getUpdatedStock(),
                    m.getPurchaseId(), m.getSaleId(), m.getRemarks());
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
        }
    }

    private static void generateAndShowNotifications(Scanner sc, Connection con) throws SQLException {
        int warningDays = ConsoleUtils.readNonNegativeInt(sc, "Enter expiry warning days (e.g. 30): ");
        inventoryService.generateNotifications(con, warningDays);
        List<Notification> unread = notificationDAO.findUnread(con);
        System.out.println("\n========== UNREAD NOTIFICATIONS ==========");
        if (unread.isEmpty()) {
            System.out.println("No unread notifications.");
            return;
        }
        for (Notification n : unread) {
            System.out.printf("Notification #%d | [%s] Product #%s | %s | %s%n",
                    n.getNotificationId(), n.getNotificationType(), n.getProductId(),
                    n.getMessage(), n.getCreatedAt());
        }
    }

    private static void markNotificationRead(Scanner sc, Connection con) throws SQLException {
        int id = ConsoleUtils.readPositiveInt(sc, "Enter Notification ID to mark as read: ");
        if (notificationDAO.markAsRead(con, id)) {
            System.out.println("Notification marked as read.");
        } else {
            System.out.println("Notification not found.");
        }
    }
}
