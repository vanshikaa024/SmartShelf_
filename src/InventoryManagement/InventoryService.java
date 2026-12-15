package InventoryManagement;

<<<<<<< HEAD
import BatchManagement.BatchDAO;
import NotificationManagement.NotificationDAO;

import java.math.BigDecimal;
=======
import NotificationManagement.NotificationDAO;

>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
<<<<<<< HEAD
 * Provides batch-aware inventory alert queries and generates stock/expiry/damage notifications.
 */
public class InventoryService {

    private static final String SELLABLE_STOCK_EXPR =
            "COALESCE((SELECT SUM(b.remaining_quantity) FROM batches b " +
            "WHERE b.product_id = p.product_id AND b.batch_status = 'ACTIVE' " +
            "AND b.remaining_quantity > 0 AND (b.expiry_date IS NULL OR b.expiry_date >= CURDATE())), 0)";

    public List<Map<String, Object>> getLowStockProducts(Connection con) throws SQLException {
        BatchDAO.refreshExpiredBatches(con);
        String sql = "SELECT p.*, COALESCE(c.category_name, 'Uncategorized') AS category_name, "
                + SELLABLE_STOCK_EXPR + " AS sellable_stock "
                + "FROM products p "
                + "LEFT JOIN categories c ON p.category_id = c.category_id "
                + "WHERE p.is_active = TRUE AND " + SELLABLE_STOCK_EXPR + " <= p.min_stock "
                + "ORDER BY (" + SELLABLE_STOCK_EXPR + " = 0) DESC, (p.min_stock - " + SELLABLE_STOCK_EXPR + ") DESC, "
                + SELLABLE_STOCK_EXPR + " ASC, p.product_name ASC";
        List<Map<String, Object>> products = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int sellableStock = rs.getInt("sellable_stock");
                int physicalStock = rs.getInt("stock");
                int minStock = rs.getInt("min_stock");
                int deficit = Math.max(0, minStock - sellableStock);
                int suggestedReorder = Math.max(deficit, (minStock * 2) - sellableStock);
                if (suggestedReorder == 0 && sellableStock == 0) {
                    suggestedReorder = 1;
                }
                String alertLevel = classifyLowStockLevel(sellableStock, minStock);
                BigDecimal costPrice = rs.getBigDecimal("cost_price");
                if (costPrice == null) {
                    costPrice = BigDecimal.ZERO;
                }

                Map<String, Object> product = new HashMap<>();
                product.put("product_id", rs.getInt("product_id"));
                product.put("product_name", rs.getString("product_name"));
                product.put("category_name", rs.getString("category_name"));
                product.put("stock", sellableStock);
                product.put("physical_stock", physicalStock);
                product.put("min_stock", minStock);
                product.put("deficit", deficit);
                product.put("suggested_reorder", suggestedReorder);
                product.put("restock_cost", costPrice.multiply(BigDecimal.valueOf(suggestedReorder)));
                product.put("alert_level", alertLevel);
                product.put("expiry_date", rs.getDate("expiry_date"));
                product.put("product_condition", rs.getString("product_condition"));
                products.add(product);
            }
        }
        return products;
    }

    public Map<String, Integer> getLowStockSummary(Connection con) throws SQLException {
        BatchDAO.refreshExpiredBatches(con);
        String sql = "SELECT "
                + "COUNT(*) AS total_low, "
                + "COALESCE(SUM(CASE WHEN sellable_stock = 0 THEN 1 ELSE 0 END), 0) AS out_of_stock, "
                + "COALESCE(SUM(CASE WHEN sellable_stock > 0 AND sellable_stock <= GREATEST(1, FLOOR(min_stock / 2)) THEN 1 ELSE 0 END), 0) AS critical_stock "
                + "FROM (SELECT p.min_stock, " + SELLABLE_STOCK_EXPR + " AS sellable_stock "
                + "FROM products p WHERE p.is_active = TRUE) t "
                + "WHERE sellable_stock <= min_stock";
        Map<String, Integer> summary = new HashMap<>();
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                int total = rs.getInt("total_low");
                int outOfStock = rs.getInt("out_of_stock");
                int critical = rs.getInt("critical_stock");
                summary.put("totalLowStock", total);
                summary.put("outOfStock", outOfStock);
                summary.put("criticalStock", critical);
                summary.put("lowStock", Math.max(0, total - outOfStock - critical));
            }
        }
        return summary;
    }

    public static String classifyLowStockLevel(int stock, int minStock) {
        if (stock <= 0) {
            return "OUT OF STOCK";
        }
        if (stock <= Math.max(1, minStock / 2)) {
            return "CRITICAL";
        }
        return "LOW";
    }

    public static String buildLowStockMessage(String productName, int stock, int minStock) {
        String level = classifyLowStockLevel(stock, minStock);
        return "[" + level + "] " + productName + ": sellable stock (" + stock + ") is at or below minimum (" + minStock + ").";
    }

    public void syncLowStockAlertForProduct(Connection con, int productId) throws SQLException {
        BatchDAO.refreshExpiredBatches(con);
        String sql = "SELECT p.product_name, p.min_stock, p.is_active, " + SELLABLE_STOCK_EXPR + " AS sellable_stock "
                + "FROM products p WHERE p.product_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return;
                }
                String name = rs.getString("product_name");
                int sellable = rs.getInt("sellable_stock");
                int minStock = rs.getInt("min_stock");
                boolean active = rs.getBoolean("is_active");
                NotificationDAO notificationDAO = new NotificationDAO();
                if (active && sellable <= minStock) {
                    notificationDAO.upsertUnread(con, productId, "LOW_STOCK",
                            buildLowStockMessage(name, sellable, minStock));
                } else {
                    notificationDAO.markProductNotificationsRead(con, productId, "LOW_STOCK");
                }
            }
        }
    }

    public boolean updateMinStock(Connection con, int productId, int minStock) throws SQLException {
        if (productId <= 0) {
            throw new IllegalArgumentException("Product ID must be positive.");
        }
        if (minStock < 0) {
            throw new IllegalArgumentException("Minimum stock threshold cannot be negative.");
        }
        String sql = "UPDATE products SET min_stock = ? WHERE product_id = ? AND is_active = TRUE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, minStock);
            ps.setInt(2, productId);
            if (ps.executeUpdate() != 1) {
                return false;
            }
        }
        syncLowStockAlertForProduct(con, productId);
        return true;
    }

    public List<Map<String, Object>> getExpiredProducts(Connection con) throws SQLException {
        BatchDAO.refreshExpiredBatches(con);
        String sql = "SELECT p.product_id, p.product_name, p.min_stock, p.product_condition, "
                + "b.batch_id, b.batch_number, b.remaining_quantity AS stock, b.expiry_date "
                + "FROM batches b JOIN products p ON p.product_id = b.product_id "
                + "WHERE p.is_active = TRUE AND b.remaining_quantity > 0 "
                + "AND (b.batch_status = 'EXPIRED' OR (b.expiry_date IS NOT NULL AND b.expiry_date < CURDATE())) "
                + "ORDER BY b.expiry_date ASC, b.batch_id ASC";
        return getBatchAlertRows(con, sql, null);
=======
 * Provides inventory alert queries and generates stock/expiry/damage notifications.
 */
public class InventoryService {

    public List<Map<String, Object>> getLowStockProducts(Connection con) throws SQLException {
        return getProducts(con, "SELECT * FROM products WHERE stock <= min_stock ORDER BY stock ASC");
    }

    public List<Map<String, Object>> getExpiredProducts(Connection con) throws SQLException {
        return getProducts(con, "SELECT * FROM products WHERE expiry_date < CURDATE() ORDER BY expiry_date ASC");
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
    }

    public List<Map<String, Object>> getNearExpiryProducts(Connection con, int warningDays) throws SQLException {
        if (warningDays < 0) {
            throw new IllegalArgumentException("Warning days cannot be negative.");
        }
<<<<<<< HEAD
        BatchDAO.refreshExpiredBatches(con);
        String sql = "SELECT p.product_id, p.product_name, p.min_stock, p.product_condition, "
                + "b.batch_id, b.batch_number, b.remaining_quantity AS stock, b.expiry_date "
                + "FROM batches b JOIN products p ON p.product_id = b.product_id "
                + "WHERE p.is_active = TRUE AND b.batch_status = 'ACTIVE' AND b.remaining_quantity > 0 "
                + "AND b.expiry_date BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL ? DAY) "
                + "ORDER BY b.expiry_date ASC, b.batch_id ASC";
        return getBatchAlertRows(con, sql, warningDays);
    }

    public List<Map<String, Object>> getDamagedProducts(Connection con) throws SQLException {
        String sql = "SELECT p.product_id, p.product_name, p.stock, p.min_stock, p.expiry_date, p.product_condition "
                + "FROM products p "
                + "WHERE p.is_active = TRUE AND ("
                + "UPPER(p.product_condition) = 'DAMAGED' "
                + "OR EXISTS (SELECT 1 FROM batches b WHERE b.product_id = p.product_id AND b.batch_status = 'DAMAGED')"
                + ") ORDER BY p.product_id";
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return convertToList(rs);
        }
=======
        String sql = "SELECT * FROM products WHERE expiry_date BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL ? DAY) ORDER BY expiry_date ASC";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, warningDays);
            try (ResultSet rs = ps.executeQuery()) {
                return convertToList(rs);
            }
        }
    }

    public List<Map<String, Object>> getDamagedProducts(Connection con) throws SQLException {
        return getProducts(con, "SELECT * FROM products WHERE UPPER(product_condition) = 'DAMAGED' ORDER BY product_id");
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
    }

    public void generateNotifications(Connection con, int warningDays) throws SQLException {
        NotificationDAO notificationDAO = new NotificationDAO();
<<<<<<< HEAD
        notificationDAO.resolveStaleLowStockNotifications(con);

        for (Map<String, Object> product : getLowStockProducts(con)) {
            int stock = (Integer) product.get("stock");
            int minStock = (Integer) product.get("min_stock");
            String name = String.valueOf(product.get("product_name"));
            notificationDAO.upsertUnread(
                    con,
                    (Integer) product.get("product_id"),
                    "LOW_STOCK",
                    buildLowStockMessage(name, stock, minStock)
            );
        }

        for (Map<String, Object> batchRow : getExpiredProducts(con)) {
            notificationDAO.createIfUnreadNotExists(
                    con,
                    (Integer) batchRow.get("product_id"),
                    "EXPIRED",
                    batchRow.get("product_name") + " (Batch " + batchRow.get("batch_number") + ") expired on " + batchRow.get("expiry_date") + "."
            );
        }

        for (Map<String, Object> batchRow : getNearExpiryProducts(con, warningDays)) {
            notificationDAO.createIfUnreadNotExists(
                    con,
                    (Integer) batchRow.get("product_id"),
                    "EXPIRY",
                    batchRow.get("product_name") + " (Batch " + batchRow.get("batch_number") + ") expires on " + batchRow.get("expiry_date") + "."
=======

        for (Map<String, Object> product : getLowStockProducts(con)) {
            notificationDAO.createIfUnreadNotExists(
                    con,
                    (Integer) product.get("product_id"),
                    "LOW_STOCK",
                    product.get("product_name") + ": stock (" + product.get("stock") + ") is at or below minimum (" + product.get("min_stock") + ")."
            );
        }

        for (Map<String, Object> product : getExpiredProducts(con)) {
            notificationDAO.createIfUnreadNotExists(
                    con,
                    (Integer) product.get("product_id"),
                    "EXPIRED",
                    product.get("product_name") + " expired on " + product.get("expiry_date") + "."
            );
        }

        for (Map<String, Object> product : getNearExpiryProducts(con, warningDays)) {
            notificationDAO.createIfUnreadNotExists(
                    con,
                    (Integer) product.get("product_id"),
                    "EXPIRY",
                    product.get("product_name") + " expires on " + product.get("expiry_date") + "."
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
            );
        }

        for (Map<String, Object> product : getDamagedProducts(con)) {
            notificationDAO.createIfUnreadNotExists(
                    con,
                    (Integer) product.get("product_id"),
                    "DAMAGED",
<<<<<<< HEAD
                    product.get("product_name") + " has damaged stock or condition."
=======
                    product.get("product_name") + " is marked as damaged."
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
            );
        }
    }

<<<<<<< HEAD
    private List<Map<String, Object>> getBatchAlertRows(Connection con, String sql, Integer daysParam) throws SQLException {
        List<Map<String, Object>> rows = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            if (daysParam != null) {
                ps.setInt(1, daysParam);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("product_id", rs.getInt("product_id"));
                    row.put("product_name", rs.getString("product_name"));
                    row.put("batch_id", rs.getInt("batch_id"));
                    row.put("batch_number", rs.getString("batch_number"));
                    row.put("stock", rs.getInt("stock"));
                    row.put("min_stock", rs.getInt("min_stock"));
                    row.put("expiry_date", rs.getDate("expiry_date"));
                    row.put("product_condition", rs.getString("product_condition"));
                    rows.add(row);
                }
            }
        }
        return rows;
=======
    private List<Map<String, Object>> getProducts(Connection con, String sql) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return convertToList(rs);
        }
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
    }

    private List<Map<String, Object>> convertToList(ResultSet rs) throws SQLException {
        List<Map<String, Object>> products = new ArrayList<>();
        while (rs.next()) {
            Map<String, Object> product = new HashMap<>();
            product.put("product_id", rs.getInt("product_id"));
            product.put("product_name", rs.getString("product_name"));
            product.put("stock", rs.getInt("stock"));
            product.put("min_stock", rs.getInt("min_stock"));
            product.put("expiry_date", rs.getDate("expiry_date"));
            product.put("product_condition", rs.getString("product_condition"));
            products.add(product);
        }
        return products;
    }
}
