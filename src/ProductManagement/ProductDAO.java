package ProductManagement;

import BatchManagement.BatchDAO;
import Database.DBConnection;
import InventoryManagement.InventoryService;
import InventoryManagement.StockMovement;
import InventoryManagement.StockMovementDAO;
import NotificationManagement.NotificationDAO;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProductDAO {

    private static final String SELECT =
            "SELECT p.product_id, p.product_name, p.category_id, " +
            "COALESCE(c.category_name, 'Uncategorized') AS category_name, " +
            "p.price, p.cost_price, p.stock, p.min_stock, " +
            "p.expiry_date, p.product_condition, p.barcode, p.is_perishable, p.is_active " +
            "FROM products p " +
            "LEFT JOIN categories c ON c.category_id = p.category_id";

    private Product map(ResultSet r) throws SQLException {
        Date expiry = r.getDate("expiry_date");
        return new Product(
                r.getInt("product_id"),
                r.getString("product_name"),
                r.getInt("category_id"),
                r.getString("category_name"),
                r.getBigDecimal("price"),
                r.getBigDecimal("cost_price"),
                r.getInt("stock"),
                r.getInt("min_stock"),
                expiry == null ? null : expiry.toLocalDate(),
                r.getString("product_condition"),
                r.getString("barcode"),
                r.getBoolean("is_perishable"),
                r.getBoolean("is_active")
        );
    }

    // ADD PRODUCT
    public int add(Product p) throws SQLException {
        String sql = "INSERT INTO products " +
                "(product_name, category_id, price, cost_price, stock, " +
                "min_stock, expiry_date, product_condition, barcode, is_perishable, is_active) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE)";

        String insertBatchSql = "INSERT INTO batches " +
                "(product_id, batch_number, purchase_date, expiry_date, purchase_price, " +
                "original_quantity, remaining_quantity, batch_status) " +
                "VALUES (?, ?, CURDATE(), ?, ?, ?, ?, ?)";

        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                int newId;
                try (PreparedStatement s = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    s.setString(1, p.getProductName());
                    s.setInt(2, p.getCategoryId());
                    s.setBigDecimal(3, p.getPrice());
                    s.setBigDecimal(4, p.getCostPrice());
                    s.setInt(5, p.getStock());
                    s.setInt(6, p.getMinStock());
                    if (p.getExpiryDate() == null) {
                        s.setNull(7, Types.DATE);
                    } else {
                        s.setDate(7, Date.valueOf(p.getExpiryDate()));
                    }
                    s.setString(8, p.getProductCondition());
                    if (p.getBarcode() == null) {
                        s.setNull(9, Types.VARCHAR);
                    } else {
                        s.setString(9, p.getBarcode());
                    }
                    s.setBoolean(10, p.isPerishable());
                    s.executeUpdate();

                    try (ResultSet r = s.getGeneratedKeys()) {
                        if (!r.next()) {
                            throw new SQLException("Product ID could not be generated.");
                        }
                        newId = r.getInt(1);
                    }
                }

                if (p.getStock() > 0) {
                    int batchId;
                    String status = (p.getExpiryDate() != null && p.getExpiryDate().isBefore(LocalDate.now()))
                            ? "EXPIRED" : "ACTIVE";
                    try (PreparedStatement bps = c.prepareStatement(insertBatchSql, Statement.RETURN_GENERATED_KEYS)) {
                        bps.setInt(1, newId);
                        bps.setString(2, "OPENING-" + newId);
                        if (p.getExpiryDate() == null) {
                            bps.setNull(3, Types.DATE);
                        } else {
                            bps.setDate(3, Date.valueOf(p.getExpiryDate()));
                        }
                        bps.setBigDecimal(4, p.getCostPrice());
                        bps.setInt(5, p.getStock());
                        bps.setInt(6, p.getStock());
                        bps.setString(7, status);
                        bps.executeUpdate();
                        try (ResultSet brs = bps.getGeneratedKeys()) {
                            brs.next();
                            batchId = brs.getInt(1);
                        }
                    }

                    new StockMovementDAO().save(
                            c,
                            new StockMovement(
                                    newId,
                                    batchId,
                                    "ADJUSTMENT",
                                    p.getStock(),
                                    0,
                                    p.getStock(),
                                    null,
                                    null,
                                    "Initial opening stock"
                            )
                    );
                }

                if (p.getStock() <= p.getMinStock()) {
                    new NotificationDAO().upsertUnread(
                            c,
                            newId,
                            "LOW_STOCK",
                            InventoryService.buildLowStockMessage(
                                    p.getProductName(), p.getStock(), p.getMinStock())
                    );
                }

                c.commit();
                return newId;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    // VIEW ALL ACTIVE PRODUCTS - LATEST PRODUCTS FIRST
    public List<Product> findAll() throws SQLException {
        List<Product> products = new ArrayList<>();
        String sql = SELECT + " WHERE p.is_active = TRUE ORDER BY p.product_id ASC";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql);
             ResultSet r = s.executeQuery()) {
            while (r.next()) {
                products.add(map(r));
            }
        }
        return products;
    }

    // VIEW ACTIVE PRODUCTS BY CATEGORY
    public List<Product> findByCategory(int categoryId) throws SQLException {
        List<Product> products = new ArrayList<>();
        String sql = SELECT + " WHERE p.is_active = TRUE AND p.category_id = ? ORDER BY p.product_id ASC";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setInt(1, categoryId);
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    products.add(map(r));
                }
            }
        }
        return products;
    }

    // SEARCH ACTIVE PRODUCTS (ID, BARCODE, NAME, CATEGORY)
    public List<Product> search(String query) throws SQLException {
        List<Product> products = new ArrayList<>();
        String sql = SELECT +
                " WHERE p.is_active = TRUE AND (" +
                "CAST(p.product_id AS CHAR) = ? " +
                "OR p.barcode = ? " +
                "OR p.product_name LIKE ? " +
                "OR c.category_name LIKE ?" +
                ") ORDER BY p.product_id ASC";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            String q = query == null ? "" : query.trim();
            s.setString(1, q);
            s.setString(2, q);
            s.setString(3, "%" + q + "%");
            s.setString(4, "%" + q + "%");
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    products.add(map(r));
                }
            }
        }
        return products;
    }

    // FIND ACTIVE PRODUCT BY ID
    public Optional<Product> find(int id) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement s = c.prepareStatement(SELECT + " WHERE p.product_id = ? AND p.is_active = TRUE")) {
            s.setInt(1, id);
            try (ResultSet r = s.executeQuery()) {
                return r.next() ? Optional.of(map(r)) : Optional.empty();
            }
        }
    }

    // FIND ACTIVE PRODUCT BY BARCODE
    public Optional<Product> findByBarcode(String barcode) throws SQLException {
        if (barcode == null || barcode.isBlank()) {
            return Optional.empty();
        }
        try (Connection c = DBConnection.getConnection();
             PreparedStatement s = c.prepareStatement(SELECT + " WHERE p.barcode = ? AND p.is_active = TRUE")) {
            s.setString(1, barcode.trim());
            try (ResultSet r = s.executeQuery()) {
                return r.next() ? Optional.of(map(r)) : Optional.empty();
            }
        }
    }

    public boolean existsActiveByNameAndCategory(String name, int categoryId) throws SQLException {
        String sql = "SELECT 1 FROM products WHERE is_active = TRUE AND LOWER(product_name) = LOWER(?) AND category_id = ? LIMIT 1";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, name.trim());
            s.setInt(2, categoryId);
            try (ResultSet r = s.executeQuery()) {
                return r.next();
            }
        }
    }

    /**
     * Updates product metadata without overwriting batch-managed stock, cost price, or batch expiry.
     */
    public boolean updateDetails(int id, String name, int categoryId, BigDecimal price,
                                 int minStock, String condition, String barcode, boolean perishable) throws SQLException {
        String sql = "UPDATE products SET " +
                "product_name=?, category_id=?, price=?, min_stock=?, product_condition=?, barcode=?, is_perishable=? " +
                "WHERE product_id=? AND is_active=TRUE";

        try (Connection c = DBConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, name);
            s.setInt(2, categoryId);
            s.setBigDecimal(3, price);
            s.setInt(4, minStock);
            s.setString(5, condition);
            if (barcode == null || barcode.isBlank()) {
                s.setNull(6, Types.VARCHAR);
            } else {
                s.setString(6, barcode.trim());
            }
            s.setBoolean(7, perishable);
            s.setInt(8, id);

            boolean updated = s.executeUpdate() == 1;
            if (updated) {
                new InventoryService().syncLowStockAlertForProduct(c, id);
            }
            return updated;
        }
    }

    // Compatibility overload that preserves stock/cost/expiry unless changed via dedicated operations
    public boolean update(int id, Product p) throws SQLException {
        return updateDetails(id, p.getProductName(), p.getCategoryId(), p.getPrice(),
                p.getMinStock(), p.getProductCondition(), p.getBarcode(), p.isPerishable());
    }

    // BATCH-AWARE STOCK ADJUSTMENT
    public boolean adjustStock(int productId, int newStock, String remarks) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                BatchDAO.refreshExpiredBatches(c);

                int currentStock;
                BigDecimal costPrice;
                Date productExpiry;

                try (PreparedStatement lockPs = c.prepareStatement(
                        "SELECT stock, cost_price, expiry_date FROM products " +
                        "WHERE product_id = ? AND is_active = TRUE FOR UPDATE")) {
                    lockPs.setInt(1, productId);
                    try (ResultSet rs = lockPs.executeQuery()) {
                        if (!rs.next()) {
                            c.rollback();
                            return false;
                        }
                        currentStock = rs.getInt("stock");
                        costPrice = rs.getBigDecimal("cost_price");
                        if (costPrice == null) {
                            costPrice = BigDecimal.ZERO;
                        }
                        productExpiry = rs.getDate("expiry_date");
                    }
                }

                String note = (remarks == null || remarks.isBlank())
                        ? "Manual stock adjustment"
                        : remarks.trim();
                StockMovementDAO movementDAO = new StockMovementDAO();

                if (currentStock == newStock) {
                    new InventoryService().syncLowStockAlertForProduct(c, productId);
                    c.commit();
                    return true;
                }

                if (newStock > currentStock) {
                    int delta = newStock - currentStock;
                    String insertBatchSql = "INSERT INTO batches " +
                            "(product_id, batch_number, purchase_date, expiry_date, purchase_price, " +
                            "original_quantity, remaining_quantity, batch_status) " +
                            "VALUES (?, ?, CURDATE(), ?, ?, ?, ?, 'ACTIVE')";
                    int batchId;
                    try (PreparedStatement bps = c.prepareStatement(insertBatchSql, Statement.RETURN_GENERATED_KEYS)) {
                        bps.setInt(1, productId);
                        bps.setString(2, "ADJ-" + System.currentTimeMillis());
                        if (productExpiry == null) {
                            bps.setNull(3, Types.DATE);
                        } else {
                            bps.setDate(3, productExpiry);
                        }
                        bps.setBigDecimal(4, costPrice);
                        bps.setInt(5, delta);
                        bps.setInt(6, delta);
                        bps.executeUpdate();
                        try (ResultSet brs = bps.getGeneratedKeys()) {
                            brs.next();
                            batchId = brs.getInt(1);
                        }
                    }

                    try (PreparedStatement upd = c.prepareStatement("UPDATE products SET stock = ? WHERE product_id = ?")) {
                        upd.setInt(1, newStock);
                        upd.setInt(2, productId);
                        upd.executeUpdate();
                    }

                    movementDAO.save(c, new StockMovement(
                            productId, batchId, "ADJUSTMENT", delta, currentStock, newStock, null, null, note
                    ));
                } else {
                    int toRemove = currentStock - newStock;
                    String lockBatchesSql = "SELECT batch_id, remaining_quantity, batch_status FROM batches " +
                            "WHERE product_id = ? AND remaining_quantity > 0 AND batch_status IN ('ACTIVE', 'EXPIRED') " +
                            "ORDER BY (batch_status = 'EXPIRED') DESC, expiry_date IS NULL, expiry_date ASC, batch_id ASC FOR UPDATE";

                    List<int[]> candidateBatches = new ArrayList<>();
                    List<String> candidateStatuses = new ArrayList<>();
                    int batchTotal = 0;
                    try (PreparedStatement bps = c.prepareStatement(lockBatchesSql)) {
                        bps.setInt(1, productId);
                        try (ResultSet brs = bps.executeQuery()) {
                            while (brs.next()) {
                                int bid = brs.getInt("batch_id");
                                int rem = brs.getInt("remaining_quantity");
                                candidateBatches.add(new int[]{bid, rem});
                                candidateStatuses.add(brs.getString("batch_status"));
                                batchTotal += rem;
                            }
                        }
                    }

                    if (batchTotal < toRemove) {
                        throw new IllegalArgumentException(
                                "Cannot decrease stock by " + toRemove + ": batch ledger only has " + batchTotal + " remaining unit(s).");
                    }

                    int remainingToDeduct = toRemove;
                    int runningStock = currentStock;

                    try (PreparedStatement updBatch = c.prepareStatement(
                            "UPDATE batches SET remaining_quantity = ?, batch_status = ? WHERE batch_id = ?")) {
                        for (int i = 0; i < candidateBatches.size() && remainingToDeduct > 0; i++) {
                            int bid = candidateBatches.get(i)[0];
                            int rem = candidateBatches.get(i)[1];
                            int take = Math.min(remainingToDeduct, rem);
                            int after = rem - take;
                            String status = after == 0 ? "CLOSED" : candidateStatuses.get(i);
                            updBatch.setInt(1, after);
                            updBatch.setString(2, status);
                            updBatch.setInt(3, bid);
                            updBatch.executeUpdate();

                            movementDAO.save(c, new StockMovement(
                                    productId, bid, "ADJUSTMENT", take, runningStock, runningStock - take, null, null, note
                            ));
                            runningStock -= take;
                            remainingToDeduct -= take;
                        }
                    }

                    try (PreparedStatement upd = c.prepareStatement("UPDATE products SET stock = ? WHERE product_id = ?")) {
                        upd.setInt(1, newStock);
                        upd.setInt(2, productId);
                        upd.executeUpdate();
                    }
                }

                new InventoryService().syncLowStockAlertForProduct(c, productId);
                c.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    // SOFT-DEACTIVATE PRODUCT (preserves historical purchases/sales/batches)
    public boolean delete(int id) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement s = c.prepareStatement(
                     "UPDATE products SET is_active = FALSE WHERE product_id = ? AND is_active = TRUE")) {
            s.setInt(1, id);
            return s.executeUpdate() == 1;
        }
    }
}
