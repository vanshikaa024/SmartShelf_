CREATE DATABASE IF NOT EXISTS smartshelf;

USE smartshelf;

CREATE TABLE IF NOT EXISTS categories (
    category_id INT PRIMARY KEY AUTO_INCREMENT,
    category_name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS products (
    product_id INT PRIMARY KEY AUTO_INCREMENT,
    product_name VARCHAR(100) NOT NULL,
    category_id INT NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    cost_price DECIMAL(10,2) NOT NULL,
    stock INT NOT NULL DEFAULT 0,
    min_stock INT NOT NULL DEFAULT 5,
    expiry_date DATE,
    product_condition VARCHAR(30) DEFAULT 'Good',
<<<<<<< HEAD
    barcode VARCHAR(100) NULL UNIQUE,
    is_perishable BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
=======
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (category_id)
        REFERENCES categories(category_id),

    CHECK (price >= 0),
    CHECK (cost_price >= 0),
    CHECK (stock >= 0),
    CHECK (min_stock >= 0)
);

CREATE TABLE IF NOT EXISTS suppliers (
    supplier_id INT PRIMARY KEY AUTO_INCREMENT,
    supplier_name VARCHAR(100) NOT NULL,
<<<<<<< HEAD
    phone VARCHAR(15),
    email VARCHAR(100),
    address VARCHAR(255),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
=======
    contact_person VARCHAR(100),
    phone VARCHAR(15),
    email VARCHAR(100),
    address VARCHAR(255),
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS users (
    user_id INT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
<<<<<<< HEAD
    role VARCHAR(20) NOT NULL DEFAULT 'STAFF',
    status BOOLEAN NOT NULL DEFAULT TRUE,
=======
    role VARCHAR(20) DEFAULT 'STAFF',
    status BOOLEAN DEFAULT TRUE,
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS purchases (
    purchase_id INT PRIMARY KEY AUTO_INCREMENT,
    supplier_id INT NOT NULL,
    invoice_number VARCHAR(50),
    purchase_date DATE,
    total_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (supplier_id)
        REFERENCES suppliers(supplier_id),

    CHECK (total_amount >= 0)
);

CREATE TABLE IF NOT EXISTS purchase_items (
    purchase_item_id INT PRIMARY KEY AUTO_INCREMENT,
    purchase_id INT NOT NULL,
    product_id INT NOT NULL,
    quantity INT NOT NULL,
    unit_cost DECIMAL(10,2) NOT NULL,
    batch_number VARCHAR(100),
    expiry_date DATE,

    FOREIGN KEY (purchase_id)
        REFERENCES purchases(purchase_id),
    FOREIGN KEY (product_id)
        REFERENCES products(product_id),

    CHECK (quantity > 0),
    CHECK (unit_cost >= 0)
);

<<<<<<< HEAD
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
    FOREIGN KEY (purchase_item_id) REFERENCES purchase_items(purchase_item_id),

    CHECK (purchase_price >= 0),
    CHECK (original_quantity > 0),
    CHECK (remaining_quantity >= 0 AND remaining_quantity <= original_quantity)
);

=======
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
CREATE TABLE IF NOT EXISTS sales (
    sale_id INT PRIMARY KEY AUTO_INCREMENT,
    sale_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    total_amount DECIMAL(12,2) NOT NULL DEFAULT 0,

    CHECK (total_amount >= 0)
);

CREATE TABLE IF NOT EXISTS sale_items (
    sale_item_id INT PRIMARY KEY AUTO_INCREMENT,
    sale_id INT NOT NULL,
    product_id INT NOT NULL,
<<<<<<< HEAD
    batch_id INT NULL,
=======
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
    quantity INT NOT NULL,
    selling_price DECIMAL(10,2) NOT NULL,
    cost_price DECIMAL(10,2) NOT NULL,
    subtotal DECIMAL(12,2) NOT NULL,

    FOREIGN KEY (sale_id)
        REFERENCES sales(sale_id),
    FOREIGN KEY (product_id)
        REFERENCES products(product_id),
<<<<<<< HEAD
    FOREIGN KEY (batch_id)
        REFERENCES batches(batch_id),
=======
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd

    CHECK (quantity > 0),
    CHECK (selling_price >= 0),
    CHECK (cost_price >= 0),
    CHECK (subtotal >= 0)
);

CREATE TABLE IF NOT EXISTS stock_history (
    history_id INT PRIMARY KEY AUTO_INCREMENT,
    product_id INT NOT NULL,
<<<<<<< HEAD
    batch_id INT NULL,
=======
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
    transaction_type ENUM(
        'PURCHASE',
        'SALE',
        'ADJUSTMENT'
    ) NOT NULL,
    quantity INT NOT NULL,
    previous_stock INT NOT NULL,
    updated_stock INT NOT NULL,
    purchase_id INT,
    sale_id INT,
    remarks VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (product_id)
        REFERENCES products(product_id),
    FOREIGN KEY (purchase_id)
        REFERENCES purchases(purchase_id),
    FOREIGN KEY (sale_id)
        REFERENCES sales(sale_id),

    CHECK (quantity > 0),
    CHECK (previous_stock >= 0),
    CHECK (updated_stock >= 0)
);

CREATE TABLE IF NOT EXISTS notifications (
    notification_id INT PRIMARY KEY AUTO_INCREMENT,
    product_id INT,
    notification_type ENUM(
        'LOW_STOCK',
        'EXPIRY',
        'EXPIRED',
        'DAMAGED'
    ) NOT NULL,
    message VARCHAR(255) NOT NULL,
    is_read BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (product_id)
        REFERENCES products(product_id)
);

<<<<<<< HEAD
-- Shops registered on the SmartShelf platform
CREATE TABLE IF NOT EXISTS shops (
    shop_id INT PRIMARY KEY AUTO_INCREMENT,
    shop_name VARCHAR(150) NOT NULL,
    status ENUM('ACTIVE', 'SUSPENDED') NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Developer login is separate from shop users
CREATE TABLE IF NOT EXISTS developer_accounts (
    developer_id INT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    status BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Assign users to shops with shop-specific roles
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
);

-- Audit history for developer actions
CREATE TABLE IF NOT EXISTS audit_logs (
    log_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    actor_type VARCHAR(20) NOT NULL,
    actor_id INT NOT NULL,
    shop_id INT NULL,
    action VARCHAR(100) NOT NULL,
    details VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (shop_id) REFERENCES shops(shop_id)
);

=======
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
CREATE INDEX idx_product_name ON products(product_name);
CREATE INDEX idx_product_category ON products(category_id);
CREATE INDEX idx_product_stock ON products(stock);
CREATE INDEX idx_purchase_date ON purchases(purchase_date);
CREATE INDEX idx_sale_date ON sales(sale_date);
CREATE INDEX idx_stock_product ON stock_history(product_id);
CREATE INDEX idx_notification_read ON notifications(is_read);
<<<<<<< HEAD
CREATE INDEX idx_batch_product_expiry ON batches(product_id, expiry_date, remaining_quantity);
CREATE INDEX idx_batch_number ON batches(batch_number);

-- Seed default categories
INSERT IGNORE INTO categories (category_id, category_name) VALUES
(1, 'Food'),
(2, 'Beverages'),
(3, 'Stationery'),
(4, 'Dairy'),
(5, 'Snacks'),
(6, 'Personal Care'),
(7, 'Household'),
(8, 'Staples');

-- Seed 30 sample products idempotently (original 4 + 26 additional products)
INSERT INTO products
(product_name, category_id, price, cost_price, stock, min_stock, expiry_date, product_condition)
SELECT
    s.product_name,
    c.category_id,
    s.price,
    s.cost_price,
    s.stock,
    s.min_stock,
    s.expiry_date,
    s.product_condition
FROM (
    SELECT 'Maggi' AS product_name, 'Food' AS category_name, 14.00 AS price, 10.00 AS cost_price, 3 AS stock, 10 AS min_stock, '2027-05-10' AS expiry_date, 'Good' AS product_condition
    UNION ALL SELECT 'Parle-G', 'Food', 10.00, 7.00, 25, 5, '2027-06-15', 'Good'
    UNION ALL SELECT 'Electronic Mouse', 'Stationery', 4000.00, 3000.00, 3, 1, '2029-12-23', 'Good'
    UNION ALL SELECT 'Notebook', 'Stationery', 50.00, 30.00, 40, 10, NULL, 'Good'
    UNION ALL SELECT 'Sunfeast Yippee Noodles', 'Food', 15.00, 11.00, 32, 10, '2027-10-31', 'Good'
    UNION ALL SELECT 'Knorr Tomato Soup', 'Food', 55.00, 45.00, 6, 8, '2027-09-30', 'Good'
    UNION ALL SELECT 'MTR Ready-to-Eat Pulao', 'Food', 120.00, 98.00, 0, 5, '2027-08-31', 'Good'
    UNION ALL SELECT 'Kissan Mixed Fruit Jam', 'Food', 165.00, 135.00, 14, 5, '2027-11-15', 'Good'
    UNION ALL SELECT 'Coca-Cola 750ml', 'Beverages', 40.00, 32.00, 24, 8, '2027-06-30', 'Good'
    UNION ALL SELECT 'Pepsi 750ml', 'Beverages', 40.00, 32.00, 18, 8, '2027-06-30', 'Good'
    UNION ALL SELECT 'Sprite 750ml', 'Beverages', 40.00, 32.00, 28, 8, '2027-06-30', 'Good'
    UNION ALL SELECT 'Frooti 600ml', 'Beverages', 30.00, 24.00, 40, 10, '2027-05-31', 'Good'
    UNION ALL SELECT 'Real Mango Juice 1L', 'Beverages', 110.00, 90.00, 12, 5, '2027-05-31', 'Good'
    UNION ALL SELECT 'Red Label Tea 500g', 'Beverages', 260.00, 220.00, 15, 5, '2028-01-31', 'Good'
    UNION ALL SELECT 'Nescafe Classic Coffee 90g', 'Beverages', 310.00, 260.00, 4, 6, '2028-03-15', 'Good'
    UNION ALL SELECT 'Classmate Ball Pen Pack', 'Stationery', 60.00, 42.00, 50, 15, NULL, 'Good'
    UNION ALL SELECT 'A4 Printing Paper Ream', 'Stationery', 320.00, 260.00, 9, 5, NULL, 'Good'
    UNION ALL SELECT 'Amul Taaza Milk 1L', 'Dairy', 72.00, 64.00, 4, 10, '2026-12-22', 'Good'
    UNION ALL SELECT 'Amul Butter 100g', 'Dairy', 60.00, 52.00, 15, 5, '2027-03-31', 'Good'
    UNION ALL SELECT 'Amul Cheese Slices', 'Dairy', 145.00, 125.00, 8, 5, '2027-02-28', 'Good'
    UNION ALL SELECT 'Lays Classic Salted', 'Snacks', 20.00, 16.00, 45, 10, '2027-07-31', 'Good'
    UNION ALL SELECT 'Kurkure Masala Munch', 'Snacks', 20.00, 16.00, 30, 10, '2027-07-31', 'Good'
    UNION ALL SELECT 'Haldiram Aloo Bhujia', 'Snacks', 50.00, 42.00, 3, 8, '2027-09-30', 'Good'
    UNION ALL SELECT 'Britannia Good Day', 'Snacks', 30.00, 24.00, 35, 10, '2027-08-31', 'Good'
    UNION ALL SELECT 'Dove Cream Beauty Bar', 'Personal Care', 55.00, 45.00, 20, 6, NULL, 'Good'
    UNION ALL SELECT 'Colgate Strong Teeth 200g', 'Personal Care', 115.00, 95.00, 12, 5, NULL, 'Good'
    UNION ALL SELECT 'Surf Excel Easy Wash 1kg', 'Household', 135.00, 112.00, 18, 6, NULL, 'Good'
    UNION ALL SELECT 'Harpic Power Plus 500ml', 'Household', 105.00, 88.00, 9, 5, NULL, 'Good'
    UNION ALL SELECT 'Aashirvaad Atta 5kg', 'Staples', 260.00, 232.00, 18, 6, NULL, 'Good'
    UNION ALL SELECT 'Tata Salt 1kg', 'Staples', 28.00, 22.00, 50, 15, NULL, 'Good'
) AS s
JOIN categories c ON c.category_name = s.category_name
WHERE NOT EXISTS (
    SELECT 1
    FROM products p
    WHERE LOWER(p.product_name) = LOWER(s.product_name)
);

-- Seed opening batches for any seeded product with stock > 0 and no batches
INSERT INTO batches
(product_id, batch_number, purchase_date, expiry_date, purchase_price,
 original_quantity, remaining_quantity, batch_status)
SELECT
    p.product_id,
    CONCAT('SEED-OPENING-', p.product_id),
    CURDATE(),
    p.expiry_date,
    p.cost_price,
    p.stock,
    p.stock,
    CASE
        WHEN p.expiry_date IS NOT NULL AND p.expiry_date < CURDATE() THEN 'EXPIRED'
        ELSE 'ACTIVE'
    END
FROM products p
WHERE p.stock > 0
  AND NOT EXISTS (
      SELECT 1 FROM batches b WHERE b.product_id = p.product_id
  );
=======
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
