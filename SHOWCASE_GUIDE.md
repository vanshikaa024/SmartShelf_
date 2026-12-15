# SmartShelf Terminal Showcase Guide

When you run SmartShelf (`.\run.ps1`), `Database.SchemaInitializer` automatically ensures the MySQL `smartshelf` schema is up to date and seeds rich showcase data (if no purchases/sales exist yet) without removing your existing users or suppliers.

## Recommended Demo Flow (ADMIN Login)
> Note: Log in with an `ADMIN` account (not `STAFF`) to demonstrate all 8 modules including Product Add/Update/Deactivate, Stock Adjustments, Collections, CSV Import/Export, and User Management. (If you have no ADMIN password handy, sign up a new ADMIN account from the Authentication menu -> `2. Sign Up`.)

1. **Product Management (`2`)**:
   - `2 -> 1` **View All Products**: Shows 30 seeded products across 8 categories with Barcodes, Selling Prices, Costs, Stock, Expiry, and Perishable flags.
   - `3` **Search Products**: Search by ID (`1`), name (`Maggi`), category (`Dairy`), or barcode (`890105800001`).
   - `8` **Collections Catalog & Restock Priority Queue**: Show sorting (`1`, `2`, `3`), category grouping (`4`), Urgent Restock `PriorityQueue` (`5`), and Polymorphic shelf handling (`6`).
   - `9` **File I/O**: Export catalog to CSV (`1`), validate/import `products.csv` (`2`), or byte-stream backup (`3`).
   - `10` **Batch Management**: View all batches of Maggi (`1 -> 1`) to see multi-cost batches (`MGG-26A` @ `9.50`, `MGG-26B` @ `11.00`) and FEFO depletion.
2. **Purchase Management (`4`)**:
   - `2` **View All Purchases**: Shows seeded invoices `SS-DEMO-INV-101` and `SS-DEMO-INV-102`.
   - `3` **View Purchase Items**: Shows per-line `batch_id`, `batch_number`, remaining qty, status, and expiry.
   - `1` **Create Purchase**: Create a new purchase with a custom date and watch a new batch get created automatically.
3. **Sales Management (`5`)**:
   - `2` **View All Sales** & `3` **View Sale Items**: Shows 3 seeded sales, including a multi-batch FEFO split (`MGG-26A` + `MGG-26B`).
   - `1` **Record New Sale**: Enter barcode `890105800001` (or ID `1`) to sell Maggi and watch FEFO allocate from earliest-expiry active batches.
4. **Inventory, Batches & Notifications (`6`)**:
   - `1` **Low Stock Alerts**: Shows Out of Stock, Critical, and Low sellable stock alerts with reorder cost estimates.
   - `2` **Expired Batches**: Shows expired batch `MLK-EXP-01` (excluded from sales).
   - `3` **Near-Expiry Batches** (`30` days): Shows expiring dairy batches.
   - `4` **Damaged Products**: Shows damaged write-off showcase (`Knorr Tomato Soup`).
   - `5` **Stock History** (`1` for Maggi): Shows `PURCHASE` and `SALE` entries linked to exact `Batch #`.
   - `6` **Generate & View Unread Notifications**: Lists `[DAMAGED]`, `[EXPIRY]`, `[EXPIRED]`, and `[LOW_STOCK]` alerts.
   - `9` **Batch Management**: Inspect all batches or write off damaged units (`4`).
5. **Analytics & Dashboard (`7`)**:
   - `1` **Inventory Dashboard Summary**: Shows Sellable vs. Physical stock, Inventory Value, Batch Invested Cost, Low Stock/Expired/Near-Expiry/Damaged counts, Total Revenue, and Gross Profit.
   - `2` **Revenue & Profit Report**: Shows All-Time, Today, Last 30 Days, Custom Date Range, Product-wise, and Category-wise profitability.
   - `3`, `4`, `5`: Daily Sales & Profit Trend, Fast-Selling, and Slow-Selling products.
