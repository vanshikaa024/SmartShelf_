package PurchaseManagement;

import Database.DBConnection;
<<<<<<< HEAD
import Database.SchemaInitializer;
import SupplierManagement.Supplier;
import SupplierManagement.SupplierService;
=======
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
import UI.ConsoleUtils;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

<<<<<<< HEAD
=======
/**
 * Terminal menu for recording and viewing stock purchases.
 */
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
public class PurchaseMenu {

    private static final PurchaseService service = new PurchaseService();
    private static final PurchaseDAO dao = new PurchaseDAO();
<<<<<<< HEAD
    private static final SupplierService supplierService = new SupplierService();

    public static void main(String[] args) {
        try (Connection con = DBConnection.getConnection()) {
            SchemaInitializer.ensureSchema(con);
=======

    public static void main(String[] args) {
        try (Connection con = DBConnection.getConnection()) {
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
            System.out.println("\nDatabase Connected: " + con.getCatalog());
        } catch (SQLException e) {
            System.out.println("Database Connection Failed: " + e.getMessage());
            return;
        }
        try (Scanner sc = new Scanner(System.in)) {
            run(sc);
        }
    }

    public static void run(Scanner sc) {
        int choice;
        do {
            System.out.println("\n========== PURCHASE MANAGEMENT ==========");
            System.out.println("1. Create Purchase");
            System.out.println("2. View All Purchases");
            System.out.println("3. View Purchase Items by Purchase ID");
            System.out.println("4. Back");
            choice = ConsoleUtils.readInt(sc, "Enter your choice: ");

            try {
                switch (choice) {
                    case 1 -> createPurchase(sc);
                    case 2 -> viewPurchases();
                    case 3 -> viewPurchaseItems(sc);
                    case 4 -> System.out.println("Returning to main menu...");
                    default -> System.out.println("Invalid choice.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Validation Error: " + e.getMessage());
            } catch (SQLException e) {
                System.out.println("Purchase operation failed: " + e.getMessage());
            }
        } while (choice != 4);
    }

    private static void createPurchase(Scanner sc) throws SQLException {
        System.out.println("\n========== CREATE PURCHASE ==========");
<<<<<<< HEAD
        List<Supplier> suppliers = supplierService.getAllSuppliers();
        if (suppliers.isEmpty()) {
            System.out.println("No active suppliers available. Please add a supplier first.");
            return;
        }
        System.out.println("Active Suppliers:");
        for (Supplier s : suppliers) {
            System.out.printf("  ID: %d | %s (%s)%n", s.getSupplierId(), s.getSupplierName(), s.getPhone());
        }

        int supplierId = ConsoleUtils.readPositiveInt(sc, "Enter Supplier ID: ");
        String invoiceNumber = ConsoleUtils.readNonEmpty(sc, "Enter Invoice Number: ");
        LocalDate purchaseDate = ConsoleUtils.readOptionalDate(
                sc, "Enter Purchase Date (YYYY-MM-DD, press Enter for today): ");
        if (purchaseDate == null) {
            purchaseDate = LocalDate.now();
        }
=======
        int supplierId = ConsoleUtils.readPositiveInt(sc, "Enter Supplier ID: ");
        String invoiceNumber = ConsoleUtils.readNonEmpty(sc, "Enter Invoice Number: ");
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd

        List<PurchaseItem> items = new ArrayList<>();
        do {
            System.out.println("\n---------- PRODUCT DETAILS ----------");
<<<<<<< HEAD
            System.out.println("Batch rule: same product + same unit cost + same expiry = add quantity to the existing batch.");
            System.out.println("              Same product with a different unit cost OR expiry = create a separate batch.");
=======
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
            int productId = ConsoleUtils.readPositiveInt(sc, "Enter Product ID: ");
            int quantity = ConsoleUtils.readPositiveInt(sc, "Enter Quantity: ");
            BigDecimal unitCost = ConsoleUtils.readPositiveAmount(sc, "Enter Purchase Price Per Unit: ");
            System.out.print("Enter Batch Number (optional): ");
            String batchNumber = sc.nextLine().trim();
            LocalDate expiryDate = ConsoleUtils.readOptionalDate(sc, "Enter Expiry Date (YYYY-MM-DD) or press Enter to skip: ");

            items.add(new PurchaseItem(
                    productId,
                    quantity,
                    unitCost,
                    batchNumber.isEmpty() ? null : batchNumber,
                    expiryDate
            ));
        } while (ConsoleUtils.confirm(sc, "Add another product? (Y/N): "));

<<<<<<< HEAD
        Purchase purchase = new Purchase(supplierId, invoiceNumber, purchaseDate, items);
=======
        Purchase purchase = new Purchase(supplierId, invoiceNumber, LocalDate.now(), items);
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd

        System.out.println("\n========== PURCHASE SUMMARY ==========");
        System.out.println("Supplier ID:    " + supplierId);
        System.out.println("Invoice Number: " + invoiceNumber);
        System.out.println("Purchase Date:  " + purchase.getPurchaseDate());

        BigDecimal total = BigDecimal.ZERO;
        for (PurchaseItem item : items) {
            System.out.println("--------------------------------");
            System.out.println("Product ID: " + item.getProductId()
                    + " | Qty: " + item.getQuantity()
                    + " | Unit Cost: " + item.getUnitCost()
                    + " | Subtotal: " + item.getSubtotal());
            total = total.add(item.getSubtotal());
        }
        System.out.println("--------------------------------");
        System.out.println("Total Purchase Amount: " + total);

        if (ConsoleUtils.confirm(sc, "\nConfirm Purchase? (Y/N): ")) {
            if (service.addPurchase(purchase)) {
                System.out.println("\nPurchase added successfully!");
                System.out.println("Purchase ID:  " + purchase.getPurchaseId());
                System.out.println("Total Amount: " + purchase.getTotalAmount());
<<<<<<< HEAD
                System.out.println("Batches created, product stock & stock_history updated.");
=======
                System.out.println("Product stock & stock_history updated.");
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
            }
        } else {
            System.out.println("Purchase cancelled.");
        }
    }

    private static void viewPurchases() throws SQLException {
        List<Map<String, Object>> purchases = dao.getRecentPurchases();
        System.out.println("\n========== PURCHASE HISTORY ==========");
        if (purchases.isEmpty()) {
            System.out.println("No purchases recorded.");
            return;
        }
        for (Map<String, Object> p : purchases) {
            System.out.printf("ID: %d | Supplier: %s (#%d) | Invoice: %s | Date: %s | Total: %s%n",
                    p.get("purchaseId"), p.get("supplierName"), p.get("supplierId"),
                    p.get("invoiceNumber"), p.get("purchaseDate"), p.get("totalAmount"));
        }
    }

    private static void viewPurchaseItems(Scanner sc) throws SQLException {
        int purchaseId = ConsoleUtils.readPositiveInt(sc, "Enter Purchase ID: ");
        List<Map<String, Object>> items = dao.getPurchaseItems(purchaseId);
        if (items.isEmpty()) {
            System.out.println("No items found for purchase ID " + purchaseId);
            return;
        }
        System.out.println("\n---------- ITEMS FOR PURCHASE #" + purchaseId + " ----------");
        for (Map<String, Object> item : items) {
<<<<<<< HEAD
            System.out.printf("Product #%d (%s) | Qty: %d | Unit Cost: %s | Batch #%s (%s) | Remaining: %s | Status: %s | Expiry: %s%n",
                    item.get("productId"), item.get("productName"), item.get("quantity"),
                    item.get("unitCost"), item.get("batchId"), item.get("batchNumber"),
                    item.get("remainingQuantity"), item.get("batchStatus"), item.get("expiryDate"));
=======
            System.out.printf("Product #%d (%s) | Qty: %d | Unit Cost: %s | Batch: %s | Expiry: %s%n",
                    item.get("productId"), item.get("productName"), item.get("quantity"),
                    item.get("unitCost"), item.get("batchNumber"), item.get("expiryDate"));
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
        }
    }
}
