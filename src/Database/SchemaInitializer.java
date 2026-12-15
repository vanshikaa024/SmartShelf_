package Database;

import BatchManagement.BatchDAO;
import InventoryManagement.InventoryService;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Ensures the connected SmartShelf database has all required batch, soft-delete,
 * and platform tables/columns, creates opening batches for legacy stock, and seeds
 * showcase transactions when no purchases/sales exist yet.
 */
public final class SchemaInitializer {

    private static volatile boolean initialized = false;

    private SchemaInitializer() {
    }

    public static synchronized void ensureSchema(Connection con) throws SQLException {
        if (initialized) {
            return;
        }

        ensureColumn(con, "products", "barcode",
                "ALTER TABLE products ADD COLUMN barcode VARCHAR(100) NULL UNIQUE");
        ensureColumn(con, "products", "is_perishable",
                "ALTER TABLE products ADD COLUMN is_perishable BOOLEAN NOT NULL DEFAULT FALSE");
        ensureColumn(con, "products", "is_active",
                "ALTER TABLE products ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE");
        ensureColumn(con, "suppliers", "is_active",
                "ALTER TABLE suppliers ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE");

        try (Statement st = con.createStatement()) {
            st.execute("""
                    CREATE TABLE IF NOT EXISTS batches (
                        batch_id INT PRIMARY KEY AUTO_INCREMENT,
                        product_id INT NOT NULL,
                        supplier_id INT NULL,
                        purchase_item_id INT NULL,
                        batch_number VARCHAR(100),
                        purchase_date DATE NOT NULL,
                        expiry_date DATE NULL,
                        purchase_price DECIMAL(10,2) NOT NULL,
                        original_quantity INT NOT NULL,
                        remaining_quantity INT NOT NULL,
                        batch_status ENUM('ACTIVE','DAMAGED','EXPIRED','CLOSED') NOT NULL DEFAULT 'ACTIVE',
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        FOREIGN KEY (product_id) REFERENCES products(product_id),
                        FOREIGN KEY (supplier_id) REFERENCES suppliers(supplier_id),
                        FOREIGN KEY (purchase_item_id) REFERENCES purchase_items(purchase_item_id),
                        CHECK (purchase_price >= 0),
                        CHECK (original_quantity > 0),
                        CHECK (remaining_quantity >= 0 AND remaining_quantity <= original_quantity)
                    )
                    """);

            st.execute("""
                    CREATE TABLE IF NOT EXISTS shops (
                        shop_id INT PRIMARY KEY AUTO_INCREMENT,
                        shop_name VARCHAR(150) NOT NULL,
                        status ENUM('ACTIVE', 'SUSPENDED') NOT NULL DEFAULT 'ACTIVE',
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                    )
                    """);

            st.execute("""
                    CREATE TABLE IF NOT EXISTS developer_accounts (
                        developer_id INT PRIMARY KEY AUTO_INCREMENT,
                        username VARCHAR(50) NOT NULL UNIQUE,
                        password_hash VARCHAR(255) NOT NULL,
                        status BOOLEAN NOT NULL DEFAULT TRUE,
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                    )
                    """);

            st.execute("""
                    CREATE TABLE IF NOT EXISTS shop_users (
                        id INT PRIMARY KEY AUTO_INCREMENT,
                        shop_id INT NOT NULL,
                        user_id INT NOT NULL,
                        role ENUM('OWNER', 'ADMIN', 'STAFF') NOT NULL,
                        status BOOLEAN NOT NULL DEFAULT TRUE,
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        UNIQUE KEY unique_shop_user (shop_id, user_id),
                        FOREIGN KEY (shop_id) REFERENCES shops(shop_id),
                        FOREIGN KEY (user_id) REFERENCES users(user_id)
                    )
                    """);

            st.execute("""
                    CREATE TABLE IF NOT EXISTS audit_logs (
                        log_id BIGINT PRIMARY KEY AUTO_INCREMENT,
                        actor_type VARCHAR(20) NOT NULL,
                        actor_id INT NOT NULL,
                        shop_id INT NULL,
                        action VARCHAR(100) NOT NULL,
                        details VARCHAR(500),
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        FOREIGN KEY (shop_id) REFERENCES shops(shop_id)
                    )
                    """);
        }

        ensureColumn(con, "sale_items", "batch_id",
                "ALTER TABLE sale_items ADD COLUMN batch_id INT NULL");
        ensureForeignKey(con, "sale_items", "fk_sale_items_batch",
                "ALTER TABLE sale_items ADD CONSTRAINT fk_sale_items_batch FOREIGN KEY (batch_id) REFERENCES batches(batch_id)");
        ensureColumn(con, "stock_history", "batch_id",
                "ALTER TABLE stock_history ADD COLUMN batch_id INT NULL");

        ensureIndex(con, "batches", "idx_batch_product_expiry",
                "CREATE INDEX idx_batch_product_expiry ON batches(product_id, expiry_date, remaining_quantity)");
        ensureIndex(con, "batches", "idx_batch_number",
                "CREATE INDEX idx_batch_number ON batches(batch_number)");

        seedShowcaseDataIfEmpty(con);
        BatchDAO.refreshExpiredBatches(con);

        initialized = true;
    }

