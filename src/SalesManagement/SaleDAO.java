package SalesManagement;

import BatchManagement.BatchDAO;
import Database.DBConnection;
import Exceptions.InsufficientStockException;
import InventoryManagement.InventoryService;
import InventoryManagement.StockMovement;
import InventoryManagement.StockMovementDAO;
import NotificationManagement.NotificationDAO;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data access object for recording FEFO batch-allocated sales, deducting stock, and logging stock_history.
 */
public class SaleDAO {

    private static final class BatchSlice {
        final int batchId;
        final String batchNumber;
        final BigDecimal purchasePrice;
        final int remainingQuantity;

        BatchSlice(int batchId, String batchNumber, BigDecimal purchasePrice, int remainingQuantity) {
            this.batchId = batchId;
            this.batchNumber = batchNumber;
            this.purchasePrice = purchasePrice;
            this.remainingQuantity = remainingQuantity;
        }
    }

    public boolean recordSale(Sale sale) throws SQLException {
        String insertSaleSQL = "INSERT INTO sales (total_amount) VALUES (0)";
        String lockProductSQL = "SELECT product_name, price, stock, min_stock, is_active FROM products WHERE product_id = ? FOR UPDATE";
        String lockBatchesSQL = "SELECT batch_id, batch_number, purchase_price, remaining_quantity " +
                "FROM batches " +
                "WHERE product_id = ? AND batch_status = 'ACTIVE' AND remaining_quantity > 0 " +
                "AND (expiry_date IS NULL OR expiry_date >= CURDATE()) " +
                "ORDER BY expiry_date IS NULL, expiry_date ASC, batch_id ASC FOR UPDATE";
        String insertItemSQL = "INSERT INTO sale_items (sale_id, product_id, batch_id, quantity, selling_price, cost_price, subtotal) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";
        String updateBatchSQL = "UPDATE batches SET remaining_quantity = ?, batch_status = ? WHERE batch_id = ?";
        String updateStockSQL = "UPDATE products SET stock = ? WHERE product_id = ?";
        String updateTotalSQL = "UPDATE sales SET total_amount = ? WHERE sale_id = ?";

        StockMovementDAO movementDAO = new StockMovementDAO();
        NotificationDAO notificationDAO = new NotificationDAO();

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                BatchDAO.refreshExpiredBatches(con);

                int saleId;
                try (PreparedStatement ps = con.prepareStatement(insertSaleSQL, Statement.RETURN_GENERATED_KEYS)) {
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (!rs.next()) {
                            throw new SQLException("Sale ID generation failed.");
                        }
                        saleId = rs.getInt(1);
                        sale.setSaleId(saleId);
                    }
                }

                BigDecimal total = BigDecimal.ZERO;
                List<SaleItem> allocatedItems = new ArrayList<>();

