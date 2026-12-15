
-- =========================================================
-- SMARTSHELF BATCH MIGRATION + 35 SAMPLE PRODUCTS
-- MySQL 8+
-- Back up your database before running.
-- =========================================================

USE smartshelf;

-- 1. Add compatibility columns if they do not already exist

SET @db = DATABASE();

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA=@db AND TABLE_NAME='products'
     AND COLUMN_NAME='barcode')=0,
    'ALTER TABLE products ADD COLUMN barcode VARCHAR(100) NULL UNIQUE',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA=@db AND TABLE_NAME='products'
     AND COLUMN_NAME='is_perishable')=0,
    'ALTER TABLE products ADD COLUMN is_perishable BOOLEAN NOT NULL DEFAULT FALSE',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA=@db AND TABLE_NAME='products'
     AND COLUMN_NAME='is_active')=0,
    'ALTER TABLE products ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA=@db AND TABLE_NAME='suppliers'
     AND COLUMN_NAME='is_active')=0,
    'ALTER TABLE suppliers ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;


-- 2. Create batches table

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
    batch_status ENUM('ACTIVE','DAMAGED','EXPIRED','CLOSED')
        NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (product_id) REFERENCES products(product_id),
    FOREIGN KEY (supplier_id) REFERENCES suppliers(supplier_id),
    FOREIGN KEY (purchase_item_id)
        REFERENCES purchase_items(purchase_item_id),

    CHECK (purchase_price >= 0),
    CHECK (original_quantity > 0),
    CHECK (
        remaining_quantity >= 0
        AND remaining_quantity <= original_quantity
    )
);


-- 3. Add product categories

INSERT IGNORE INTO categories (category_name)
VALUES
('Snacks'),
('Biscuits'),
('Beverages'),
('Dairy'),
('Staples'),
('Personal Care'),
('Household'),
('Instant Food');


-- 4. Insert 35 products
-- Existing products with the same name and category are not duplicated.
-- Stock starts at zero; batch quantities are added in the next section.

INSERT INTO products
(product_name, category_id, price, cost_price, stock,
 min_stock, expiry_date, product_condition, is_perishable)

SELECT
    s.product_name,
    c.category_id,
    s.selling_price,
    s.cost_price,
    0,
    s.min_stock,
    s.expiry_date,
    'Good',
    s.is_perishable
