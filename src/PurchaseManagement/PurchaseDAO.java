
package PurchaseManagement;

import Database.DBConnection;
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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PurchaseDAO {

    public boolean addPurchase(Purchase purchase) throws SQLException {

        String checkSupplierSQL =
                "SELECT is_active FROM suppliers WHERE supplier_id = ?";

        String duplicateInvoiceSQL =
                "SELECT 1 FROM purchases WHERE supplier_id = ? AND LOWER(invoice_number) = LOWER(?) LIMIT 1";

        String purchaseSQL =
                "INSERT INTO purchases (supplier_id, invoice_number, purchase_date, total_amount) VALUES (?, ?, ?, ?)";

        String itemSQL =
                "INSERT INTO purchase_items (purchase_id, product_id, quantity, unit_cost, batch_number, expiry_date) VALUES (?, ?, ?, ?, ?, ?)";

        String findMatchingBatchSQL =
                "SELECT batch_id, batch_number FROM batches " +
                "WHERE product_id = ? AND purchase_price = ? AND expiry_date <=> ? " +
                "AND batch_status = 'ACTIVE' ORDER BY batch_id LIMIT 1 FOR UPDATE";

        String increaseMatchingBatchSQL =
                "UPDATE batches SET original_quantity = original_quantity + ?, " +
                "remaining_quantity = remaining_quantity + ? WHERE batch_id = ?";

        String insertBatchSQL =
                "INSERT INTO batches (product_id, supplier_id, purchase_item_id, batch_number, purchase_date, expiry_date, " +
                "purchase_price, original_quantity, remaining_quantity, batch_status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        String lockProductSQL =
                "SELECT product_name, stock, min_stock, is_active FROM products WHERE product_id = ? FOR UPDATE";

        String stockSQL =
                "UPDATE products SET stock = ?, cost_price = ? WHERE product_id = ?";

        StockMovementDAO movementDAO = new StockMovementDAO();
        NotificationDAO notificationDAO = new NotificationDAO();

        try (Connection con = DBConnection.getConnection()) {

            con.setAutoCommit(false);

            try {

                try (PreparedStatement sps = con.prepareStatement(checkSupplierSQL)) {

                    sps.setInt(1, purchase.getSupplierId());

                    try (ResultSet srs = sps.executeQuery()) {

                        if (!srs.next() || !srs.getBoolean("is_active")) {
                            throw new IllegalArgumentException(
                                    "Supplier #" + purchase.getSupplierId()
                                            + " does not exist or is inactive.");
                        }
                    }
                }

                try (PreparedStatement dps = con.prepareStatement(duplicateInvoiceSQL)) {

                    dps.setInt(1, purchase.getSupplierId());
                    dps.setString(2, purchase.getInvoiceNumber().trim());

                    try (ResultSet drs = dps.executeQuery()) {

                        if (drs.next()) {
                            throw new IllegalArgumentException(
                                    "Invoice '" + purchase.getInvoiceNumber().trim()
                                            + "' already exists for supplier #"
                                            + purchase.getSupplierId() + ".");
                        }
                    }
                }

                BigDecimal total = BigDecimal.ZERO;

                for (PurchaseItem item : purchase.getItems()) {
                    total = total.add(item.getSubtotal());
                }

                purchase.setTotalAmount(total);

                int purchaseId;

                try (PreparedStatement ps = con.prepareStatement(
                        purchaseSQL, Statement.RETURN_GENERATED_KEYS)) {

                    ps.setInt(1, purchase.getSupplierId());
                    ps.setString(2, purchase.getInvoiceNumber().trim());
                    ps.setDate(3, java.sql.Date.valueOf(purchase.getPurchaseDate()));
                    ps.setBigDecimal(4, total);

                    ps.executeUpdate();

                    try (ResultSet rs = ps.getGeneratedKeys()) {

                        if (!rs.next()) {
                            throw new SQLException("Purchase ID generation failed.");
                        }

                        purchaseId = rs.getInt(1);
                        purchase.setPurchaseId(purchaseId);
                    }
                }

                try (
                        PreparedStatement itemPS = con.prepareStatement(
                                itemSQL, Statement.RETURN_GENERATED_KEYS);

                        PreparedStatement findBatchPS =
                                con.prepareStatement(findMatchingBatchSQL);

                        PreparedStatement increaseBatchPS =
                                con.prepareStatement(increaseMatchingBatchSQL);

                        PreparedStatement batchPS = con.prepareStatement(
                                insertBatchSQL, Statement.RETURN_GENERATED_KEYS);

                        PreparedStatement lockPS =
                                con.prepareStatement(lockProductSQL);

                        PreparedStatement stockPS =
                                con.prepareStatement(stockSQL)
                ) {

                    int purchaseLineNumber = 0;

                    for (PurchaseItem item : purchase.getItems()) {

                        purchaseLineNumber++;

                        lockPS.setInt(1, item.getProductId());

                        String productName;
                        int previousStock;

                        try (ResultSet prs = lockPS.executeQuery()) {

                            if (!prs.next() || !prs.getBoolean("is_active")) {
                                throw new IllegalArgumentException(
                                        "Product #" + item.getProductId()
                                                + " not found or is inactive.");
                            }

                            productName = prs.getString("product_name");
                            previousStock = prs.getInt("stock");
                        }

                        int updatedStock = previousStock + item.getQuantity();

                        String resolvedBatchNo =
                                (item.getBatchNumber() == null
                                        || item.getBatchNumber().isBlank())
                                        ? "PUR-" + purchaseId + "-"
                                        + item.getProductId() + "-"
                                        + purchaseLineNumber
                                        : item.getBatchNumber().trim();

                        itemPS.setInt(1, purchaseId);
                        itemPS.setInt(2, item.getProductId());
                        itemPS.setInt(3, item.getQuantity());
                        itemPS.setBigDecimal(4, item.getUnitCost());
                        itemPS.setString(5, resolvedBatchNo);

                        if (item.getExpiryDate() == null) {
                            itemPS.setNull(6, Types.DATE);
                        } else {
                            itemPS.setDate(
                                    6, java.sql.Date.valueOf(item.getExpiryDate()));
                        }

                        itemPS.executeUpdate();

                        int purchaseItemId;

                        try (ResultSet irs = itemPS.getGeneratedKeys()) {

                            if (!irs.next()) {
                                throw new SQLException(
                                        "Purchase item ID generation failed.");
                            }

                            purchaseItemId = irs.getInt(1);
                        }

                        String batchStatus =
                                (item.getExpiryDate() != null
                                        && item.getExpiryDate().isBefore(LocalDate.now()))
                                        ? "EXPIRED" : "ACTIVE";

                        findBatchPS.setInt(1, item.getProductId());
                        findBatchPS.setBigDecimal(2, item.getUnitCost());

                        if (item.getExpiryDate() == null) {
                            findBatchPS.setNull(3, Types.DATE);
                        } else {
                            findBatchPS.setDate(
                                    3, java.sql.Date.valueOf(item.getExpiryDate()));
                        }

                        int batchId;
                        String actualBatchNo;

                        try (ResultSet matching = findBatchPS.executeQuery()) {

                            if (matching.next()) {

                                batchId = matching.getInt("batch_id");
                                actualBatchNo = matching.getString("batch_number");

                                increaseBatchPS.setInt(1, item.getQuantity());
                                increaseBatchPS.setInt(2, item.getQuantity());
                                increaseBatchPS.setInt(3, batchId);

                                increaseBatchPS.executeUpdate();

                            } else {

                                batchPS.setInt(1, item.getProductId());
                                batchPS.setInt(2, purchase.getSupplierId());
                                batchPS.setInt(3, purchaseItemId);
                                batchPS.setString(4, resolvedBatchNo);

                                batchPS.setDate(
                                        5, java.sql.Date.valueOf(purchase.getPurchaseDate()));

                                if (item.getExpiryDate() == null) {
                                    batchPS.setNull(6, Types.DATE);
                                } else {
                                    batchPS.setDate(
                                            6, java.sql.Date.valueOf(item.getExpiryDate()));
                                }

                                batchPS.setBigDecimal(7, item.getUnitCost());
                                batchPS.setInt(8, item.getQuantity());
                                batchPS.setInt(9, item.getQuantity());
                                batchPS.setString(10, batchStatus);

                                batchPS.executeUpdate();

                                try (ResultSet brs = batchPS.getGeneratedKeys()) {

                                    if (!brs.next()) {
                                        throw new SQLException("Batch ID generation failed.");
                                    }

                                    batchId = brs.getInt(1);
                                }

                                actualBatchNo = resolvedBatchNo;
                            }
                        }

                        stockPS.setInt(1, updatedStock);
                        stockPS.setBigDecimal(2, item.getUnitCost());
                        stockPS.setInt(3, item.getProductId());

                        stockPS.executeUpdate();

                        movementDAO.save(con, new StockMovement(
                                item.getProductId(),
                                batchId,
                                "PURCHASE",
                                item.getQuantity(),
                                previousStock,
                                updatedStock,
                                purchaseId,
                                null,
                                "Purchase Invoice: "
                                        + purchase.getInvoiceNumber().trim()
                                        + " (Batch " + actualBatchNo + ")"
                        ));

                        new InventoryService().syncLowStockAlertForProduct(
                                con, item.getProductId());

                        if ("EXPIRED".equals(batchStatus)) {

                            notificationDAO.createIfUnreadNotExists(
                                    con,
                                    item.getProductId(),
                                    "EXPIRED",
                                    productName + " batch " + actualBatchNo
                                            + " is already expired ("
                                            + item.getExpiryDate() + ")."
                            );
                        }
                    }
                }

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

    public List<Map<String, Object>> getRecentPurchases() throws SQLException {

        List<Map<String, Object>> list = new ArrayList<>();

        String sql =
                "SELECT pu.purchase_id, pu.supplier_id, " +
                "COALESCE(s.supplier_name, 'Unknown') AS supplier_name, " +
                "pu.invoice_number, pu.purchase_date, pu.total_amount " +
                "FROM purchases pu " +
                "LEFT JOIN suppliers s ON pu.supplier_id = s.supplier_id " +
                "ORDER BY pu.purchase_id DESC";

        try (
                Connection con = DBConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()
        ) {

            while (rs.next()) {

                Map<String, Object> row = new HashMap<>();

                row.put("purchaseId", rs.getInt("purchase_id"));
                row.put("supplierId", rs.getInt("supplier_id"));
                row.put("supplierName", rs.getString("supplier_name"));
                row.put("invoiceNumber", rs.getString("invoice_number"));
                row.put("purchaseDate", rs.getDate("purchase_date"));
                row.put("totalAmount", rs.getBigDecimal("total_amount"));

                list.add(row);
            }
        }

        return list;
    }

    public List<Map<String, Object>> getPurchaseItems(int purchaseId)
            throws SQLException {

        List<Map<String, Object>> items = new ArrayList<>();

        String sql =
                "SELECT pi.product_id, " +
                "COALESCE(p.product_name, 'Unknown') AS product_name, " +
                "pi.quantity, pi.unit_cost, pi.batch_number, pi.expiry_date, " +
                "b.batch_id, b.remaining_quantity, b.batch_status " +
                "FROM purchase_items pi " +
                "LEFT JOIN products p ON pi.product_id = p.product_id " +
                "LEFT JOIN batches b ON b.purchase_item_id = pi.purchase_item_id " +
                "WHERE pi.purchase_id = ?";

        try (
                Connection con = DBConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)
        ) {

            ps.setInt(1, purchaseId);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Map<String, Object> row = new HashMap<>();

                    row.put("productId", rs.getInt("product_id"));
                    row.put("productName", rs.getString("product_name"));
                    row.put("quantity", rs.getInt("quantity"));
                    row.put("unitCost", rs.getBigDecimal("unit_cost"));
                    row.put("batchNumber", rs.getString("batch_number"));
                    row.put("expiryDate", rs.getDate("expiry_date"));
                    row.put("batchId", rs.getObject("batch_id"));
                    row.put("remainingQuantity",
                            rs.getObject("remaining_quantity"));
                    row.put("batchStatus", rs.getString("batch_status"));

                    items.add(row);
                }
            }
        }

        return items;
    }
}
