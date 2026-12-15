
package ProductManagement;

import CategoryManagement.Category;
import CategoryManagement.CategoryDAO;
import CategoryManagement.CategoryService;
import Exceptions.DataImportExportException;
import Exceptions.EntityNotFoundException;
import Exceptions.ValidationException;
import UI.ConsoleUtils;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.StreamTokenizer;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

public class ProductService {

    public static final Comparator<Product> BY_PRICE_ASC =
            Comparator.comparing(Product::getPrice,
                    Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(Product::getProductName,
                            String.CASE_INSENSITIVE_ORDER);

    public static final Comparator<Product> BY_STOCK_ASC =
            Comparator.comparingInt(Product::getStock)
                    .thenComparing(Product::getProductName,
                            String.CASE_INSENSITIVE_ORDER);

    public static final Comparator<Product> BY_VALUE_DESC =
            Comparator.comparing(Product::getInventoryValue).reversed()
                    .thenComparing(Product::getProductName,
                            String.CASE_INSENSITIVE_ORDER);

    public static final Comparator<Product> BY_EXPIRY_EARLIEST =
            Comparator.comparing(Product::getExpiryDate,
                    Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(Product::getProductName,
                            String.CASE_INSENSITIVE_ORDER);

    private final ProductDAO products = new ProductDAO();
    private final CategoryDAO categories = new CategoryDAO();

    private final Deque<String> recentSessionActions = new ArrayDeque<>();
    private final Set<String> viewedProductNames = new LinkedHashSet<>();

    public int add(String name, int categoryId, BigDecimal price,
                   BigDecimal cost, int stock, int minStock,
                   LocalDate expiry, String condition) throws SQLException {
        return add(name, categoryId, price, cost, stock, minStock, expiry, condition, null, expiry != null);
    }

    public int add(String name, int categoryId, BigDecimal price,
                   BigDecimal cost, int stock, int minStock,
                   LocalDate expiry, String condition,
                   String barcode, boolean perishable) throws SQLException {

        int id = products.add(validated(
                0, name, categoryId, price, cost,
                stock, minStock, expiry, condition, barcode, perishable));

        recordAction("Added product #" + id + " (" + name.trim() + ")");
        return id;
    }

    public List<Product> all() throws SQLException {
        return products.findAll();
    }

    public List<Category> allCategories() throws SQLException {
        return categories.findAll();
    }

    public List<Product> byCategory(int categoryId) throws SQLException {

        CategoryService.requireId(categoryId);

        if (categories.findById(categoryId).isEmpty()) {
            throw new IllegalArgumentException("Category not found.");
        }

        return products.findByCategory(categoryId);
    }

    public List<Product> search(String query) throws SQLException {

        recordAction("Searched products for '"
                + (query == null ? "" : query.trim()) + "'");

        return products.search(query);
    }

    public Optional<Product> get(int id) throws SQLException {

        CategoryService.requireId(id);

        Optional<Product> found = products.find(id);

        found.ifPresent(p ->
                viewedProductNames.add(p.getProductName()));

        return found;
    }

    public Product getOrThrow(int id) throws SQLException {

        return get(id).orElseThrow(
                () -> new EntityNotFoundException("Product", id));
    }

    public Optional<Product> getByBarcode(String barcode) throws SQLException {
        Optional<Product> found = products.findByBarcode(barcode);
        found.ifPresent(p -> viewedProductNames.add(p.getProductName()));
        return found;
    }

    public boolean updateDetails(int id, String name, int categoryId,
                                 BigDecimal price, int minStock,
                                 String condition, String barcode,
                                 boolean perishable) throws SQLException {
        CategoryService.requireId(id);
        Product checked = validated(id, name, categoryId, price, BigDecimal.ZERO,
                0, minStock, null, condition, barcode, perishable);
        boolean ok = products.updateDetails(id, checked.getProductName(), checked.getCategoryId(),
                checked.getPrice(), checked.getMinStock(), checked.getProductCondition(),
                checked.getBarcode(), checked.isPerishable());
        if (ok) {
            recordAction("Updated product #" + id);
        }
        return ok;
    }

    public boolean update(int id, String name, int categoryId,
                          BigDecimal price, BigDecimal cost,
                          int stock, int minStock,
                          LocalDate expiry, String condition)
            throws SQLException {

        CategoryService.requireId(id);

        boolean ok = products.update(
                id, validated(id, name, categoryId, price, cost,
                        stock, minStock, expiry, condition, null, expiry != null));

        if (ok) {
            recordAction("Updated product #" + id);
        }

        return ok;
    }

    // Sets stock to an exact quantity.
    public boolean adjustStock(int productId, int newStock,
                               String remarks) throws SQLException {

        CategoryService.requireId(productId);

        if (newStock < 0) {
            throw new ValidationException(
                    "stock", "Stock must be nonnegative.");
        }

        boolean ok = products.adjustStock(
                productId, newStock, remarks);

        if (ok) {
            recordAction("Adjusted stock for product #"
                    + productId + " -> " + newStock);
        }

        return ok;
    }

    // Adds a received quantity to the current stock.
    public boolean increaseStock(int productId, int quantity,
                                 String remarks) throws SQLException {

        CategoryService.requireId(productId);

        if (quantity <= 0) {
            throw new ValidationException(
                    "quantity",
                    "Quantity received must be greater than zero.");
        }

        Product current = getOrThrow(productId);

        final int newStock;

        try {
            newStock = Math.addExact(current.getStock(), quantity);
        } catch (ArithmeticException e) {
            throw new ValidationException(
                    "quantity",
                    "Stock quantity exceeds the supported limit.");
        }

        boolean updated = products.adjustStock(
                productId, newStock, remarks);

        if (updated) {
            recordAction("Received " + quantity + " units of "
                    + current.getProductName()
                    + ". New stock: " + newStock);
        }

        return updated;
    }

    public boolean delete(int id) throws SQLException {

        CategoryService.requireId(id);

        boolean ok = products.delete(id);

        if (ok) {
            recordAction("Deleted product #" + id);
        }

        return ok;
    }

    private void recordAction(String action) {

        recentSessionActions.addFirst(action);

        while (recentSessionActions.size() > 25) {
            recentSessionActions.removeLast();
        }

        ConsoleUtils.appendAuditLog("ProductService", action);
    }

    public List<String> getRecentSessionActionsSnapshot() {
        return new LinkedList<>(recentSessionActions);
    }

    public Set<String> getViewedProductNamesSnapshot() {
        return new LinkedHashSet<>(viewedProductNames);
    }

    // ==================== COLLECTIONS ====================

    public List<Product> sortCatalog(
            List<Product> source, Comparator<Product> comparator) {

        List<Product> sorted = new ArrayList<>(source);

        if (comparator == null) {
            Collections.sort(sorted);
        } else {
            sorted.sort(comparator);
        }

        return sorted;
    }

    public Map<Integer, Product> buildIdLookupMap(
            List<Product> source) {

        Map<Integer, Product> map = new HashMap<>();

        for (Product p : source) {
            map.put(p.getProductId(), p);
        }

        return map;
    }

    public Map<String, Integer> buildCategoryStockSummary(
            List<Product> source) {

        Map<String, Integer> summary = new LinkedHashMap<>();

        for (Product p : source) {
            String cat = p.getCategoryName() == null
                    ? "Uncategorized" : p.getCategoryName();

            summary.put(cat,
                    summary.getOrDefault(cat, 0) + p.getStock());
        }

        return summary;
    }

    public TreeMap<String, List<Product>> groupByCategorySorted(
            List<Product> source) {

        TreeMap<String, List<Product>> grouped =
                new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (Product p : source) {
            String cat = p.getCategoryName() == null
                    ? "Uncategorized" : p.getCategoryName();

            grouped.computeIfAbsent(cat,
                    k -> new ArrayList<>()).add(p);
        }

        return grouped;
    }

    public Set<String> collectUniqueConditions(List<Product> source) {

        Set<String> conditions = new HashSet<>();

        for (Product p : source) {
            if (p.getProductCondition() != null
                    && !p.getProductCondition().isBlank()) {

                conditions.add(
                        p.getProductCondition().trim().toUpperCase());
            }
        }

        return conditions;
    }

    public TreeSet<Product> buildSortedUniqueCatalog(
            List<Product> source) {

        return new TreeSet<>(source);
    }

    public PriorityQueue<Product> buildUrgentRestockQueue(
            List<Product> source) {

        PriorityQueue<Product> queue = new PriorityQueue<>(
                Comparator.comparingInt(
                        (Product p) -> p.getStock() - p.getMinStock())
                        .thenComparingInt(Product::getStock)
                        .thenComparing(Product::getProductName,
                                String.CASE_INSENSITIVE_ORDER)
        );

        for (Product p : source) {
            if (p.getStock() <= p.getMinStock()) {
                queue.offer(p);
            }
        }

        return queue;
    }

    public int removeZeroStockWithIterator(
            List<Product> mutableList) {

        int removed = 0;
        Iterator<Product> it = mutableList.iterator();

        while (it.hasNext()) {
            if (it.next().getStock() <= 0) {
                it.remove();
                removed++;
            }
        }

        return removed;
    }

    public List<String> buildReverseOrderNames(
            List<Product> source) {

        List<String> reversed = new ArrayList<>(source.size());

        ListIterator<Product> listIt =
                source.listIterator(source.size());

        while (listIt.hasPrevious()) {
            reversed.add(listIt.previous().getProductName());
        }

        return reversed;
    }

    // ==================== CSV EXPORT ====================

    public int exportProductsToCsv(
            List<Product> items, String filePath)
            throws DataImportExportException {

        if (filePath == null || filePath.isBlank()) {
            throw new DataImportExportException(
                    "Export path cannot be empty.", "");
        }

        File target = new File(filePath.trim());
        File parent = target.getParentFile();

        if (parent != null && !parent.exists()
                && !parent.mkdirs()) {

            throw new DataImportExportException(
                    "Unable to create export directory.", filePath);
        }

        int count = 0;

        try (FileWriter writer = new FileWriter(target)) {

            writer.write(Product.csvHeader());
            writer.write(System.lineSeparator());

            for (Product p : items) {
                writer.write(p.toCsvRow());
                writer.write(System.lineSeparator());
                count++;
            }

            recordAction("Exported " + count
                    + " products to " + target.getPath());

            return count;

        } catch (IOException e) {
            throw new DataImportExportException(
                    "Failed to write CSV export.", filePath, e);
        }
    }

    // ==================== CSV IMPORT ====================

    public CsvImportSummary importProductsFromCsv(
            String filePath, boolean persistToDb)
            throws DataImportExportException, SQLException {

        if (filePath == null || filePath.isBlank()) {
            throw new DataImportExportException(
                    "Import path cannot be empty.", "");
        }

        File source = new File(filePath.trim());

        if (!source.exists() || !source.isFile()) {
            throw new DataImportExportException(
                    "CSV file does not exist.", filePath);
        }

        List<Product> validProducts = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        int lineNumber = 0;
        int persisted = 0;

        try (FileReader fr = new FileReader(source);
             BufferedReader reader = new BufferedReader(fr)) {

            String line;

            while ((line = reader.readLine()) != null) {

                lineNumber++;
                String trimmed = line.trim();

                if (trimmed.isEmpty()) {
                    continue;
                }

                if (lineNumber == 1
                        && (trimmed.toLowerCase().startsWith("product_id,")
                        || trimmed.toLowerCase().startsWith("product_name,"))) {
                    continue;
                }

                try {
                    Product parsed =
                            parseCsvProductRow(trimmed, persistToDb);

                    validProducts.add(parsed);

                    if (persistToDb) {
                        if (products.existsActiveByNameAndCategory(parsed.getProductName(), parsed.getCategoryId())) {
                            errors.add("Line " + lineNumber + ": Skipped existing product '" + parsed.getProductName() + "'.");
                        } else {
                            add(parsed.getProductName(),
                                    parsed.getCategoryId(),
                                    parsed.getPrice(),
                                    parsed.getCostPrice(),
                                    parsed.getStock(),
                                    parsed.getMinStock(),
                                    parsed.getExpiryDate(),
                                    parsed.getProductCondition(),
                                    parsed.getBarcode(),
                                    parsed.isPerishable());

                            persisted++;
                        }
                    }

                } catch (ValidationException
                         | NumberFormatException
                         | DateTimeParseException
                         | SQLException e) {

                    errors.add("Line " + lineNumber
                            + ": " + e.getMessage());
                }
            }

        } catch (IOException e) {

            throw new DataImportExportException(
                    "Failed to read CSV file.",
                    filePath, lineNumber, e);

        } finally {

            recordAction("CSV import read "
                    + validProducts.size() + " valid rows, "
                    + errors.size() + " errors from "
                    + source.getName());
        }

        return new CsvImportSummary(
                validProducts, persisted, errors);
    }

    private Product parseCsvProductRow(
            String row, boolean validateCategoryInDb)
            throws SQLException {

        List<String> cols = splitCsvLine(row);

        String name;
        int categoryId;
        String categoryName = null;
        BigDecimal price;
        BigDecimal cost;
        int stock;
        int minStock;
        LocalDate expiry;
        String condition;

        if (cols.size() == 10) {

            name = cols.get(1);
            categoryId = ConsoleUtils.parsePositiveIntStrict(
                    cols.get(2), "category_id");
            categoryName = cols.get(3).trim();

            price = new BigDecimal(cols.get(4).trim());
            cost = new BigDecimal(cols.get(5).trim());
            stock = Integer.parseInt(cols.get(6).trim());
            minStock = Integer.parseInt(cols.get(7).trim());

            expiry = cols.get(8).trim().isEmpty()
                    ? null : LocalDate.parse(cols.get(8).trim());

            condition = cols.get(9).trim().isEmpty()
                    ? "Good" : cols.get(9).trim();

        } else if (cols.size() == 8) {

            name = cols.get(0);

            categoryId = ConsoleUtils.parsePositiveIntStrict(
                    cols.get(1), "category_id");

            price = new BigDecimal(cols.get(2).trim());
            cost = new BigDecimal(cols.get(3).trim());
            stock = Integer.parseInt(cols.get(4).trim());
            minStock = Integer.parseInt(cols.get(5).trim());

            expiry = cols.get(6).trim().isEmpty()
                    ? null : LocalDate.parse(cols.get(6).trim());

            condition = cols.get(7).trim().isEmpty()
                    ? "Good" : cols.get(7).trim();

        } else {

            throw new ValidationException(
                    "csv",
                    "Expected 8 or 10 CSV columns, found "
                            + cols.size());
        }

        if (validateCategoryInDb) {
            if (categoryName != null && !categoryName.isBlank()) {
                categoryId = categories.findOrCreateByName(categoryName);
            }
            return validated(0, name, categoryId, price, cost,
                    stock, minStock, expiry, condition);
        }

        return validatedFieldsOnly(0, name, categoryId,
                price, cost, stock, minStock, expiry, condition);
    }

    private List<String> splitCsvLine(String line) {

        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {

            char ch = line.charAt(i);

            if (ch == '"') {

                if (inQuotes && i + 1 < line.length()
                        && line.charAt(i + 1) == '"') {

                    current.append('"');
                    i++;

                } else {
                    inQuotes = !inQuotes;
                }

            } else if (ch == ',' && !inQuotes) {

                fields.add(current.toString());
                current.setLength(0);

            } else {
                current.append(ch);
            }
        }

        fields.add(current.toString());
        return fields;
    }

    // ==================== BYTE STREAM BACKUP ====================

    public long[] backupFileWithByteStreams(
            String sourcePath, String destinationPath)
            throws DataImportExportException {

        if (sourcePath == null || sourcePath.isBlank()
                || destinationPath == null
                || destinationPath.isBlank()) {

            throw new DataImportExportException(
                    "Source and destination paths are required.",
                    String.valueOf(sourcePath));
        }

        File src = new File(sourcePath.trim());
        File dst = new File(destinationPath.trim());

        if (!src.exists() || !src.isFile()) {
            throw new DataImportExportException(
                    "Source file not found.", sourcePath);
        }

        File parent = dst.getParentFile();

        if (parent != null && !parent.exists()
                && !parent.mkdirs()) {

            throw new DataImportExportException(
                    "Cannot create backup directory.",
                    destinationPath);
        }

        long totalBytes = 0;
        long checksum = 0;

        byte[] buffer = new byte[4096];

        try (FileInputStream fis = new FileInputStream(src);
             FileOutputStream fos = new FileOutputStream(dst)) {

            int read;

            while ((read = fis.read(buffer)) != -1) {

                fos.write(buffer, 0, read);
                totalBytes += read;

                for (int i = 0; i < read; i++) {
                    checksum = (checksum
                            + (buffer[i] & 0xFF)) % 65535;
                }
            }

            recordAction("Backed up " + totalBytes
                    + " bytes to " + dst.getPath());

            return new long[]{totalBytes, checksum};

        } catch (IOException e) {

            throw new DataImportExportException(
                    "Byte-stream backup failed.",
                    sourcePath, e);
        }
    }

    // ==================== STREAM TOKENIZER ====================

    public List<StockAdjustmentTokenEntry>
    parseStockAdjustmentsWithTokenizer(
            String filePath, boolean applyToDb)
            throws DataImportExportException, SQLException {

        if (filePath == null || filePath.isBlank()) {
            throw new DataImportExportException(
                    "File path is required.", "");
        }

        File file = new File(filePath.trim());

        if (!file.exists() || !file.isFile()) {
            throw new DataImportExportException(
                    "Adjustment file not found.", filePath);
        }

        List<StockAdjustmentTokenEntry> entries =
                new ArrayList<>();

        try (FileReader reader = new FileReader(file)) {

            StreamTokenizer tokenizer =
                    new StreamTokenizer(reader);

            tokenizer.eolIsSignificant(true);
            tokenizer.commentChar('#');
            tokenizer.quoteChar('"');

            while (tokenizer.nextToken()
                    != StreamTokenizer.TT_EOF) {

                if (tokenizer.ttype == StreamTokenizer.TT_EOL) {
                    continue;
                }

                if (tokenizer.ttype != StreamTokenizer.TT_NUMBER) {
                    throw new DataImportExportException(
                            "Expected numeric product ID",
                            filePath, tokenizer.lineno(), null);
                }

                int productId = (int) tokenizer.nval;

                if (tokenizer.nextToken()
                        != StreamTokenizer.TT_NUMBER) {

                    throw new DataImportExportException(
                            "Expected numeric new stock",
                            filePath, tokenizer.lineno(), null);
                }

                int newStock = (int) tokenizer.nval;

                String remarks = "Batch tokenizer adjustment";

                int next = tokenizer.nextToken();

                if (next == '"' || next == StreamTokenizer.TT_WORD) {
                    remarks = tokenizer.sval;

                } else if (next != StreamTokenizer.TT_EOL
                        && next != StreamTokenizer.TT_EOF) {

                    throw new DataImportExportException(
                            "Unexpected token after stock quantity",
                            filePath, tokenizer.lineno(), null);
                }

                if (productId <= 0 || newStock < 0) {
                    throw new DataImportExportException(
                            "Invalid product ID or negative stock",
                            filePath, tokenizer.lineno(), null);
                }

                boolean applied = false;

                if (applyToDb) {
                    applied = adjustStock(
                            productId, newStock, remarks);
                }

                entries.add(new StockAdjustmentTokenEntry(
                        productId, newStock, remarks, applied));

                while (next != StreamTokenizer.TT_EOL
                        && next != StreamTokenizer.TT_EOF) {

                    next = tokenizer.nextToken();
                }
            }

            return entries;

        } catch (IOException e) {

            throw new DataImportExportException(
                    "StreamTokenizer failed while reading file.",
                    filePath, e);
        }
    }

    // ==================== INNER CLASSES ====================

    public static class CsvImportSummary {

        private final List<Product> validProducts;
        private final int persistedCount;
        private final List<String> errors;

        public CsvImportSummary(
                List<Product> validProducts,
                int persistedCount,
                List<String> errors) {

            this.validProducts = validProducts;
            this.persistedCount = persistedCount;
            this.errors = errors;
        }

        public List<Product> getValidProducts() {
            return validProducts;
        }

        public int getPersistedCount() {
            return persistedCount;
        }

        public List<String> getErrors() {
            return errors;
        }
    }

    public static class StockAdjustmentTokenEntry {

        private final int productId;
        private final int newStock;
        private final String remarks;
        private final boolean applied;

        public StockAdjustmentTokenEntry(
                int productId, int newStock,
                String remarks, boolean applied) {

            this.productId = productId;
            this.newStock = newStock;
            this.remarks = remarks;
            this.applied = applied;
        }

        public int getProductId() {
            return productId;
        }

        public int getNewStock() {
            return newStock;
        }

        public String getRemarks() {
            return remarks;
        }

        public boolean isApplied() {
            return applied;
        }
    }

    // ==================== VALIDATION ====================

    private Product validated(
            int id, String name, int category,
            BigDecimal price, BigDecimal cost,
            int stock, int minStock,
            LocalDate expiry, String condition)
            throws SQLException {
        return validated(id, name, category, price, cost, stock, minStock, expiry, condition, null, expiry != null);
    }

    private Product validated(
            int id, String name, int category,
            BigDecimal price, BigDecimal cost,
            int stock, int minStock,
            LocalDate expiry, String condition,
            String barcode, boolean perishable)
            throws SQLException {

        Product checked = validatedFieldsOnly(
                id, name, category, price, cost,
                stock, minStock, expiry, condition, barcode, perishable);

        if (categories.findById(category).isEmpty()) {
            throw new ValidationException(
                    "categoryId",
                    "Select an existing category.");
        }

        return checked;
    }

    public Product validatedFieldsOnly(
            int id, String name, int category,
            BigDecimal price, BigDecimal cost,
            int stock, int minStock,
            LocalDate expiry, String condition) {
        return validatedFieldsOnly(id, name, category, price, cost, stock, minStock, expiry, condition, null, expiry != null);
    }

    public Product validatedFieldsOnly(
            int id, String name, int category,
            BigDecimal price, BigDecimal cost,
            int stock, int minStock,
            LocalDate expiry, String condition,
            String barcode, boolean perishable) {

        if (name == null || name.isBlank()
                || name.trim().length() > 100) {

            throw new ValidationException(
                    "productName",
                    "Product name is required (maximum 100 characters).");
        }

        if (category <= 0) {
            throw new ValidationException(
                    "categoryId", "Category ID must be positive.");
        }

        if (price == null || price.signum() < 0
                || price.scale() > 2 || price.precision() > 10) {

            throw new ValidationException(
                    "price",
                    "Selling price must be nonnegative with at most 2 decimals.");
        }

        if (cost == null || cost.signum() < 0
                || cost.scale() > 2 || cost.precision() > 10) {

            throw new ValidationException(
                    "costPrice",
                    "Cost price must be nonnegative with at most 2 decimals.");
        }

        if (stock < 0 || minStock < 0) {
            throw new ValidationException(
                    "stock",
                    "Stock and minimum stock must be nonnegative.");
        }

        if (condition == null || condition.isBlank()
                || condition.trim().length() > 30) {

            throw new ValidationException(
                    "productCondition",
                    "Product condition is required (maximum 30 characters).");
        }

        if (barcode != null && barcode.trim().length() > 100) {
            throw new ValidationException(
                    "barcode",
                    "Barcode must not exceed 100 characters.");
        }

        return new Product(
                id, name.trim(), category, null,
                price, cost, stock, minStock,
                expiry, condition.trim(),
                barcode, perishable, true);
    }
}
