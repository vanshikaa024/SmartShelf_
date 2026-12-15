package SalesManagement;

import ProductManagement.Product;
import ProductManagement.ProductService;
import UI.ConsoleUtils;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;

/**
 * Terminal menu for recording FEFO batch-allocated sales and viewing sales history.
 */
public class SaleMenu {

    private static final SaleService service = new SaleService();
    private static final ProductService productService = new ProductService();

    public static void run(Scanner sc) {
        int choice;
        do {
            System.out.println("\n========== SALES MANAGEMENT ==========");
            System.out.println("1. Record New Sale");
            System.out.println("2. View All Sales");
            System.out.println("3. View Sale Items by Sale ID");
            System.out.println("4. Back");
            choice = ConsoleUtils.readInt(sc, "Enter your choice: ");

            try {
                switch (choice) {
                    case 1 -> createSale(sc);
                    case 2 -> viewSales();
                    case 3 -> viewSaleItems(sc);
                    case 4 -> System.out.println("Returning to main menu...");
                    default -> System.out.println("Invalid choice.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Validation Error: " + e.getMessage());
            } catch (SQLException e) {
                System.out.println("Sale operation failed: " + e.getMessage());
            }
        } while (choice != 4);
    }

    private static void createSale(Scanner sc) throws SQLException {
        System.out.println("\n========== RECORD SALE (FEFO BATCH ALLOCATION) ==========");
        List<SaleItem> items = new ArrayList<>();
        do {
            int productId = resolveProductId(sc);
            int quantity = ConsoleUtils.readPositiveInt(sc, "Enter Quantity: ");
            items.add(new SaleItem(productId, quantity));
        } while (ConsoleUtils.confirm(sc, "Add another product? (Y/N): "));

        Sale sale = new Sale(items);
        if (ConsoleUtils.confirm(sc, "Confirm Sale? (Y/N): ")) {
            if (service.recordSale(sale)) {
                System.out.println("\nSale recorded successfully!");
                System.out.println("Sale ID:      " + sale.getSaleId());
                System.out.println("Total Amount: " + sale.getTotalAmount());
                for (SaleItem item : sale.getItems()) {
                    System.out.printf(" - Product #%d | Batch #%s (%s) | Qty: %d | Price: %s | Cost: %s | Subtotal: %s%n",
                            item.getProductId(),
                            item.getBatchId(),
                            item.getBatchNumber() == null ? "-" : item.getBatchNumber(),
                            item.getQuantity(),
                            item.getSellingPrice(),
                            item.getCostPrice(),
                            item.getSubtotal());
                }
                if (!sale.getLowStockAlerts().isEmpty()) {
                    System.out.println("\n---------- LOW STOCK ALERTS ----------");
                    for (String alert : sale.getLowStockAlerts()) {
                        System.out.println("ALERT: " + alert);
                    }
                }
            }
        } else {
            System.out.println("Sale cancelled.");
        }
    }

    private static int resolveProductId(Scanner sc) throws SQLException {
        while (true) {
            int id = ConsoleUtils.readPositiveInt(sc, "Enter Product ID: ");
            return id;
        }
    }

    private static void viewSales() throws SQLException {
        List<Map<String, Object>> sales = service.getRecentSales();
        System.out.println("\n========== SALES HISTORY ==========");
        if (sales.isEmpty()) {
            System.out.println("No sales recorded.");
            return;
        }
        for (Map<String, Object> s : sales) {
            System.out.printf("Sale ID: %d | Date: %s | Total: %s%n",
                    s.get("saleId"), s.get("saleDate"), s.get("totalAmount"));
        }
    }

    private static void viewSaleItems(Scanner sc) throws SQLException {
        int saleId = ConsoleUtils.readPositiveInt(sc, "Enter Sale ID: ");
        List<Map<String, Object>> items = service.getSaleItems(saleId);
        if (items.isEmpty()) {
            System.out.println("No items found for sale ID " + saleId);
            return;
        }
        System.out.println("\n---------- ITEMS FOR SALE #" + saleId + " ----------");
        for (Map<String, Object> item : items) {
            System.out.printf("Product #%d (%s) | Batch #%s (%s) | Qty: %d | Price: %s | Cost: %s | Subtotal: %s%n",
                    item.get("productId"),
                    item.get("productName"),
                    item.get("batchId") == null ? "-" : item.get("batchId"),
                    item.get("batchNumber") == null ? "-" : item.get("batchNumber"),
                    item.get("quantity"),
                    item.get("sellingPrice"),
                    item.get("costPrice"),
                    item.get("subtotal"));
        }
    }
}
