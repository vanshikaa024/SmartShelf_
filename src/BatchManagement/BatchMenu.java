package BatchManagement;

import UI.ConsoleUtils;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

public class BatchMenu {
    private static final BatchService service = new BatchService();

    public static void run(Scanner sc) {
        int choice;
        do {
            System.out.println("\n========== BATCH MANAGEMENT ==========");
            System.out.println("1. View Batches of a Product");
            System.out.println("2. View Expired / Near-Expiry Batches");
            System.out.println("3. View All Remaining Batches");
            System.out.println("4. Write Off Damaged Batch Quantity");
            System.out.println("5. Back");
            System.out.println("Note: To create a new batch, use Purchase Management > Create Purchase.");
            System.out.println("      The same product can have multiple batches with different costs and expiry dates.");
            choice = ConsoleUtils.readInt(sc, "Enter choice: ");
            try {
                switch (choice) {
                    case 1 -> show(service.forProduct(ConsoleUtils.readPositiveInt(sc, "Product ID: ")));
                    case 2 -> show(service.expiringWithin(
                            ConsoleUtils.readNonNegativeInt(sc, "Show expired and batches expiring within how many days? ")));
                    case 3 -> show(service.allActiveOrRemaining());
                    case 4 -> writeOffDamaged(sc);
                    case 5 -> System.out.println("Returning...");
                    default -> System.out.println("Invalid choice.");
                }
            } catch (SQLException | IllegalArgumentException e) {
                System.out.println("Batch operation failed: " + e.getMessage());
            }
        } while (choice != 5);
    }

    private static void writeOffDamaged(Scanner sc) throws SQLException {
        int batchId = ConsoleUtils.readPositiveInt(sc, "Enter Batch ID: ");
        int qty = ConsoleUtils.readPositiveInt(sc, "Enter Damaged Quantity to Write Off: ");
        System.out.print("Enter Remarks (optional): ");
        String remarks = sc.nextLine().trim();
        if (ConsoleUtils.confirm(sc, "Confirm damaged batch write-off (Y/N): ")) {
            if (service.writeOffDamaged(batchId, qty, remarks)) {
                System.out.println("Damaged quantity written off and stock updated.");
            } else {
                System.out.println("Batch not found.");
            }
        } else {
            System.out.println("Write-off cancelled.");
        }
    }

    private static void show(List<Batch> batches) {
        if (batches.isEmpty()) {
            System.out.println("No batches found.");
            return;
        }
        System.out.println("S.NO | BATCH ID | PRODUCT | PRODUCT ID | BATCH NO. | PURCHASED | COST | RECEIVED | REMAINING | EXPIRY | STATUS");
        int serial = 1;
        for (Batch b : batches) {
            System.out.printf("%d | %d | %s | #%d | %s | %s | %s | %d | %d | %s | %s%n",
                    serial++,
                    b.getBatchId(),
                    b.getProductName(),
                    b.getProductId(),
                    b.getBatchNumber() == null ? "N/A" : b.getBatchNumber(),
                    b.getPurchaseDate() == null ? "N/A" : b.getPurchaseDate(),
                    b.getPurchasePrice(),
                    b.getOriginalQuantity(),
                    b.getRemainingQuantity(),
                    b.getExpiryDate() == null ? "N/A" : b.getExpiryDate(),
                    b.getBatchStatus());
        }
    }
}