FROM (
    SELECT 'Maggi 2-Minute Noodles' AS product_name, 'Instant Food' AS category_name,
           14.00 AS selling_price, 10.00 AS cost_price, 5 AS min_stock,
           '2027-10-31' AS expiry_date, FALSE AS is_perishable
    UNION ALL SELECT 'Parle-G Biscuits', 'Biscuits', 10.00, 7.00, 5, '2027-09-30', FALSE
    UNION ALL SELECT 'Britannia Good Day', 'Biscuits', 30.00, 24.00, 5, '2027-08-31', FALSE
    UNION ALL SELECT 'Hide & Seek', 'Biscuits', 35.00, 28.00, 5, '2027-08-31', FALSE
    UNION ALL SELECT 'Lay''s Classic', 'Snacks', 20.00, 16.00, 5, '2027-07-31', FALSE
    UNION ALL SELECT 'Kurkure Masala Munch', 'Snacks', 20.00, 16.00, 5, '2027-07-31', FALSE
    UNION ALL SELECT 'Haldiram Aloo Bhujia', 'Snacks', 50.00, 42.00, 5, '2027-09-30', FALSE
    UNION ALL SELECT 'Coca-Cola 750ml', 'Beverages', 40.00, 32.00, 5, '2027-06-30', FALSE
    UNION ALL SELECT 'Pepsi 750ml', 'Beverages', 40.00, 32.00, 5, '2027-06-30', FALSE
    UNION ALL SELECT 'Sprite 750ml', 'Beverages', 40.00, 32.00, 5, '2027-06-30', FALSE
    UNION ALL SELECT 'Frooti 600ml', 'Beverages', 30.00, 24.00, 5, '2027-05-31', FALSE
    UNION ALL SELECT 'Real Mango Juice', 'Beverages', 110.00, 92.00, 5, '2027-05-31', FALSE
    UNION ALL SELECT 'Amul Taaza Milk', 'Dairy', 28.00, 25.00, 5, '2026-12-20', TRUE
    UNION ALL SELECT 'Amul Butter', 'Dairy', 60.00, 52.00, 5, '2027-03-31', TRUE
    UNION ALL SELECT 'Amul Cheese Slices', 'Dairy', 145.00, 125.00, 5, '2027-02-28', TRUE
    UNION ALL SELECT 'Mother Dairy Curd', 'Dairy', 35.00, 30.00, 5, '2026-12-25', TRUE
    UNION ALL SELECT 'Aashirvaad Atta 5kg', 'Staples', 260.00, 235.00, 5, NULL, FALSE
    UNION ALL SELECT 'Tata Salt 1kg', 'Staples', 28.00, 22.00, 5, NULL, FALSE
    UNION ALL SELECT 'India Gate Basmati Rice 1kg', 'Staples', 150.00, 125.00, 5, NULL, FALSE
    UNION ALL SELECT 'Fortune Sunflower Oil 1L', 'Staples', 150.00, 132.00, 5, NULL, FALSE
    UNION ALL SELECT 'Tata Sampann Toor Dal 1kg', 'Staples', 160.00, 138.00, 5, NULL, FALSE
    UNION ALL SELECT 'Sugar 1kg', 'Staples', 50.00, 43.00, 5, NULL, FALSE
    UNION ALL SELECT 'Moong Dal 1kg', 'Staples', 130.00, 112.00, 5, NULL, FALSE
    UNION ALL SELECT 'Dove Soap', 'Personal Care', 55.00, 45.00, 5, NULL, FALSE
    UNION ALL SELECT 'Lux Soap', 'Personal Care', 35.00, 28.00, 5, NULL, FALSE
    UNION ALL SELECT 'Colgate Strong Teeth', 'Personal Care', 65.00, 53.00, 5, NULL, FALSE
    UNION ALL SELECT 'Head & Shoulders Shampoo', 'Personal Care', 120.00, 100.00, 5, NULL, FALSE
    UNION ALL SELECT 'Clinic Plus Shampoo', 'Personal Care', 2.00, 1.50, 5, NULL, FALSE
    UNION ALL SELECT 'Surf Excel Detergent', 'Household', 120.00, 102.00, 5, NULL, FALSE
    UNION ALL SELECT 'Vim Dishwash Bar', 'Household', 20.00, 15.00, 5, NULL, FALSE
    UNION ALL SELECT 'Harpic Toilet Cleaner', 'Household', 105.00, 88.00, 5, NULL, FALSE
    UNION ALL SELECT 'Good Knight Refill', 'Household', 75.00, 62.00, 5, NULL, FALSE
    UNION ALL SELECT 'Sunfeast Yippee Noodles', 'Instant Food', 15.00, 11.00, 5, '2027-10-31', FALSE
    UNION ALL SELECT 'Knorr Tomato Soup', 'Instant Food', 55.00, 45.00, 5, '2027-09-30', FALSE
    UNION ALL SELECT 'MTR Ready-to-Eat', 'Instant Food', 120.00, 100.00, 5, '2027-08-31', FALSE
) AS s
JOIN categories c ON c.category_name = s.category_name
WHERE NOT EXISTS (
    SELECT 1
    FROM products p
    WHERE p.product_name = s.product_name
      AND p.category_id = c.category_id
);


-- 5. Add sample inventory batches.
-- Maggi and Parle-G have two batches with different purchase prices.
-- This demonstrates how the same product can have different purchase prices.

INSERT INTO batches
(product_id, batch_number, purchase_date, expiry_date,
 purchase_price, original_quantity, remaining_quantity, batch_status)

SELECT
    p.product_id,
    s.batch_number,
    DATE_SUB(CURDATE(), INTERVAL s.days_old DAY),
    s.expiry_date,
    s.purchase_price,
    s.quantity,
    s.quantity,
    'ACTIVE'