                try (PreparedStatement lockPS = con.prepareStatement(lockProductSQL);
                     PreparedStatement batchLockPS = con.prepareStatement(lockBatchesSQL);
                     PreparedStatement itemPS = con.prepareStatement(insertItemSQL);
                     PreparedStatement batchUpdPS = con.prepareStatement(updateBatchSQL);
                     PreparedStatement stockPS = con.prepareStatement(updateStockSQL)) {

                    for (SaleItem requested : sale.getItems()) {
                        lockPS.setInt(1, requested.getProductId());
                        String productName;
                        BigDecimal sellingPrice;
                        int currentStock;
                        int minStock;
                        try (ResultSet rs = lockPS.executeQuery()) {
                            if (!rs.next() || !rs.getBoolean("is_active")) {
                                throw new IllegalArgumentException("Product #" + requested.getProductId() + " not found or is inactive.");
                            }
                            productName = rs.getString("product_name");
                            sellingPrice = rs.getBigDecimal("price");
                            currentStock = rs.getInt("stock");
                            minStock = rs.getInt("min_stock");
                        }

                        List<BatchSlice> sellableBatches = new ArrayList<>();
                        int totalSellable = 0;
                        batchLockPS.setInt(1, requested.getProductId());
                        try (ResultSet brs = batchLockPS.executeQuery()) {
                            while (brs.next()) {
                                int rem = brs.getInt("remaining_quantity");
                                BigDecimal cost = brs.getBigDecimal("purchase_price");
                                sellableBatches.add(new BatchSlice(
                                        brs.getInt("batch_id"),
                                        brs.getString("batch_number"),
                                        cost == null ? BigDecimal.ZERO : cost,
                                        rem
                                ));
                                totalSellable += rem;
                            }
                        }

                        if (totalSellable < requested.getQuantity()) {
                            throw new InsufficientStockException(
                                    requested.getProductId(), productName, totalSellable, requested.getQuantity());
                        }

                        int needed = requested.getQuantity();
                        int runningPhysicalStock = currentStock;

                        for (BatchSlice slice : sellableBatches) {
                            if (needed == 0) {
                                break;
                            }
                            int take = Math.min(needed, slice.remainingQuantity);
                            int newBatchRemaining = slice.remainingQuantity - take;
                            String newBatchStatus = newBatchRemaining == 0 ? "CLOSED" : "ACTIVE";
                            BigDecimal lineSubtotal = sellingPrice.multiply(BigDecimal.valueOf(take));

                            itemPS.setInt(1, saleId);
                            itemPS.setInt(2, requested.getProductId());
                            itemPS.setInt(3, slice.batchId);
                            itemPS.setInt(4, take);
                            itemPS.setBigDecimal(5, sellingPrice);
                            itemPS.setBigDecimal(6, slice.purchasePrice);
                            itemPS.setBigDecimal(7, lineSubtotal);
                            itemPS.executeUpdate();

                            batchUpdPS.setInt(1, newBatchRemaining);
                            batchUpdPS.setString(2, newBatchStatus);
                            batchUpdPS.setInt(3, slice.batchId);
                            batchUpdPS.executeUpdate();

                            int nextPhysicalStock = Math.max(0, runningPhysicalStock - take);
                            movementDAO.save(con, new StockMovement(
                                    requested.getProductId(),
                                    slice.batchId,
                                    "SALE",
                                    take,
                                    runningPhysicalStock,
                                    nextPhysicalStock,
                                    null,
                                    saleId,
                                    "Sale #" + saleId + " (Batch " + (slice.batchNumber == null ? "#" + slice.batchId : slice.batchNumber) + ")"
                            ));

                            SaleItem alloc = new SaleItem(requested.getProductId(), take);
                            alloc.setBatchId(slice.batchId);
                            alloc.setBatchNumber(slice.batchNumber);
                            alloc.setSellingPrice(sellingPrice);
                            alloc.setCostPrice(slice.purchasePrice);
                            alloc.setSubtotal(lineSubtotal);
                            allocatedItems.add(alloc);

                            total = total.add(lineSubtotal);
                            runningPhysicalStock = nextPhysicalStock;
                            needed -= take;
                        }

                        int updatedPhysicalStock = Math.max(0, currentStock - requested.getQuantity());
                        stockPS.setInt(1, updatedPhysicalStock);
                        stockPS.setInt(2, requested.getProductId());
                        stockPS.executeUpdate();

                        int remainingSellable = totalSellable - requested.getQuantity();
                        if (remainingSellable <= minStock) {
                            String alertMsg = InventoryService.buildLowStockMessage(productName, remainingSellable, minStock);
                            notificationDAO.upsertUnread(con, requested.getProductId(), "LOW_STOCK", alertMsg);
                            sale.addLowStockAlert(alertMsg);
                        }
                    }
                }

                sale.getItems().clear();
                sale.getItems().addAll(allocatedItems);

                try (PreparedStatement updTotal = con.prepareStatement(updateTotalSQL)) {
                    updTotal.setBigDecimal(1, total);
                    updTotal.setInt(2, saleId);
                    updTotal.executeUpdate();
                }
                sale.setTotalAmount(total);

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

    public List<Map<String, Object>> getRecentSales() throws SQLException {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT sale_id, sale_date, total_amount FROM sales ORDER BY sale_id DESC";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("saleId", rs.getInt("sale_id"));
                row.put("saleDate", rs.getTimestamp("sale_date"));
                row.put("totalAmount", rs.getBigDecimal("total_amount"));
                list.add(row);
            }
        }
        return list;
    }

    public List<Map<String, Object>> getSaleItems(int saleId) throws SQLException {
        List<Map<String, Object>> items = new ArrayList<>();
        String sql = "SELECT si.product_id, COALESCE(p.product_name, 'Unknown') AS product_name, "
                + "si.batch_id, b.batch_number, "
                + "si.quantity, si.selling_price, si.cost_price, si.subtotal "
                + "FROM sale_items si "
                + "LEFT JOIN products p ON si.product_id = p.product_id "
                + "LEFT JOIN batches b ON si.batch_id = b.batch_id "
                + "WHERE si.sale_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, saleId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("productId", rs.getInt("product_id"));
                    row.put("productName", rs.getString("product_name"));
                    row.put("batchId", rs.getObject("batch_id"));
                    row.put("batchNumber", rs.getString("batch_number"));
                    row.put("quantity", rs.getInt("quantity"));
                    row.put("sellingPrice", rs.getBigDecimal("selling_price"));
                    row.put("costPrice", rs.getBigDecimal("cost_price"));
                    row.put("subtotal", rs.getBigDecimal("subtotal"));
                    items.add(row);
                }
            }
        }
        return items;
    }
}
