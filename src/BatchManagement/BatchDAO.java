package BatchManagement;

import Database.DBConnection;
import InventoryManagement.InventoryService;
import InventoryManagement.StockMovement;
import InventoryManagement.StockMovementDAO;
import NotificationManagement.NotificationDAO;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BatchDAO {

    private Batch mapRow(ResultSet rs) throws SQLException {
        Date purchase = rs.getDate("purchase_date");
        Date expiry = rs.getDate("expiry_date");
        return new Batch(
                rs.getInt("batch_id"),
                rs.getInt("product_id"),
                rs.getString("product_name"),
                rs.getString("batch_number"),
                purchase == null ? null : purchase.toLocalDate(),
                rs.getBigDecimal("purchase_price"),
                rs.getInt("original_quantity"),
                rs.getInt("remaining_quantity"),
                expiry == null ? null : expiry.toLocalDate(),
                rs.getString("batch_status")
        );
    }

    public List<Batch> findByProduct(int productId) throws SQLException {
        String sql = "SELECT b.*, p.product_name FROM batches b " +
                "JOIN products p ON p.product_id = b.product_id " +
                "WHERE b.product_id = ? " +
                "ORDER BY b.expiry_date IS NULL, b.expiry_date ASC, b.batch_id ASC";
        List<Batch> batches = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            refreshExpiredBatches(con);
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    batches.add(mapRow(rs));
                }
            }
        }
        return batches;
    }

    public List<Batch> findExpiring(int days) throws SQLException {
        String sql = "SELECT b.*, p.product_name FROM batches b " +
                "JOIN products p ON p.product_id = b.product_id " +
                "WHERE p.is_active = TRUE AND b.remaining_quantity > 0 " +
                "AND b.batch_status IN ('ACTIVE', 'EXPIRED') " +
                "AND b.expiry_date IS NOT NULL " +
                "AND b.expiry_date <= DATE_ADD(CURDATE(), INTERVAL ? DAY) " +
                "ORDER BY b.expiry_date ASC, b.batch_id ASC";
        List<Batch> batches = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            refreshExpiredBatches(con);
            ps.setInt(1, days);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    batches.add(mapRow(rs));
                }
            }
        }
        return batches;
    }

    public List<Batch> findAllWithRemaining() throws SQLException {
        String sql = "SELECT b.*, p.product_name FROM batches b " +
                "JOIN products p ON p.product_id = b.product_id " +
                "WHERE p.is_active = TRUE AND b.remaining_quantity > 0 " +
                "ORDER BY b.expiry_date IS NULL, b.expiry_date ASC, b.batch_id ASC";
        List<Batch> batches = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            refreshExpiredBatches(con);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    batches.add(mapRow(rs));
                }
            }
        }
        return batches;
    }

    public boolean markBatchDamaged(int batchId, int damagedQty, String remarks) throws SQLException {
        String lockBatchSql = "SELECT b.product_id, b.batch_number, b.remaining_quantity, b.batch_status, " +
                "p.product_name, p.stock, p.min_stock " +
                "FROM batches b JOIN products p ON p.product_id = b.product_id " +
                "WHERE b.batch_id = ? FOR UPDATE";

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int productId;
                String batchNumber;
                int remainingQty;
                String status;
                String productName;
                int currentStock;

                try (PreparedStatement ps = con.prepareStatement(lockBatchSql)) {
                    ps.setInt(1, batchId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            con.rollback();
                            return false;
                        }
                        productId = rs.getInt("product_id");
                        batchNumber = rs.getString("batch_number");
                        remainingQty = rs.getInt("remaining_quantity");
                        status = rs.getString("batch_status");
                        productName = rs.getString("product_name");
                        currentStock = rs.getInt("stock");
                    }
                }

                if ("CLOSED".equals(status) || "DAMAGED".equals(status) || remainingQty <= 0) {
                    throw new IllegalArgumentException("Batch #" + batchId + " has no sellable/active stock to write off.");
                }
                if (damagedQty > remainingQty) {
                    throw new IllegalArgumentException("Damaged quantity (" + damagedQty + ") exceeds batch remaining quantity (" + remainingQty + ").");
                }

                int newRemaining = remainingQty - damagedQty;
                String newStatus = newRemaining == 0 ? "DAMAGED" : status;
                int newStock = Math.max(0, currentStock - damagedQty);

                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE batches SET remaining_quantity = ?, batch_status = ? WHERE batch_id = ?")) {
                    ps.setInt(1, newRemaining);
                    ps.setString(2, newStatus);
                    ps.setInt(3, batchId);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE products SET stock = ? WHERE product_id = ?")) {
                    ps.setInt(1, newStock);
                    ps.setInt(2, productId);
                    ps.executeUpdate();
                }

                String note = (remarks == null || remarks.isBlank())
                        ? "Batch write-off (" + (batchNumber == null ? "#" + batchId : batchNumber) + ")"
                        : "Damaged write-off (" + (batchNumber == null ? "#" + batchId : batchNumber) + "): " + remarks.trim();

                new StockMovementDAO().save(con, new StockMovement(
                        productId,
                        batchId,
                        "ADJUSTMENT",
                        damagedQty,
                        currentStock,
                        newStock,
                        null,
                        null,
                        note
                ));

                NotificationDAO notificationDAO = new NotificationDAO();
                notificationDAO.createIfUnreadNotExists(
                        con,
                        productId,
                        "DAMAGED",
                        productName + " batch #" + batchId + " had " + damagedQty + " unit(s) written off as damaged."
                );
                new InventoryService().syncLowStockAlertForProduct(con, productId);

                con.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    public static void refreshExpiredBatches(Connection con) throws SQLException {
        String sql = "UPDATE batches SET batch_status = 'EXPIRED' " +
                "WHERE batch_status = 'ACTIVE' AND expiry_date IS NOT NULL AND expiry_date < CURDATE()";
        try (Statement st = con.createStatement()) {
            st.executeUpdate(sql);
        }
    }
}