FROM (
    SELECT 'Maggi 2-Minute Noodles' AS product_name,
           'SS-SEED-2026-MAGGI-01' AS batch_number,
           30 AS days_old, '2027-10-31' AS expiry_date,
           10.00 AS purchase_price, 60 AS quantity
    UNION ALL SELECT 'Maggi 2-Minute Noodles', 'SS-SEED-2026-MAGGI-02',
           5, '2027-11-30', 12.00, 40
    UNION ALL SELECT 'Parle-G Biscuits', 'SS-SEED-2026-PARLE-01',
           25, '2027-09-30', 7.00, 75
    UNION ALL SELECT 'Parle-G Biscuits', 'SS-SEED-2026-PARLE-02',
           4, '2027-10-31', 8.00, 50
    UNION ALL SELECT 'Britannia Good Day', 'SS-SEED-2026-GOODDAY-01', 20, '2027-08-31', 24.00, 35
    UNION ALL SELECT 'Hide & Seek', 'SS-SEED-2026-HIDESEEK-01', 18, '2027-08-31', 28.00, 20
    UNION ALL SELECT 'Lay''s Classic', 'SS-SEED-2026-LAYS-01', 15, '2027-07-31', 16.00, 45
    UNION ALL SELECT 'Kurkure Masala Munch', 'SS-SEED-2026-KURKURE-01', 15, '2027-07-31', 16.00, 30
    UNION ALL SELECT 'Haldiram Aloo Bhujia', 'SS-SEED-2026-BHUJIA-01', 12, '2027-09-30', 42.00, 3
    UNION ALL SELECT 'Coca-Cola 750ml', 'SS-SEED-2026-COKE-01', 10, '2027-06-30', 32.00, 24
    UNION ALL SELECT 'Pepsi 750ml', 'SS-SEED-2026-PEPSI-01', 10, '2027-06-30', 32.00, 18
    UNION ALL SELECT 'Sprite 750ml', 'SS-SEED-2026-SPRITE-01', 10, '2027-06-30', 32.00, 28
    UNION ALL SELECT 'Frooti 600ml', 'SS-SEED-2026-FROOTI-01', 8, '2027-05-31', 24.00, 40
    UNION ALL SELECT 'Real Mango Juice', 'SS-SEED-2026-REAL-01', 8, '2027-05-31', 92.00, 12
    UNION ALL SELECT 'Amul Taaza Milk', 'SS-SEED-2026-MILK-01', 1, '2026-12-20', 25.00, 4
    UNION ALL SELECT 'Amul Butter', 'SS-SEED-2026-BUTTER-01', 5, '2027-03-31', 52.00, 15
    UNION ALL SELECT 'Amul Cheese Slices', 'SS-SEED-2026-CHEESE-01', 5, '2027-02-28', 125.00, 8
    UNION ALL SELECT 'Mother Dairy Curd', 'SS-SEED-2026-CURD-01', 1, '2026-12-25', 30.00, 0
    UNION ALL SELECT 'Aashirvaad Atta 5kg', 'SS-SEED-2026-ATTA-01', 20, NULL, 235.00, 18
    UNION ALL SELECT 'Tata Salt 1kg', 'SS-SEED-2026-SALT-01', 20, NULL, 22.00, 50
    UNION ALL SELECT 'India Gate Basmati Rice 1kg', 'SS-SEED-2026-RICE-01', 20, NULL, 125.00, 14
    UNION ALL SELECT 'Fortune Sunflower Oil 1L', 'SS-SEED-2026-OIL-01', 15, NULL, 132.00, 22
    UNION ALL SELECT 'Tata Sampann Toor Dal 1kg', 'SS-SEED-2026-TOOR-01', 15, NULL, 138.00, 4
    UNION ALL SELECT 'Sugar 1kg', 'SS-SEED-2026-SUGAR-01', 15, NULL, 43.00, 30
    UNION ALL SELECT 'Moong Dal 1kg', 'SS-SEED-2026-MOONG-01', 15, NULL, 112.00, 16
    UNION ALL SELECT 'Dove Soap', 'SS-SEED-2026-DOVE-01', 15, NULL, 45.00, 20
    UNION ALL SELECT 'Lux Soap', 'SS-SEED-2026-LUX-01', 15, NULL, 28.00, 35
    UNION ALL SELECT 'Colgate Strong Teeth', 'SS-SEED-2026-COLGATE-01', 15, NULL, 53.00, 12
    UNION ALL SELECT 'Head & Shoulders Shampoo', 'SS-SEED-2026-HS-01', 15, NULL, 100.00, 10
    UNION ALL SELECT 'Clinic Plus Shampoo', 'SS-SEED-2026-CLINIC-01', 15, NULL, 1.50, 45
    UNION ALL SELECT 'Surf Excel Detergent', 'SS-SEED-2026-SURF-01', 15, NULL, 102.00, 18
    UNION ALL SELECT 'Vim Dishwash Bar', 'SS-SEED-2026-VIM-01', 15, NULL, 15.00, 40
    UNION ALL SELECT 'Harpic Toilet Cleaner', 'SS-SEED-2026-HARPIC-01', 15, NULL, 88.00, 9
    UNION ALL SELECT 'Good Knight Refill', 'SS-SEED-2026-GOODKNIGHT-01', 15, NULL, 62.00, 25
    UNION ALL SELECT 'Sunfeast Yippee Noodles', 'SS-SEED-2026-YIPPEE-01', 15, '2027-10-31', 11.00, 32
    UNION ALL SELECT 'Knorr Tomato Soup', 'SS-SEED-2026-KNORR-01', 15, '2027-09-30', 45.00, 6
    UNION ALL SELECT 'MTR Ready-to-Eat', 'SS-SEED-2026-MTR-01', 15, '2027-08-31', 100.00, 0
) AS s
JOIN products p ON p.product_name = s.product_name
JOIN categories c ON c.category_id = p.category_id
WHERE c.category_name IN (
    'Snacks', 'Biscuits', 'Beverages', 'Dairy',
    'Staples', 'Personal Care', 'Household', 'Instant Food'
)
AND NOT EXISTS (
    SELECT 1 FROM batches b
    WHERE b.product_id = p.product_id
      AND b.batch_number = s.batch_number
)
AND s.quantity > 0;


