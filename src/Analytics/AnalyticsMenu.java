package Analytics;

import Database.DBConnection;
import UI.ConsoleUtils;

import java.sql.Connection;
import java.sql.SQLException;
<<<<<<< HEAD
import java.time.LocalDate;
=======
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Terminal menu for inventory dashboard KPIs and sales analytics.
 */
public class AnalyticsMenu {

    private static final DashboardService dashboardService = new DashboardService();
    private static final AnalyticsService analyticsService = new AnalyticsService();

    public static void run(Scanner sc) {
        int choice;
        do {
            System.out.println("\n========== ANALYTICS & DASHBOARD ==========");
            System.out.println("1. Inventory Dashboard Summary");
<<<<<<< HEAD
            System.out.println("2. Revenue & Profit Report");
            System.out.println("3. Daily Sales & Profit Trend");
=======
            System.out.println("2. Total Revenue & Gross Profit");
            System.out.println("3. Daily Sales Trend");
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
            System.out.println("4. Fast-Selling Products");
            System.out.println("5. Slow-Selling Products");
            System.out.println("6. Back");
            choice = ConsoleUtils.readInt(sc, "Enter your choice: ");

            try (Connection con = DBConnection.getConnection()) {
                switch (choice) {
                    case 1 -> showDashboard(con);
<<<<<<< HEAD
                    case 2 -> showRevenueAndProfitMenu(sc, con);
=======
                    case 2 -> showRevenueAndProfit(con);
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
                    case 3 -> showSalesTrend(con);
                    case 4 -> showTopProducts(sc, con, true);
                    case 5 -> showTopProducts(sc, con, false);
                    case 6 -> System.out.println("Returning to main menu...");
                    default -> System.out.println("Invalid choice.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Validation Error: " + e.getMessage());
            } catch (SQLException e) {
                System.out.println("Analytics query failed: " + e.getMessage());
            }
        } while (choice != 6);
    }

    private static void showDashboard(Connection con) throws SQLException {
        Map<String, Object> stats = dashboardService.getDashboardStats(con);
<<<<<<< HEAD
        Map<String, Object> financial = analyticsService.getFinancialSummary(con, null, null);
        System.out.println("\n========== INVENTORY DASHBOARD ==========");
        System.out.println("Total Active Products:" + " " + stats.get("totalProducts"));
        System.out.println("Sellable Stock:       " + stats.get("availableStock")
                + " (Physical Stock: " + stats.get("physicalStock") + ")");
        System.out.println("Sellable Inv. Value:  " + stats.get("inventoryValue"));
        System.out.println("Batch Invested Cost:  " + stats.get("investedAmount"));
        System.out.println("Low Stock Products:   " + stats.get("lowStockProducts")
                + " (Out of Stock: " + stats.get("outOfStockProducts") + ")");
        System.out.println("Expired Products:     " + stats.get("expiredProducts"));
        System.out.println("Near-Expiry Products: " + stats.get("nearExpiryProducts"));
        System.out.println("Damaged Products:     " + stats.get("damagedProducts"));
        System.out.println("Total Revenue:        " + financial.get("totalRevenue"));
        System.out.println("Gross Profit:         " + financial.get("grossProfit")
                + " (" + financial.get("profitMarginPercent") + "%)");
    }

    private static void showRevenueAndProfitMenu(Scanner sc, Connection con) throws SQLException {
        LocalDate today = LocalDate.now();
        printFinancialSummary("ALL-TIME REVENUE & PROFIT", analyticsService.getFinancialSummary(con, null, null));
        printFinancialSummary("TODAY (" + today + ")", analyticsService.getFinancialSummary(con, today, today));
        printFinancialSummary("LAST 30 DAYS", analyticsService.getFinancialSummary(con, today.minusDays(29), today));

        int sub;
        do {
            System.out.println("\n---------- REVENUE & PROFIT DETAILS ----------");
            System.out.println("1. Filter by Custom Date Range");
            System.out.println("2. Product-wise Revenue & Profit Breakdown");
            System.out.println("3. Category-wise Revenue & Profit Breakdown");
            System.out.println("4. Back");
            sub = ConsoleUtils.readInt(sc, "Choose option: ");

            switch (sub) {
                case 1 -> {
                    LocalDate from = ConsoleUtils.readOptionalDate(sc, "Enter Start Date (YYYY-MM-DD): ");
                    LocalDate to = ConsoleUtils.readOptionalDate(sc, "Enter End Date (YYYY-MM-DD): ");
                    if (from == null || to == null) {
                        System.out.println("Both start and end dates are required.");
                    } else {
                        printFinancialSummary("PERIOD: " + from + " to " + to,
                                analyticsService.getFinancialSummary(con, from, to));
                    }
                }
                case 2 -> showProductProfitability(sc, con);
                case 3 -> showCategoryProfitability(sc, con);
                case 4 -> System.out.println("Returning to analytics menu...");
                default -> System.out.println("Invalid choice.");
            }
        } while (sub != 4);
    }

    private static void printFinancialSummary(String title, Map<String, Object> summary) {
        System.out.println("\n========== " + title + " ==========");
        System.out.println("Total Sales Orders:  " + summary.get("totalSales"));
        System.out.println("Total Units Sold:    " + summary.get("totalUnitsSold"));
        System.out.println("Total Revenue:       " + summary.get("totalRevenue"));
        System.out.println("Cost of Goods Sold:  " + summary.get("totalCost"));
        System.out.println("Gross Profit:        " + summary.get("grossProfit"));
        System.out.println("Profit Margin:       " + summary.get("profitMarginPercent") + "%");
        System.out.println("Purchase Spend (" + summary.get("purchaseCount") + "): " + summary.get("totalPurchases"));
        System.out.println("Net Cash Flow:       " + summary.get("netCashFlow"));
    }

    private static void showProductProfitability(Scanner sc, Connection con) throws SQLException {
        LocalDate from = ConsoleUtils.readOptionalDate(sc, "Filter Start Date (YYYY-MM-DD) or press Enter for all-time: ");
        LocalDate to = null;
        if (from != null) {
            to = ConsoleUtils.readOptionalDate(sc, "Filter End Date (YYYY-MM-DD): ");
            if (to == null) {
                System.out.println("End date is required when start date is provided.");
                return;
            }
        }
        List<Map<String, Object>> rows = analyticsService.getProductProfitability(con, from, to);
        System.out.println("\n========== PRODUCT-WISE REVENUE & PROFIT ==========");
        if (rows.isEmpty()) {
            System.out.println("No sales data found for the selected range.");
            return;
        }
        for (Map<String, Object> row : rows) {
            System.out.printf("#%s %s (%s) | Sold: %s | Revenue: %s | Cost: %s | Profit: %s (%s%%)%n",
                    row.get("productId"),
                    row.get("productName"),
                    row.get("categoryName"),
                    row.get("unitsSold"),
                    row.get("revenue"),
                    row.get("cost"),
                    row.get("profit"),
                    row.get("marginPercent"));
        }
    }

    private static void showCategoryProfitability(Scanner sc, Connection con) throws SQLException {
        LocalDate from = ConsoleUtils.readOptionalDate(sc, "Filter Start Date (YYYY-MM-DD) or press Enter for all-time: ");
        LocalDate to = null;
        if (from != null) {
            to = ConsoleUtils.readOptionalDate(sc, "Filter End Date (YYYY-MM-DD): ");
            if (to == null) {
                System.out.println("End date is required when start date is provided.");
                return;
            }
        }
        List<Map<String, Object>> rows = analyticsService.getCategoryProfitability(con, from, to);
        System.out.println("\n========== CATEGORY-WISE REVENUE & PROFIT ==========");
        if (rows.isEmpty()) {
            System.out.println("No sales data found for the selected range.");
            return;
        }
        for (Map<String, Object> row : rows) {
            System.out.printf("%s | Sold: %s | Revenue: %s | Cost: %s | Profit: %s (%s%%)%n",
                    row.get("categoryName"),
                    row.get("unitsSold"),
                    row.get("revenue"),
                    row.get("cost"),
                    row.get("profit"),
                    row.get("marginPercent"));
        }
=======
        System.out.println("\n========== INVENTORY DASHBOARD ==========");
        System.out.println("Total Products:       " + stats.get("totalProducts"));
        System.out.println("Available Stock:      " + stats.get("availableStock"));
        System.out.println("Inventory Value:      " + stats.get("inventoryValue"));
        System.out.println("Invested Amount:      " + stats.get("investedAmount"));
        System.out.println("Low Stock Products:   " + stats.get("lowStockProducts"));
        System.out.println("Expired Products:     " + stats.get("expiredProducts"));
        System.out.println("Near-Expiry Products: " + stats.get("nearExpiryProducts"));
        System.out.println("Damaged Products:     " + stats.get("damagedProducts"));
    }

    private static void showRevenueAndProfit(Connection con) throws SQLException {
        System.out.println("\n========== FINANCIAL SUMMARY ==========");
        System.out.println("Total Revenue: " + analyticsService.getTotalRevenue(con));
        System.out.println("Gross Profit:  " + analyticsService.getGrossProfit(con));
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
    }

    private static void showSalesTrend(Connection con) throws SQLException {
        List<Map<String, Object>> trends = analyticsService.getSalesTrend(con);
<<<<<<< HEAD
        System.out.println("\n========== DAILY SALES & PROFIT TREND ==========");
=======
        System.out.println("\n========== DAILY SALES TREND ==========");
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
        if (trends.isEmpty()) {
            System.out.println("No sales recorded yet.");
            return;
        }
        for (Map<String, Object> row : trends) {
<<<<<<< HEAD
            System.out.printf("Date: %s | Sales: %s | Units: %s | Revenue: %s | Cost: %s | Profit: %s (%s%%)%n",
                    row.get("saleDate"),
                    row.get("salesCount"),
                    row.get("unitsSold"),
                    row.get("revenue"),
                    row.get("cost"),
                    row.get("profit"),
                    row.get("marginPercent"));
=======
            System.out.printf("Date: %s | Revenue: %s%n", row.get("saleDate"), row.get("revenue"));
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
        }
    }

    private static void showTopProducts(Scanner sc, Connection con, boolean fast) throws SQLException {
        int limit = ConsoleUtils.readPositiveInt(sc, "Enter number of products to show: ");
        List<Map<String, Object>> items = fast
                ? analyticsService.getFastSellingProducts(con, limit)
                : analyticsService.getSlowSellingProducts(con, limit);

        System.out.println(fast ? "\n========== FAST-SELLING PRODUCTS ==========" : "\n========== SLOW-SELLING PRODUCTS ==========");
        if (items.isEmpty()) {
            System.out.println("No sales data available.");
            return;
        }
        for (Map<String, Object> row : items) {
            System.out.printf("Product #%s | %s | Total Sold: %s%n",
                    row.get("productId"), row.get("productName"), row.get("totalSold"));
        }
    }
}
