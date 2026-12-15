package Analytics;

import java.math.BigDecimal;
<<<<<<< HEAD
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
=======
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Provides revenue, profit, sales trend, and product velocity analytics.
 */
public class AnalyticsService {

    public BigDecimal getTotalRevenue(Connection con) throws SQLException {
        String sql = "SELECT COALESCE(SUM(subtotal), 0) AS revenue FROM sale_items";
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getBigDecimal("revenue");
        }
    }

    public BigDecimal getGrossProfit(Connection con) throws SQLException {
<<<<<<< HEAD
        String sql = "SELECT COALESCE(SUM(subtotal - (quantity * cost_price)), 0) AS profit FROM sale_items";
=======
        String sql = "SELECT COALESCE(SUM(quantity * (selling_price - cost_price)), 0) AS profit FROM sale_items";
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getBigDecimal("profit");
        }
    }

<<<<<<< HEAD
    public Map<String, Object> getFinancialSummary(Connection con, LocalDate fromDate, LocalDate toDate) throws SQLException {
        validateDateRange(fromDate, toDate);
        boolean hasRange = fromDate != null && toDate != null;

        String salesSql = "SELECT COUNT(DISTINCT s.sale_id) AS total_sales, "
                + "COALESCE(SUM(si.quantity), 0) AS total_units, "
                + "COALESCE(SUM(si.subtotal), 0.00) AS total_revenue, "
                + "COALESCE(SUM(si.quantity * si.cost_price), 0.00) AS total_cost "
                + "FROM sales s JOIN sale_items si ON s.sale_id = si.sale_id"
                + (hasRange ? " WHERE DATE(s.sale_date) BETWEEN ? AND ?" : "");

        String purchaseSql = "SELECT COUNT(*) AS purchase_count, "
                + "COALESCE(SUM(total_amount), 0.00) AS total_purchases "
                + "FROM purchases"
                + (hasRange ? " WHERE DATE(purchase_date) BETWEEN ? AND ?" : "");

        Map<String, Object> summary = new HashMap<>();
        BigDecimal totalRevenue = BigDecimal.ZERO;
        BigDecimal totalCost = BigDecimal.ZERO;
        int totalSales = 0;
        int totalUnits = 0;

        try (PreparedStatement ps = con.prepareStatement(salesSql)) {
            if (hasRange) {
                ps.setDate(1, Date.valueOf(fromDate));
                ps.setDate(2, Date.valueOf(toDate));
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalSales = rs.getInt("total_sales");
                    totalUnits = rs.getInt("total_units");
                    totalRevenue = rs.getBigDecimal("total_revenue");
                    totalCost = rs.getBigDecimal("total_cost");
                }
            }
        }

        BigDecimal totalPurchases = BigDecimal.ZERO;
        int purchaseCount = 0;
        try (PreparedStatement ps = con.prepareStatement(purchaseSql)) {
            if (hasRange) {
                ps.setDate(1, Date.valueOf(fromDate));
                ps.setDate(2, Date.valueOf(toDate));
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    purchaseCount = rs.getInt("purchase_count");
                    totalPurchases = rs.getBigDecimal("total_purchases");
                }
            }
        }

        BigDecimal grossProfit = totalRevenue.subtract(totalCost);
        BigDecimal marginPercent = calculateMarginPercent(grossProfit, totalRevenue);
        BigDecimal netCashFlow = totalRevenue.subtract(totalPurchases);

        summary.put("totalSales", totalSales);
        summary.put("totalUnitsSold", totalUnits);
        summary.put("totalRevenue", totalRevenue);
        summary.put("totalCost", totalCost);
        summary.put("grossProfit", grossProfit);
        summary.put("profitMarginPercent", marginPercent);
        summary.put("purchaseCount", purchaseCount);
        summary.put("totalPurchases", totalPurchases);
        summary.put("netCashFlow", netCashFlow);
        return summary;
    }

    public List<Map<String, Object>> getProductProfitability(Connection con, LocalDate fromDate, LocalDate toDate) throws SQLException {
        validateDateRange(fromDate, toDate);
        boolean hasRange = fromDate != null && toDate != null;

        String sql = "SELECT p.product_id, p.product_name, "
                + "COALESCE(c.category_name, 'Uncategorized') AS category_name, "
                + "COALESCE(SUM(si.quantity), 0) AS units_sold, "
                + "COALESCE(SUM(si.subtotal), 0.00) AS revenue, "
                + "COALESCE(SUM(si.quantity * si.cost_price), 0.00) AS total_cost, "
                + "COALESCE(SUM(si.subtotal - (si.quantity * si.cost_price)), 0.00) AS profit "
                + "FROM sale_items si "
                + "JOIN sales s ON s.sale_id = si.sale_id "
                + "JOIN products p ON p.product_id = si.product_id "
                + "LEFT JOIN categories c ON c.category_id = p.category_id "
                + (hasRange ? "WHERE DATE(s.sale_date) BETWEEN ? AND ? " : "")
                + "GROUP BY p.product_id, p.product_name, c.category_name "
                + "ORDER BY profit DESC, revenue DESC";

        List<Map<String, Object>> rows = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            if (hasRange) {
                ps.setDate(1, Date.valueOf(fromDate));
                ps.setDate(2, Date.valueOf(toDate));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal revenue = rs.getBigDecimal("revenue");
                    BigDecimal profit = rs.getBigDecimal("profit");
                    Map<String, Object> row = new HashMap<>();
                    row.put("productId", rs.getInt("product_id"));
                    row.put("productName", rs.getString("product_name"));
                    row.put("categoryName", rs.getString("category_name"));
                    row.put("unitsSold", rs.getInt("units_sold"));
                    row.put("revenue", revenue);
                    row.put("cost", rs.getBigDecimal("total_cost"));
                    row.put("profit", profit);
                    row.put("marginPercent", calculateMarginPercent(profit, revenue));
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    public List<Map<String, Object>> getCategoryProfitability(Connection con, LocalDate fromDate, LocalDate toDate) throws SQLException {
        validateDateRange(fromDate, toDate);
        boolean hasRange = fromDate != null && toDate != null;

        String sql = "SELECT COALESCE(c.category_name, 'Uncategorized') AS category_name, "
                + "COALESCE(SUM(si.quantity), 0) AS units_sold, "
                + "COALESCE(SUM(si.subtotal), 0.00) AS revenue, "
                + "COALESCE(SUM(si.quantity * si.cost_price), 0.00) AS total_cost, "
                + "COALESCE(SUM(si.subtotal - (si.quantity * si.cost_price)), 0.00) AS profit "
                + "FROM sale_items si "
                + "JOIN sales s ON s.sale_id = si.sale_id "
                + "JOIN products p ON p.product_id = si.product_id "
                + "LEFT JOIN categories c ON c.category_id = p.category_id "
                + (hasRange ? "WHERE DATE(s.sale_date) BETWEEN ? AND ? " : "")
                + "GROUP BY COALESCE(c.category_name, 'Uncategorized') "
                + "ORDER BY profit DESC, revenue DESC";

        List<Map<String, Object>> rows = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            if (hasRange) {
                ps.setDate(1, Date.valueOf(fromDate));
                ps.setDate(2, Date.valueOf(toDate));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal revenue = rs.getBigDecimal("revenue");
                    BigDecimal profit = rs.getBigDecimal("profit");
                    Map<String, Object> row = new HashMap<>();
                    row.put("categoryName", rs.getString("category_name"));
                    row.put("unitsSold", rs.getInt("units_sold"));
                    row.put("revenue", revenue);
                    row.put("cost", rs.getBigDecimal("total_cost"));
                    row.put("profit", profit);
                    row.put("marginPercent", calculateMarginPercent(profit, revenue));
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    public List<Map<String, Object>> getSalesTrend(Connection con) throws SQLException {
        List<Map<String, Object>> trends = new ArrayList<>();
        String sql = "SELECT DATE(s.sale_date) AS sale_day, "
                + "COUNT(DISTINCT s.sale_id) AS sales_count, "
                + "COALESCE(SUM(si.quantity), 0) AS units_sold, "
                + "COALESCE(SUM(si.subtotal), 0.00) AS daily_revenue, "
                + "COALESCE(SUM(si.quantity * si.cost_price), 0.00) AS daily_cost, "
                + "COALESCE(SUM(si.subtotal - (si.quantity * si.cost_price)), 0.00) AS daily_profit "
=======
    public List<Map<String, Object>> getSalesTrend(Connection con) throws SQLException {
        List<Map<String, Object>> trends = new ArrayList<>();
        String sql = "SELECT DATE(s.sale_date) AS sale_day, SUM(si.subtotal) AS daily_revenue "
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
                + "FROM sales s JOIN sale_items si ON s.sale_id = si.sale_id "
                + "GROUP BY DATE(s.sale_date) ORDER BY sale_day";

        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
<<<<<<< HEAD
                BigDecimal revenue = rs.getBigDecimal("daily_revenue");
                BigDecimal profit = rs.getBigDecimal("daily_profit");
                Map<String, Object> record = new HashMap<>();
                record.put("saleDate", rs.getDate("sale_day"));
                record.put("salesCount", rs.getInt("sales_count"));
                record.put("unitsSold", rs.getInt("units_sold"));
                record.put("revenue", revenue);
                record.put("cost", rs.getBigDecimal("daily_cost"));
                record.put("profit", profit);
                record.put("marginPercent", calculateMarginPercent(profit, revenue));
=======
                Map<String, Object> record = new HashMap<>();
                record.put("saleDate", rs.getDate("sale_day"));
                record.put("revenue", rs.getBigDecimal("daily_revenue"));
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
                trends.add(record);
            }
        }
        return trends;
    }

<<<<<<< HEAD
    private void validateDateRange(LocalDate fromDate, LocalDate toDate) {
        if ((fromDate == null) != (toDate == null)) {
            throw new IllegalArgumentException("Both start date and end date are required for a date filter.");
        }
        if (fromDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("Start date cannot be after end date.");
        }
    }

    private BigDecimal calculateMarginPercent(BigDecimal profit, BigDecimal revenue) {
        if (revenue == null || revenue.compareTo(BigDecimal.ZERO) <= 0 || profit == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return profit.multiply(BigDecimal.valueOf(100))
                .divide(revenue, 2, RoundingMode.HALF_UP);
    }

=======
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
    public List<Map<String, Object>> getFastSellingProducts(Connection con, int limit) throws SQLException {
        return getSellingProducts(con, limit, "DESC");
    }

    public List<Map<String, Object>> getSlowSellingProducts(Connection con, int limit) throws SQLException {
        return getSellingProducts(con, limit, "ASC");
    }

    private List<Map<String, Object>> getSellingProducts(Connection con, int limit, String order) throws SQLException {
        if (limit <= 0) {
            throw new IllegalArgumentException("Limit must be greater than zero.");
        }
        if (!order.equals("ASC") && !order.equals("DESC")) {
            throw new IllegalArgumentException("Invalid sorting order.");
        }

        List<Map<String, Object>> products = new ArrayList<>();
        String sql = "SELECT p.product_id, p.product_name, SUM(si.quantity) AS total_sold "
                + "FROM products p JOIN sale_items si ON p.product_id = si.product_id "
                + "GROUP BY p.product_id, p.product_name "
                + "ORDER BY total_sold " + order + " LIMIT ?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> product = new HashMap<>();
                    product.put("productId", rs.getInt("product_id"));
                    product.put("productName", rs.getString("product_name"));
                    product.put("totalSold", rs.getInt("total_sold"));
                    products.add(product);
                }
            }
        }
        return products;
    }
}