-- 6. Update product stock from its batch quantities.
-- Only products with the sample batch prefix are updated.

UPDATE products p
SET p.stock = (
    SELECT COALESCE(SUM(b.remaining_quantity), 0)
    FROM batches b
    WHERE b.product_id = p.product_id
)
WHERE EXISTS (
    SELECT 1
    FROM batches b
    WHERE b.product_id = p.product_id
      AND b.batch_number LIKE 'SS-SEED-2026-%'
);


-- 7. Preserve opening stock for existing products that have no batch.
-- This is intentionally after the sample batches have been inserted.

INSERT INTO batches
(product_id, batch_number, purchase_date, expiry_date, purchase_price,
 original_quantity, remaining_quantity, batch_status)
SELECT
    p.product_id,
    'LEGACY-OPENING',
    CURDATE(),
    p.expiry_date,
    p.cost_price,
    p.stock,
    p.stock,
    'ACTIVE'
FROM products p
WHERE p.stock > 0
AND NOT EXISTS (
    SELECT 1 FROM batches b
    WHERE b.product_id = p.product_id
);


-- 8. Add optional batch reference to sale details

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA=@db AND TABLE_NAME='sale_items'
     AND COLUMN_NAME='batch_id')=0,
    'ALTER TABLE sale_items ADD COLUMN batch_id INT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA=@db AND TABLE_NAME='sale_items'
     AND INDEX_NAME='fk_sale_items_batch')=0,
    'ALTER TABLE sale_items ADD INDEX fk_sale_items_batch (batch_id)',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
     WHERE CONSTRAINT_SCHEMA=@db AND TABLE_NAME='sale_items'
     AND CONSTRAINT_NAME='fk_sale_items_batch')=0,
    'ALTER TABLE sale_items ADD CONSTRAINT fk_sale_items_batch
     FOREIGN KEY (batch_id) REFERENCES batches(batch_id)',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;


-- 9. Add batch reference to stock history

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA=@db AND TABLE_NAME='stock_history'
     AND COLUMN_NAME='batch_id')=0,
    'ALTER TABLE stock_history ADD COLUMN batch_id INT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;


-- 10. Add indexes

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA=@db AND TABLE_NAME='batches'
     AND INDEX_NAME='idx_batch_product_expiry')=0,
    'CREATE INDEX idx_batch_product_expiry
     ON batches(product_id, expiry_date, remaining_quantity)',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA=@db AND TABLE_NAME='batches'
     AND INDEX_NAME='idx_batch_number')=0,
    'CREATE INDEX idx_batch_number ON batches(batch_number)',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;


-- 11. Check product stock against batch stock.
-- Ideally, this query should return no rows.

SELECT
    p.product_id,
    p.product_name,
    p.stock AS product_stock,
    COALESCE(SUM(b.remaining_quantity), 0) AS batch_stock
FROM products p
LEFT JOIN batches b ON b.product_id = p.product_id
GROUP BY p.product_id, p.product_name, p.stock
HAVING product_stock <> batch_stock;
