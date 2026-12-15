<<<<<<< HEAD
# SmartShelf – Inventory & Billing System

Core Java + JDBC + MySQL terminal application. The authoritative source tree is `src/` at the project root.

## Requirements
- JDK 17 or later
- MySQL 8+
- MySQL Connector/J JAR (included in `lib/mysql-connector-j-26.10.0.jar`)

## Database setup
1. For a fresh database, run `src/Database/Smartshelf.sql` in MySQL (or use your existing `smartshelf` database — `Database.SchemaInitializer` automatically adds any missing batch/platform columns and tables on startup and creates `LEGACY-OPENING` batches for existing unbatched stock).
2. Optional: to run the manual batch migration script on an existing database, back it up and run `src/Database/Upgrade_Batches.sql`.
3. Connection settings (environment variables override defaults):
   - `SMARTSHELF_DB_URL` (default `jdbc:mysql://localhost:3306/smartshelf`)
   - `SMARTSHELF_DB_USER` (default `root`)
   - `SMARTSHELF_DB_PASSWORD` (default `root`, prompts interactively on auth failure)

The first run on an empty `users` table prompts you to create the initial `ADMIN` account.

## Compile and run (Windows PowerShell)
=======
# SmartShelf Backend (Terminal Java + MySQL)

Terminal-based inventory, purchasing, sales, supplier, notification, and analytics backend for SmartShelf.

## Prerequisites
- Java JDK (tested with JDK 26)
- MySQL Server 8.0 running on `localhost:3306` with database `smartshelf` initialized from `src/Database/Smartshelf.sql`
- MySQL Connector/J JAR in `lib/mysql-connector-j-26.10.0.jar`

## Database Configuration
Defaults in `src/Database/DBConnection.java`:
- URL: `jdbc:mysql://localhost:3306/smartshelf`
- User: `root`
- Password: `root`

Override optionally with environment variables:
- `SMARTSHELF_DB_URL`
- `SMARTSHELF_DB_USER`
- `SMARTSHELF_DB_PASSWORD`

## Build & Run
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
```powershell
.\build.ps1
.\run.ps1
```
<<<<<<< HEAD
Or manually:
```powershell
$cp = "lib\mysql-connector-j-26.10.0.jar"
New-Item -ItemType Directory -Force out | Out-Null
javac -Xlint:all -cp $cp -d out (Get-ChildItem -Recurse src -Filter *.java | ForEach-Object FullName)
java -cp "out;$cp" Main
```

## Implemented terminal features
- **Authentication & Users**: PBKDF2-HMAC-SHA256 password hashing, ADMIN/STAFF role-based menus, user creation and status toggling.
- **Categories & Suppliers**: Full CRUD with soft-deactivation for suppliers so historical purchase records remain intact.
- **Products, Collections & File I/O**: Add/view/search (by ID, name, category, or barcode), metadata updates without clobbering batch stock/costs, batch-aware stock adjustments, soft-deactivation, Collections sorting/grouping/priority-queue views, CSV export/import, byte-stream backup, and `StreamTokenizer` batch stock adjustments.
- **Purchases & Batch Inventory**: Custom purchase date validation, active supplier & duplicate invoice checks, automatic `batches` row creation per purchase line, batch viewing, expiry/near-expiry alerts, and damaged batch write-off.
- **FEFO Sales**: Product lookup by ID or barcode, automatic allocation across unexpired `ACTIVE` batches (earliest expiry first), per-batch `sale_items` cost snapshots, and batch-linked `stock_history` logging.
- **Inventory, Notifications & Analytics**: Sellable vs physical stock alerts, batch-level expiry & damage notifications, dashboard KPIs, revenue/COGS/profit breakdowns, daily trends, and fast/slow product velocity.

## Recent inventory workflow updates

- Product Management is available to both ADMIN and STAFF users. Both roles can add, view, search, update product details, adjust stock, receive stock, and open Batch Management. Only ADMIN can deactivate products.
- The unused File Export / Import, Byte Backup, and StreamTokenizer option has been removed from the Product Management menu.
- New products are created with zero opening stock. Receive stock through Purchase Management so each receipt is recorded against a batch with its own purchase cost and expiry date.
- Batch matching rule: for the same product, an active batch is reused only when both purchase unit cost and expiry date match. The received quantity is added to that batch. If either the purchase cost or expiry date differs, a separate batch is created.
- Product catalogue entries remain one-per-product; batch rows track the separate stock lots.


## Latest console display updates
- Product lists are grouped under category headings instead of showing category names in brackets.
- Product displays now focus on product ID, product name, selling price, current stock, and minimum stock.
- Barcode prompts and barcode text have been removed from normal product and sales workflows. The existing database column is retained for compatibility with existing databases.
=======

On first launch with an empty `users` table, the terminal app guides you to create the initial `ADMIN` account before logging in.
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