    private static void seedShowcaseDataIfEmpty(Connection con) throws SQLException {
        boolean oldAutoCommit = con.getAutoCommit();
        con.setAutoCommit(false);
        try {
            // 1. Ensure standard categories exist
            String[] defaultCategories = {
                    "Food", "Beverages", "Stationery", "Dairy",
                    "Snacks", "Personal Care", "Household", "Staples"
            };
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT IGNORE INTO categories (category_name) VALUES (?)")) {
                for (String cat : defaultCategories) {
                    ps.setString(1, cat);
                    ps.executeUpdate();
                }
            }

            // 2. Ensure at least 3 active suppliers exist
            List<Integer> supplierIds = getActiveSupplierIds(con);
            if (supplierIds.isEmpty()) {
                insertSupplier(con, "Metro Wholesale Traders", "9815011223", "metro@traders.in", "Industrial Area Phase 1, Chandigarh");
                insertSupplier(con, "FreshDairy Distributors", "9876543210", "orders@freshdairy.in", "Sector 26 Grain Market, Chandigarh");
                insertSupplier(con, "Apex Stationery & Supplies", "9988776655", "sales@apexsupplies.in", "Phase 7, Mohali");
                supplierIds = getActiveSupplierIds(con);
            }

            // 3. Ensure full 30-product catalog exists (idempotent by product_name)
            seedCatalogProducts(con);

            // 4. Preserve any pre-existing stock as LEGACY-OPENING batches
            try (Statement st = con.createStatement()) {
                st.execute("""
                        INSERT INTO batches
                        (product_id, batch_number, purchase_date, expiry_date, purchase_price,
                         original_quantity, remaining_quantity, batch_status)
                        SELECT
                            p.product_id,
                            CONCAT('OPENING-', p.product_id),
                            CURDATE(),
                            p.expiry_date,
                            COALESCE(p.cost_price, 0.00),
                            p.stock,
                            p.stock,
                            CASE
                                WHEN p.expiry_date IS NOT NULL AND p.expiry_date < CURDATE() THEN 'EXPIRED'
                                ELSE 'ACTIVE'
                            END
                        FROM products p
                        WHERE p.stock > 0
                          AND NOT EXISTS (SELECT 1 FROM batches b WHERE b.product_id = p.product_id)
                        """);
            }

            // 5. Populate realistic showcase purchases, FEFO sales, expired/near-expiry/damaged batches & notifications
            // ONLY if no purchases and no sales exist yet.
            if (countRows(con, "purchases") == 0 && countRows(con, "sales") == 0) {
                seedDemoTransactions(con, supplierIds);
            }

            con.commit();
        } catch (SQLException | RuntimeException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(oldAutoCommit);
        }
    }

    private static void seedCatalogProducts(Connection con) throws SQLException {
        Object[][] catalog = {
                {"Maggi", "Food", "14.00", "10.00", 3, 10, LocalDate.now().plusDays(180), "Good", "890105800001", true},
                {"Parle-G", "Food", "10.00", "7.00", 25, 5, LocalDate.now().plusDays(150), "Good", "890106300002", true},
                {"Electronic Mouse", "Stationery", "4000.00", "3000.00", 3, 1, LocalDate.now().plusYears(3), "Good", "890200100003", false},
                {"Notebook", "Stationery", "50.00", "30.00", 40, 10, null, "Good", "890200200004", false},
                {"Sunfeast Yippee Noodles", "Food", "15.00", "11.00", 32, 10, LocalDate.now().plusDays(240), "Good", "890172500005", true},
                {"Knorr Tomato Soup", "Food", "55.00", "45.00", 6, 8, LocalDate.now().plusDays(200), "Good", "890103000006", true},
                {"MTR Ready-to-Eat Pulao", "Food", "120.00", "98.00", 0, 5, LocalDate.now().plusDays(190), "Good", "890104200007", true},
                {"Kissan Mixed Fruit Jam", "Food", "165.00", "135.00", 14, 5, LocalDate.now().plusDays(280), "Good", "890103000008", true},
                {"Coca-Cola 750ml", "Beverages", "40.00", "32.00", 24, 8, LocalDate.now().plusDays(190), "Good", "890176400009", true},
                {"Pepsi 750ml", "Beverages", "40.00", "32.00", 18, 8, LocalDate.now().plusDays(190), "Good", "890149100010", true},
                {"Sprite 750ml", "Beverages", "40.00", "32.00", 28, 8, LocalDate.now().plusDays(190), "Good", "890176400011", true},
                {"Frooti 600ml", "Beverages", "30.00", "24.00", 40, 10, LocalDate.now().plusDays(140), "Good", "890180800012", true},
                {"Real Mango Juice 1L", "Beverages", "110.00", "90.00", 12, 5, LocalDate.now().plusDays(140), "Good", "890188500013", true},
                {"Red Label Tea 500g", "Beverages", "260.00", "220.00", 15, 5, LocalDate.now().plusDays(365), "Good", "890103000014", true},
                {"Nescafe Classic Coffee 90g", "Beverages", "310.00", "260.00", 4, 6, LocalDate.now().plusDays(400), "Good", "890105800015", true},
                {"Classmate Ball Pen Pack", "Stationery", "60.00", "42.00", 50, 15, null, "Good", "890251700016", false},
                {"A4 Printing Paper Ream", "Stationery", "320.00", "260.00", 9, 5, null, "Good", "890400100017", false},
                {"Amul Taaza Milk 1L", "Dairy", "72.00", "64.00", 4, 10, LocalDate.now().plusDays(6), "Good", "890126200018", true},
                {"Amul Butter 100g", "Dairy", "60.00", "52.00", 15, 5, LocalDate.now().plusDays(14), "Good", "890126200019", true},
                {"Amul Cheese Slices", "Dairy", "145.00", "125.00", 8, 5, LocalDate.now().plusDays(25), "Good", "890126200020", true},
                {"Lays Classic Salted", "Snacks", "20.00", "16.00", 45, 10, LocalDate.now().plusDays(160), "Good", "890149100021", true},
                {"Kurkure Masala Munch", "Snacks", "20.00", "16.00", 30, 10, LocalDate.now().plusDays(160), "Good", "890149100022", true},
                {"Haldiram Aloo Bhujia", "Snacks", "50.00", "42.00", 3, 8, LocalDate.now().plusDays(200), "Good", "890406300023", true},
                {"Britannia Good Day", "Snacks", "30.00", "24.00", 35, 10, LocalDate.now().plusDays(180), "Good", "890106300024", true},
                {"Dove Cream Beauty Bar", "Personal Care", "55.00", "45.00", 20, 6, null, "Good", "890103000025", false},
                {"Colgate Strong Teeth 200g", "Personal Care", "115.00", "95.00", 12, 5, null, "Good", "890131400026", false},
                {"Surf Excel Easy Wash 1kg", "Household", "135.00", "112.00", 18, 6, null, "Good", "890103000027", false},
                {"Harpic Power Plus 500ml", "Household", "105.00", "88.00", 9, 5, null, "Good", "890139600028", false},
                {"Aashirvaad Atta 5kg", "Staples", "260.00", "232.00", 18, 6, null, "Good", "890172500029", true},
                {"Tata Salt 1kg", "Staples", "28.00", "22.00", 50, 15, null, "Good", "890404300030", false}
        };

        for (Object[] row : catalog) {
            String name = (String) row[0];
            String categoryName = (String) row[1];
            BigDecimal price = new BigDecimal((String) row[2]);
            BigDecimal cost = new BigDecimal((String) row[3]);
            int stock = (Integer) row[4];
            int minStock = (Integer) row[5];
            LocalDate expiry = (LocalDate) row[6];
            String condition = (String) row[7];
            String barcode = (String) row[8];
            boolean perishable = (Boolean) row[9];

            Integer existingId = findProductIdByName(con, name);
            if (existingId != null) {
                try (PreparedStatement ups = con.prepareStatement(
                        "UPDATE products SET barcode = COALESCE(barcode, ?), is_perishable = ? " +
                        "WHERE product_id = ? AND NOT EXISTS (SELECT 1 FROM (SELECT product_id FROM products WHERE barcode = ?) x)")) {
                    ups.setString(1, barcode);
                    ups.setBoolean(2, perishable);
                    ups.setInt(3, existingId);
                    ups.setString(4, barcode);
                    ups.executeUpdate();
                }
                continue;
            }

            int categoryId = findCategoryIdByName(con, categoryName);
            try (PreparedStatement ins = con.prepareStatement(
                    "INSERT INTO products (product_name, category_id, price, cost_price, stock, min_stock, expiry_date, product_condition, barcode, is_perishable, is_active) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE)")) {
                ins.setString(1, name);
                ins.setInt(2, categoryId);
                ins.setBigDecimal(3, price);
                ins.setBigDecimal(4, cost);
                ins.setInt(5, stock);
                ins.setInt(6, minStock);
                if (expiry == null) {
                    ins.setNull(7, Types.DATE);
                } else {
                    ins.setDate(7, Date.valueOf(expiry));
                }
                ins.setString(8, condition);
                ins.setString(9, barcode);
                ins.setBoolean(10, perishable);
                ins.executeUpdate();
            }
        }
    }

    private static void seedDemoTransactions(Connection con, List<Integer> supplierIds) throws SQLException {
        int sup1 = supplierIds.get(0);
        int sup2 = supplierIds.size() > 1 ? supplierIds.get(1) : sup1;

        int maggiId = requireProductId(con, "Maggi");
        int parleId = requireProductId(con, "Parle-G");
        int mouseId = requireProductId(con, "Electronic Mouse");
        int notebookId = requireProductId(con, "Notebook");
        int cokeId = requireProductId(con, "Coca-Cola 750ml");
        int laysId = requireProductId(con, "Lays Classic Salted");
        int milkId = requireProductId(con, "Amul Taaza Milk 1L");
        int butterId = requireProductId(con, "Amul Butter 100g");
        int soupId = requireProductId(con, "Knorr Tomato Soup");

        LocalDate today = LocalDate.now();

        // Purchase 1 (12 days ago) - includes an expired milk batch and a near-expiry butter batch
        int p1 = insertPurchaseHeader(con, sup1, "SS-DEMO-INV-101", today.minusDays(12), new BigDecimal("1668.00"));
        int bMaggi1 = addPurchaseBatch(con, p1, sup1, maggiId, 30, new BigDecimal("9.50"), "MGG-26A", today.minusDays(12), today.plusDays(120), 30, "ACTIVE");
        int bParle1 = addPurchaseBatch(con, p1, sup1, parleId, 40, new BigDecimal("6.50"), "PRL-26A", today.minusDays(12), today.plusDays(140), 40, "ACTIVE");
        addPurchaseBatch(con, p1, sup1, milkId, 2, new BigDecimal("61.50"), "MLK-EXP-01", today.minusDays(12), today.minusDays(2), 2, "EXPIRED");
        int bButter1 = addPurchaseBatch(con, p1, sup1, butterId, 20, new BigDecimal("50.00"), "BTR-NEAR-01", today.minusDays(12), today.plusDays(10), 20, "ACTIVE");

        // Purchase 2 (4 days ago) - second Maggi batch at different cost + Coke + Lays + fresh milk
        int p2 = insertPurchaseHeader(con, sup2, "SS-DEMO-INV-102", today.minusDays(4), new BigDecimal("2108.00"));
        int bMaggi2 = addPurchaseBatch(con, p2, sup2, maggiId, 20, new BigDecimal("11.00"), "MGG-26B", today.minusDays(4), today.plusDays(260), 20, "ACTIVE");
        addPurchaseBatch(con, p2, sup2, milkId, 10, new BigDecimal("64.00"), "MLK-FRESH-02", today.minusDays(4), today.plusDays(7), 10, "ACTIVE");
        int bCoke1 = addPurchaseBatch(con, p2, sup2, cokeId, 24, new BigDecimal("32.00"), "COKE-26A", today.minusDays(4), today.plusDays(180), 24, "ACTIVE");
        int bLays1 = addPurchaseBatch(con, p2, sup2, laysId, 30, new BigDecimal("16.00"), "LAYS-26A", today.minusDays(4), today.plusDays(150), 30, "ACTIVE");

        // Create 1 damaged batch showcase on Knorr Tomato Soup
        int bSoupDamaged = insertCustomBatch(con, soupId, "SOUP-DMG-01", today.minusDays(3), today.plusDays(90),
                new BigDecimal("45.00"), 2, 0, "DAMAGED");
        insertStockHistory(con, soupId, bSoupDamaged, "ADJUSTMENT", 2, 8, 6, null, null,
                "Damaged carton write-off (Batch SOUP-DMG-01)", Timestamp.valueOf(LocalDateTime.now().minusDays(2)));

        // Demo Sale 1 (5 days ago): Maggi 15 from MGG-26A, Parle-G 20 from PRL-26A
        int s1 = insertSaleHeader(con, LocalDateTime.now().minusDays(5), new BigDecimal("410.00"));
        recordDemoSaleLine(con, s1, maggiId, bMaggi1, 15, new BigDecimal("14.00"), new BigDecimal("9.50"), LocalDateTime.now().minusDays(5));
        recordDemoSaleLine(con, s1, parleId, bParle1, 20, new BigDecimal("10.00"), new BigDecimal("6.50"), LocalDateTime.now().minusDays(5));

        // Demo Sale 2 (2 days ago): Coke 10, Lays 15, Notebook 8
        int bNotebookOpen = findFirstActiveBatchId(con, notebookId);
        int s2 = insertSaleHeader(con, LocalDateTime.now().minusDays(2), new BigDecimal("1100.00"));
        recordDemoSaleLine(con, s2, cokeId, bCoke1, 10, new BigDecimal("40.00"), new BigDecimal("32.00"), LocalDateTime.now().minusDays(2));
        recordDemoSaleLine(con, s2, laysId, bLays1, 15, new BigDecimal("20.00"), new BigDecimal("16.00"), LocalDateTime.now().minusDays(2));
        recordDemoSaleLine(con, s2, notebookId, bNotebookOpen, 8, new BigDecimal("50.00"), new BigDecimal("30.00"), LocalDateTime.now().minusDays(2));

        // Demo Sale 3 (today): Maggi 18 spanning MGG-26A (15) + MGG-26B (3), Butter 5, Mouse 1
        int bMouseOpen = findFirstActiveBatchId(con, mouseId);
        int s3 = insertSaleHeader(con, LocalDateTime.now(), new BigDecimal("4552.00"));
        recordDemoSaleLine(con, s3, maggiId, bMaggi1, 15, new BigDecimal("14.00"), new BigDecimal("9.50"), LocalDateTime.now());
        recordDemoSaleLine(con, s3, maggiId, bMaggi2, 3, new BigDecimal("14.00"), new BigDecimal("11.00"), LocalDateTime.now());
        recordDemoSaleLine(con, s3, butterId, bButter1, 5, new BigDecimal("60.00"), new BigDecimal("50.00"), LocalDateTime.now());
        recordDemoSaleLine(con, s3, mouseId, bMouseOpen, 1, new BigDecimal("4000.00"), new BigDecimal("3000.00"), LocalDateTime.now());

        // Sync product stock column with remaining batch quantities
        try (Statement st = con.createStatement()) {
            st.execute("""
                    UPDATE products p
                    SET p.stock = COALESCE((
                        SELECT SUM(b.remaining_quantity)
                        FROM batches b
                        WHERE b.product_id = p.product_id
                    ), 0)
                    """);
        }

        // Generate all unread alerts (Low Stock, Expired, Near-Expiry, Damaged)
        new InventoryService().generateNotifications(con, 30);
    }

    private static int insertPurchaseHeader(Connection con, int supplierId, String invoice, LocalDate date, BigDecimal total) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO purchases (supplier_id, invoice_number, purchase_date, total_amount) VALUES (?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, supplierId);
            ps.setString(2, invoice);
            ps.setDate(3, Date.valueOf(date));
            ps.setBigDecimal(4, total);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static int addPurchaseBatch(Connection con, int purchaseId, int supplierId, int productId,
                                        int qty, BigDecimal unitCost, String batchNo,
                                        LocalDate purchaseDate, LocalDate expiryDate,
                                        int initialRemaining, String status) throws SQLException {
        int purchaseItemId;
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO purchase_items (purchase_id, product_id, quantity, unit_cost, batch_number, expiry_date) VALUES (?, ?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, purchaseId);
            ps.setInt(2, productId);
            ps.setInt(3, qty);
            ps.setBigDecimal(4, unitCost);
            ps.setString(5, batchNo);
            ps.setDate(6, Date.valueOf(expiryDate));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                purchaseItemId = rs.getInt(1);
            }
        }

        int batchId;
        try (PreparedStatement bps = con.prepareStatement(
                "INSERT INTO batches (product_id, supplier_id, purchase_item_id, batch_number, purchase_date, expiry_date, " +
                "purchase_price, original_quantity, remaining_quantity, batch_status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            bps.setInt(1, productId);
            bps.setInt(2, supplierId);
            bps.setInt(3, purchaseItemId);
            bps.setString(4, batchNo);
            bps.setDate(5, Date.valueOf(purchaseDate));
            bps.setDate(6, Date.valueOf(expiryDate));
            bps.setBigDecimal(7, unitCost);
            bps.setInt(8, qty);
            bps.setInt(9, initialRemaining);
            bps.setString(10, status);
            bps.executeUpdate();
            try (ResultSet rs = bps.getGeneratedKeys()) {
                rs.next();
                batchId = rs.getInt(1);
            }
        }

        int prevStock = getProductStock(con, productId);
        int nextStock = prevStock + qty;
        try (PreparedStatement ups = con.prepareStatement("UPDATE products SET stock = ? WHERE product_id = ?")) {
            ups.setInt(1, nextStock);
            ups.setInt(2, productId);
            ups.executeUpdate();
        }

        insertStockHistory(con, productId, batchId, "PURCHASE", qty, prevStock, nextStock,
                purchaseId, null, "Purchase Invoice: " + batchNo, Timestamp.valueOf(purchaseDate.atTime(10, 30)));
        return batchId;
    }

    private static int insertCustomBatch(Connection con, int productId, String batchNo,
                                         LocalDate purchaseDate, LocalDate expiryDate,
                                         BigDecimal cost, int originalQty, int remainingQty, String status) throws SQLException {
        try (PreparedStatement bps = con.prepareStatement(
                "INSERT INTO batches (product_id, batch_number, purchase_date, expiry_date, purchase_price, " +
                "original_quantity, remaining_quantity, batch_status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            bps.setInt(1, productId);
            bps.setString(2, batchNo);
            bps.setDate(3, Date.valueOf(purchaseDate));
            if (expiryDate == null) {
                bps.setNull(4, Types.DATE);
            } else {
                bps.setDate(4, Date.valueOf(expiryDate));
            }
            bps.setBigDecimal(5, cost);
            bps.setInt(6, originalQty);
            bps.setInt(7, remainingQty);
            bps.setString(8, status);
            bps.executeUpdate();
            try (ResultSet rs = bps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static int insertSaleHeader(Connection con, LocalDateTime when, BigDecimal total) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO sales (sale_date, total_amount) VALUES (?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setTimestamp(1, Timestamp.valueOf(when));
            ps.setBigDecimal(2, total);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static void recordDemoSaleLine(Connection con, int saleId, int productId, int batchId,
                                           int qty, BigDecimal sellingPrice, BigDecimal costPrice,
                                           LocalDateTime when) throws SQLException {
        BigDecimal subtotal = sellingPrice.multiply(BigDecimal.valueOf(qty));
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO sale_items (sale_id, product_id, batch_id, quantity, selling_price, cost_price, subtotal) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            ps.setInt(1, saleId);
            ps.setInt(2, productId);
            ps.setInt(3, batchId);
            ps.setInt(4, qty);
            ps.setBigDecimal(5, sellingPrice);
            ps.setBigDecimal(6, costPrice);
            ps.setBigDecimal(7, subtotal);
            ps.executeUpdate();
        }

        try (PreparedStatement bps = con.prepareStatement(
                "UPDATE batches SET remaining_quantity = remaining_quantity - ?, " +
                "batch_status = CASE WHEN remaining_quantity = 0 THEN 'CLOSED' ELSE batch_status END " +
                "WHERE batch_id = ? AND remaining_quantity >= ?")) {
            bps.setInt(1, qty);
            bps.setInt(2, batchId);
            bps.setInt(3, qty);
            bps.executeUpdate();
        }

        int prevStock = getProductStock(con, productId);
        int nextStock = Math.max(0, prevStock - qty);
        try (PreparedStatement ups = con.prepareStatement("UPDATE products SET stock = ? WHERE product_id = ?")) {
            ups.setInt(1, nextStock);
            ups.setInt(2, productId);
            ups.executeUpdate();
        }

        insertStockHistory(con, productId, batchId, "SALE", qty, prevStock, nextStock,
                null, saleId, "Sale #" + saleId, Timestamp.valueOf(when));
    }

    private static void insertStockHistory(Connection con, int productId, Integer batchId, String type,
                                           int qty, int prevStock, int updatedStock,
                                           Integer purchaseId, Integer saleId, String remarks,
                                           Timestamp createdAt) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO stock_history (product_id, batch_id, transaction_type, quantity, previous_stock, updated_stock, purchase_id, sale_id, remarks, created_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setInt(1, productId);
            if (batchId == null) {
                ps.setNull(2, Types.INTEGER);
            } else {
                ps.setInt(2, batchId);
            }
            ps.setString(3, type);
            ps.setInt(4, qty);
            ps.setInt(5, prevStock);
            ps.setInt(6, updatedStock);
            if (purchaseId == null) {
                ps.setNull(7, Types.INTEGER);
            } else {
                ps.setInt(7, purchaseId);
            }
            if (saleId == null) {
                ps.setNull(8, Types.INTEGER);
            } else {
                ps.setInt(8, saleId);
            }
            ps.setString(9, remarks);
            ps.setTimestamp(10, createdAt);
            ps.executeUpdate();
        }
    }

    private static int getProductStock(Connection con, int productId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT stock FROM products WHERE product_id = ?")) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private static int findFirstActiveBatchId(Connection con, int productId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT batch_id FROM batches WHERE product_id = ? AND batch_status = 'ACTIVE' AND remaining_quantity > 0 ORDER BY batch_id LIMIT 1")) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("Expected active batch for product #" + productId);
    }

    private static Integer findProductIdByName(Connection con, String name) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT product_id FROM products WHERE LOWER(product_name) = LOWER(?) LIMIT 1")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private static int requireProductId(Connection con, String name) throws SQLException {
        Integer id = findProductIdByName(con, name);
        if (id == null) {
            throw new SQLException("Product not found after seeding: " + name);
        }
        return id;
    }

    private static int findCategoryIdByName(Connection con, String name) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT category_id FROM categories WHERE LOWER(category_name) = LOWER(?) LIMIT 1")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("Category not found: " + name);
    }

    private static List<Integer> getActiveSupplierIds(Connection con) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT supplier_id FROM suppliers WHERE is_active = TRUE ORDER BY supplier_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ids.add(rs.getInt(1));
            }
        }
        return ids;
    }

    private static void insertSupplier(Connection con, String name, String phone, String email, String address) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO suppliers (supplier_name, phone, email, address, is_active) VALUES (?, ?, ?, ?, TRUE)")) {
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.setString(3, email);
            ps.setString(4, address);
            ps.executeUpdate();
        }
    }

    private static int countRows(Connection con, String tableName) throws SQLException {
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + tableName)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static void ensureColumn(Connection con, String table, String column, String alterSql) throws SQLException {
        String check = "SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?";
        try (PreparedStatement ps = con.prepareStatement(check)) {
            ps.setString(1, table);
            ps.setString(2, column);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    try (Statement st = con.createStatement()) {
                        st.execute(alterSql);
                    }
                }
            }
        }
    }

    private static void ensureForeignKey(Connection con, String table, String constraintName, String alterSql) throws SQLException {
        String check = "SELECT 1 FROM information_schema.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = ? AND CONSTRAINT_NAME = ?";
        try (PreparedStatement ps = con.prepareStatement(check)) {
            ps.setString(1, table);
            ps.setString(2, constraintName);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    try (Statement st = con.createStatement()) {
                        st.execute(alterSql);
                    }
                }
            }
        }
    }

    private static void ensureIndex(Connection con, String table, String indexName, String createSql) throws SQLException {
        String check = "SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND INDEX_NAME = ?";
        try (PreparedStatement ps = con.prepareStatement(check)) {
            ps.setString(1, table);
            ps.setString(2, indexName);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    try (Statement st = con.createStatement()) {
                        st.execute(createSql);
                    }
                }
            }
        }
    }
}
