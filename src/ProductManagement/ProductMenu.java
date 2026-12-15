
package ProductManagement;


import BatchManagement.BatchMenu;
import CategoryManagement.Category;
import UI.ConsoleUtils;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Scanner;
import java.util.TreeMap;

public class ProductMenu {

    private static final ProductService service = new ProductService();

    public static void run(Scanner sc, String role) {
        boolean isAdmin = "ADMIN".equalsIgnoreCase(role);
        if (!isAdmin && !"STAFF".equalsIgnoreCase(role)) {
            System.out.println("Access denied.");
            return;
        }

        int choice;
        int backChoice = isAdmin ? 10 : 9;
        do {
            System.out.println("\n========== PRODUCT MANAGEMENT ==========");
            System.out.println("1. Add Product");
            System.out.println("2. View Products");
            System.out.println("3. Search Products");
            System.out.println("4. Update Product Details");
            System.out.println("5. Adjust Product Stock");
            System.out.println("6. Add Received Stock");
            if (isAdmin) {
                System.out.println("7. Deactivate Product (Admin)");
                System.out.println("8. Collections Catalog & Restock Priority Queue");
                System.out.println("9. Batch Management");
            } else {
                System.out.println("7. Collections Catalog & Restock Priority Queue");
                System.out.println("8. Batch Management");
            }
            System.out.println(backChoice + ". Back");

            choice = ConsoleUtils.readInt(sc, "Enter your choice: ");
            try {
                switch (choice) {
                    case 1 -> addProduct(sc);
                    case 2 -> viewProductsMenu(sc, role);
                    case 3 -> searchProducts(sc, role);
                    case 4 -> updateProduct(sc);
                    case 5 -> adjustStock(sc);
                    case 6 -> increaseProductStock(sc);
                    case 7 -> {
                        if (isAdmin) deleteProduct(sc);
                        else runCollectionsCatalogMenu(sc);
                    }
                    case 8 -> {
                        if (isAdmin) runCollectionsCatalogMenu(sc);
                        else BatchMenu.run(sc);
                    }
                    case 9 -> {
                        if (isAdmin) BatchMenu.run(sc);
                        else System.out.println("Invalid choice.");
                    }
                    case 10 -> {
                        if (isAdmin) System.out.println("Returning to main menu...");
                    }
                    default -> System.out.println("Invalid choice.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Validation Error: " + e.getMessage());
            } catch (SQLException e) {
                System.out.println("Database operation failed: " + e.getMessage());
            }
        } while (choice != backChoice);
    }

    private static void viewProductsMenu(Scanner sc, String role)
            throws SQLException {

        int choice;

        do {
            System.out.println("\n========== VIEW PRODUCTS ==========");
            System.out.println("1. View All Products");
            System.out.println("2. View Products by Category");
            System.out.println("3. Back");

            choice = ConsoleUtils.readInt(sc, "Enter your choice: ");

            switch (choice) {
                case 1 -> viewAllProducts(role);
                case 2 -> viewProductsByCategory(sc, role);
                case 3 -> System.out.println("Returning...");
                default -> System.out.println("Invalid choice.");
            }
        } while (choice != 3);
    }

    private static void addProduct(Scanner sc) throws SQLException {

        String name = ConsoleUtils.readNonEmpty(sc, "Enter Product Name: ");
        int categoryId = ConsoleUtils.readPositiveInt(sc, "Enter Category ID: ");

        BigDecimal price = ConsoleUtils.readNonNegativeAmount(
                sc, "Enter Selling Price: ");

        BigDecimal cost = ConsoleUtils.readNonNegativeAmount(
                sc, "Enter Default Cost Price: ");

        int minStock = ConsoleUtils.readNonNegativeInt(
                sc, "Enter Minimum Stock Level: ");

        // Stock and expiry belong to received batches, not the product catalogue.
        int openingStock = 0;
        LocalDate expiry = null;

        System.out.print("Enter Condition (default Good): ");
        String condition = sc.nextLine().trim();

        if (condition.isEmpty()) {
            condition = "Good";
        }

        boolean perishable = ConsoleUtils.confirm(sc, "Is this product perishable? (Y/N): ");

        int id = service.add(
                name, categoryId, price, cost,
                openingStock, minStock, expiry, condition,
                null, perishable
        );

        System.out.println("\nProduct added successfully!");
        System.out.println("Product ID: " + id);
        System.out.println("Opening stock: 0. Use Purchase Management > Create Purchase to receive stock and record its batch price and expiry date.");
    }

    private static void viewAllProducts(String role) throws SQLException {

        List<Product> products = service.all();

        System.out.println("\n========== ALL PRODUCTS ==========");

        if (products.isEmpty()) {
            System.out.println("No products found in database.");
            return;
        }

        TreeMap<String, List<Product>> grouped = service.groupByCategorySorted(products);
        for (Map.Entry<String, List<Product>> entry : grouped.entrySet()) {
            System.out.println("\n========== " + entry.getKey().toUpperCase() + " ==========");
            int serial = 1;
            for (Product p : entry.getValue()) {
                System.out.printf("%d. ", serial++);
                displayProductByRole(p, role);
            }
        }

        System.out.println("----------------------------------");
        System.out.println("Total Products: " + products.size());
    }

    private static void viewProductsByCategory(
            Scanner sc, String role) throws SQLException {

        List<Category> categories = service.allCategories();

        if (categories.isEmpty()) {
            System.out.println("No categories found.");
            return;
        }

        System.out.println("\n========== AVAILABLE CATEGORIES ==========");

        System.out.printf("%-6s %-12s %s%n", "S.No", "Category ID", "Category Name");
        System.out.println("------------------------------------------");
        int categorySerial = 1;
        for (Category category : categories) {
            System.out.printf("%-6d %-12d %s%n",
                    categorySerial++, category.getCategoryId(), category.getCategoryName());
        }

        int categoryId = ConsoleUtils.readPositiveInt(
                sc, "Enter Category ID: ");

        List<Product> products = service.byCategory(categoryId);

        String categoryName = categories.stream()
                .filter(c -> c.getCategoryId() == categoryId)
                .map(Category::getCategoryName).findFirst().orElse("CATEGORY");
        System.out.println("\n========== " + categoryName.toUpperCase() + " ==========");

        if (products.isEmpty()) {
            System.out.println("No products found in this category.");
            return;
        }

        int serial = 1;
        for (Product product : products) {
            System.out.printf("%d. ", serial++);
            displayProductByRole(product, role);
        }

        System.out.println("Total Products: " + products.size());
    }

    private static void searchProducts(
            Scanner sc, String role) throws SQLException {

        String query = ConsoleUtils.readNonEmpty(
                sc, "Enter Product ID, Name, or Category: ");

        List<Product> results = service.search(query);

        if (results.isEmpty()) {
            System.out.println("No matching products found.");
            return;
        }

        System.out.println("\n========== SEARCH RESULTS ==========");

        TreeMap<String, List<Product>> grouped = service.groupByCategorySorted(results);
        for (Map.Entry<String, List<Product>> entry : grouped.entrySet()) {
            System.out.println("\n========== " + entry.getKey().toUpperCase() + " ==========");
            int serial = 1;
            for (Product p : entry.getValue()) {
                System.out.printf("%d. ", serial++);
                displayProductByRole(p, role);
            }
        }

        System.out.println("Matching Products: " + results.size());
    }

    private static void updateProduct(Scanner sc) throws SQLException {

        int id = ConsoleUtils.readPositiveInt(sc, "Enter Product ID: ");

        Optional<Product> existing = service.get(id);

        if (existing.isEmpty()) {
            System.out.println("Product not found.");
            return;
        }

        System.out.println("\nCurrent Product Details:");
        displayProduct(existing.get());
        System.out.println("(Note: Stock, batch costs, and batch expiry dates are managed via Purchases, Stock Adjustments, and Batch Management.)");

        String name = ConsoleUtils.readNonEmpty(sc, "Enter New Product Name: ");

        int categoryId = ConsoleUtils.readPositiveInt(sc, "Enter Category ID: ");

        BigDecimal price = ConsoleUtils.readNonNegativeAmount(
                sc, "Enter Selling Price: ");

        int minStock = ConsoleUtils.readNonNegativeInt(
                sc, "Enter Minimum Stock Level: ");

        System.out.print("Enter Condition (press Enter to keep '" + existing.get().getProductCondition() + "'): ");
        String condition = sc.nextLine().trim();

        if (condition.isEmpty()) {
            condition = existing.get().getProductCondition();
        }

        boolean perishable = ConsoleUtils.confirm(sc, "Is this product perishable? (Y/N): ");

        if (service.updateDetails(
                id, name, categoryId, price,
                minStock, condition, null, perishable)) {

            System.out.println("Product details updated successfully!");
        } else {
            System.out.println("Product update failed.");
        }
    }

    // Set an exact stock quantity.
    private static void adjustStock(Scanner sc) throws SQLException {

        int id = ConsoleUtils.readPositiveInt(sc, "Enter Product ID: ");

        Optional<Product> existing = service.get(id);

        if (existing.isEmpty()) {
            System.out.println("Product not found.");
            return;
        }

        Product product = existing.get();

        System.out.println("\nProduct: " + product.getProductName());
        System.out.println("Current Stock: " + product.getStock());

        int newStock = ConsoleUtils.readNonNegativeInt(
                sc, "Enter New Total Stock Quantity: ");

        System.out.print("Enter Remarks (optional): ");
        String remarks = sc.nextLine().trim();

        if (service.adjustStock(id, newStock, remarks)) {
            System.out.println("Stock adjusted successfully.");
            System.out.println("Previous Stock: " + product.getStock());
            System.out.println("New Stock: " + newStock);
            if (newStock <= product.getMinStock()) {
                System.out.println("LOW STOCK ALERT: " + product.getProductName()
                        + " stock (" + newStock + ") is at or below minimum ("
                        + product.getMinStock() + ").");
            }
        } else {
            System.out.println("Stock adjustment failed.");
        }
    }

    // Add received quantity to the existing stock.
    private static void increaseProductStock(Scanner sc)
            throws SQLException {

        int id = ConsoleUtils.readPositiveInt(sc, "Enter Product ID: ");

        Product existing = service.getOrThrow(id);

        System.out.println("\n========== RECEIVE NEW STOCK ==========");
        System.out.println("Product Name: " + existing.getProductName());
        System.out.println("Current Stock: " + existing.getStock());

        int quantity = ConsoleUtils.readPositiveInt(
                sc, "Enter Quantity Received: ");

        System.out.print("Enter Remarks: ");
        String remarks = sc.nextLine().trim();

        if (remarks.isEmpty()) {
            remarks = "New stock received";
        }

        boolean success = service.increaseStock(id, quantity, remarks);

        if (success) {
            Product updated = service.getOrThrow(id);

            System.out.println("\n========== STOCK RECEIVED SUCCESSFULLY ==========");
            System.out.println("Product        : " + updated.getProductName());
            System.out.println("Previous Stock : " + existing.getStock());
            System.out.println("Quantity Added : " + quantity);
            System.out.println("Updated Stock  : " + updated.getStock());
            System.out.println("=================================================");
        } else {
            System.out.println("Unable to receive stock.");
        }
    }

    private static void deleteProduct(Scanner sc) throws SQLException {

        int id = ConsoleUtils.readPositiveInt(sc, "Enter Product ID: ");

        Optional<Product> existing = service.get(id);

        if (existing.isEmpty()) {
            System.out.println("Product not found.");
            return;
        }

        displayProduct(existing.get());

        if (ConsoleUtils.confirm(sc, "Confirm deactivation (Y/N): ")) {

            if (service.delete(id)) {
                System.out.println("Product deactivated successfully! (Historical purchases/sales preserved.)");
            } else {
                System.out.println("Product deactivation failed.");
            }

        } else {
            System.out.println("Deactivation cancelled.");
        }
    }

    private static void displayProductByRole(Product p, String role) {
        displayProduct(p);
    }

    private static void displayProduct(Product p) {
        System.out.printf(
                "ID: %d | Product: %s | Selling Price: %s | Stock: %d | Min Stock: %d%n",
                p.getProductId(),
                p.getProductName(),
                p.getPrice(),
                p.getStock(),
                p.getMinStock()
        );
    }

    private static void runCollectionsCatalogMenu(Scanner sc)
            throws SQLException {

        List<Product> catalog = service.all();

        if (catalog.isEmpty()) {
            System.out.println("No products available.");
            return;
        }

        System.out.println("\n========== COLLECTIONS & OOP CATALOG ==========");
        System.out.println("1. Sort by Name");
        System.out.println("2. Sort by Price Ascending");
        System.out.println("3. Sort by Inventory Value");
        System.out.println("4. Group by Category");
        System.out.println("5. Urgent Restock Queue");
        System.out.println("6. Polymorphic Shelf Handling");
        System.out.println("7. Reverse Traversal & Session Activity");

        int sub = ConsoleUtils.readInt(sc, "Choose view: ");

        switch (sub) {

            case 1 -> service.sortCatalog(catalog, null)
                    .forEach(ProductMenu::displayProduct);

            case 2 -> service.sortCatalog(
                    catalog, ProductService.BY_PRICE_ASC)
                    .forEach(ProductMenu::displayProduct);

            case 3 -> service.sortCatalog(
                    catalog, ProductService.BY_VALUE_DESC)
                    .forEach(p -> System.out.printf(
                            "#%d %s | Stock: %d | Value: %s%n",
                            p.getProductId(),
                            p.getProductName(),
                            p.getStock(),
                            p.getInventoryValue()
                    ));

            case 4 -> {
                TreeMap<String, List<Product>> grouped =
                        service.groupByCategorySorted(catalog);

                Map<String, Integer> totals =
                        service.buildCategoryStockSummary(catalog);

                for (Map.Entry<String, List<Product>> entry
                        : grouped.entrySet()) {

                    System.out.println("\n========== " + entry.getKey().toUpperCase() + " ==========");
                    System.out.println("Products: " + entry.getValue().size()
                            + " | Total Stock: " + totals.getOrDefault(entry.getKey(), 0));

                    entry.getValue().forEach(ProductMenu::displayProduct);
                }
            }

            case 5 -> {
                PriorityQueue<Product> queue =
                        service.buildUrgentRestockQueue(catalog);

                System.out.println("\n--- RESTOCK PRIORITY QUEUE ---");

                if (queue.isEmpty()) {
                    System.out.println("All products are above minimum stock.");
                }

                while (!queue.isEmpty()) {
                    Product p = queue.poll();

                    System.out.printf(
                            "#%d %s | Stock: %d | Minimum: %d%n",
                            p.getProductId(),
                            p.getProductName(),
                            p.getStock(),
                            p.getMinStock()
                    );
                }
            }

            case 6 -> {
                for (Product p : catalog) {
                    Product typed = Product.asTypedProduct(p);

                    System.out.printf(
                            "#%d %s -> %s%n",
                            typed.getProductId(),
                            typed.getProductName(),
                            typed.getHandlingInstruction()
                    );
                }
            }

            case 7 -> {
                System.out.println(service.buildReverseOrderNames(catalog));

                List<String> actions =
                        service.getRecentSessionActionsSnapshot();

                System.out.println("\nRecent Actions:");

                System.out.println(actions.isEmpty()
                        ? "No actions recorded."
                        : String.join("\n", actions));

                System.out.println(
                        "Viewed Products: "
                                + service.getViewedProductNamesSnapshot()
                );
            }

            default -> System.out.println("Invalid choice.");
        }
    }

}
