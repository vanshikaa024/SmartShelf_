package Analytics;

<<<<<<< HEAD
import BatchManagement.BatchDAO;

=======
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
<<<<<<< HEAD
 * Aggregates high-level inventory metrics (batch-aware) for the terminal dashboard.
 */
public class DashboardService {

    private static final String SELLABLE_QTY_SUBQUERY =
            "COALESCE((SELECT SUM(b.remaining_quantity) FROM batches b " +
            "WHERE b.product_id = p.product_id AND b.batch_status = 'ACTIVE' " +
            "AND b.remaining_quantity > 0 AND (b.expiry_date IS NULL OR b.expiry_date >= CURDATE())), 0)";

    public Map<String, Object> getDashboardStats(Connection con) throws SQLException {
        BatchDAO.refreshExpiredBatches(con);
        Map<String, Object> stats = new HashMap<>();

        String productSql = "SELECT "
                + "COUNT(*) AS total_products, "
                + "COALESCE(SUM(p.stock), 0) AS physical_stock, "
                + "COALESCE(SUM(" + SELLABLE_QTY_SUBQUERY + "), 0) AS sellable_stock, "
                + "COALESCE(SUM(" + SELLABLE_QTY_SUBQUERY + " * p.price), 0.00) AS inventory_value, "
                + "COALESCE(SUM(CASE WHEN " + SELLABLE_QTY_SUBQUERY + " <= p.min_stock THEN 1 ELSE 0 END), 0) AS low_stock, "
                + "COALESCE(SUM(CASE WHEN " + SELLABLE_QTY_SUBQUERY + " = 0 THEN 1 ELSE 0 END), 0) AS out_of_stock, "
                + "COALESCE(SUM(CASE WHEN UPPER(p.product_condition) = 'DAMAGED' OR EXISTS ("
                + "SELECT 1 FROM batches b WHERE b.product_id = p.product_id AND b.batch_status = 'DAMAGED'"
                + ") THEN 1 ELSE 0 END), 0) AS damaged "
                + "FROM products p WHERE p.is_active = TRUE";

        try (PreparedStatement ps = con.prepareStatement(productSql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                stats.put("totalProducts", rs.getInt("total_products"));
                stats.put("availableStock", rs.getInt("sellable_stock"));
                stats.put("physicalStock", rs.getInt("physical_stock"));
                stats.put("inventoryValue", rs.getBigDecimal("inventory_value"));
                stats.put("lowStockProducts", rs.getInt("low_stock"));
                stats.put("outOfStockProducts", rs.getInt("out_of_stock"));
                stats.put("damagedProducts", rs.getInt("damaged"));
            }
        }

        String batchSql = "SELECT "
                + "COALESCE(SUM(b.remaining_quantity * b.purchase_price), 0.00) AS invested_amount, "
                + "COUNT(DISTINCT CASE WHEN b.remaining_quantity > 0 AND (b.batch_status = 'EXPIRED' OR (b.expiry_date IS NOT NULL AND b.expiry_date < CURDATE())) THEN b.product_id END) AS expired_products, "
                + "COUNT(DISTINCT CASE WHEN b.remaining_quantity > 0 AND b.batch_status = 'ACTIVE' AND b.expiry_date BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 30 DAY) THEN b.product_id END) AS near_expiry_products "
                + "FROM batches b JOIN products p ON p.product_id = b.product_id "
                + "WHERE p.is_active = TRUE";

        try (PreparedStatement ps = con.prepareStatement(batchSql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                stats.put("investedAmount", rs.getBigDecimal("invested_amount"));
                stats.put("expiredProducts", rs.getInt("expired_products"));
                stats.put("nearExpiryProducts", rs.getInt("near_expiry_products"));
            }
        }

=======
 * Aggregates high-level inventory metrics for the terminal dashboard.
 */
public class DashboardService {

    public Map<String, Object> getDashboardStats(Connection con) throws SQLException {
        Map<String, Object> stats = new HashMap<>();

        String sql = "SELECT "
                + "COUNT(*) AS total_products, "
                + "COALESCE(SUM(stock), 0) AS available_stock, "
                + "COALESCE(SUM(stock * price), 0) AS inventory_value, "
                + "COALESCE(SUM(stock * cost_price), 0) AS invested_amount, "
                + "COALESCE(SUM(CASE WHEN stock <= min_stock THEN 1 ELSE 0 END), 0) AS low_stock, "
                + "COALESCE(SUM(CASE WHEN expiry_date < CURDATE() THEN 1 ELSE 0 END), 0) AS expired, "
                + "COALESCE(SUM(CASE WHEN expiry_date BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 30 DAY) THEN 1 ELSE 0 END), 0) AS near_expiry, "
                + "COALESCE(SUM(CASE WHEN UPPER(product_condition) = 'DAMAGED' THEN 1 ELSE 0 END), 0) AS damaged "
                + "FROM products";

        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                stats.put("totalProducts", rs.getInt("total_products"));
                stats.put("availableStock", rs.getInt("available_stock"));
                stats.put("inventoryValue", rs.getBigDecimal("inventory_value"));
                stats.put("investedAmount", rs.getBigDecimal("invested_amount"));
                stats.put("lowStockProducts", rs.getInt("low_stock"));
                stats.put("expiredProducts", rs.getInt("expired"));
                stats.put("nearExpiryProducts", rs.getInt("near_expiry"));
                stats.put("damagedProducts", rs.getInt("damaged"));
            }
        }
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
        return stats;
    }
}
