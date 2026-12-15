package ProductManagement;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * Abstract base model demonstrating abstraction, constructor chaining ({@code this}),
 * and shared {@code static} entity counting.
 */
abstract class AbstractShelfItem {
    private static int totalItemsConstructed = 0;

    private final int id;
    private final String name;

    protected AbstractShelfItem(int id, String name) {
        this.id = id;
        this.name = name;
        totalItemsConstructed++;
    }

    public int getId() {
        return this.id;
    }

    protected String getItemName() {
        return this.name;
    }

    public static int getTotalItemsConstructed() {
        return totalItemsConstructed;
    }

    public abstract String getShelfType();

    public abstract String getHandlingInstruction();
}

/**
 * Represents a product tracked in SmartShelf inventory.
 */
public class Product extends AbstractShelfItem implements Comparable<Product> {

    /**
     * Contract for objects that can be serialized to CSV rows.
     */
    public interface CsvExportable {
        String toCsvRow();
    }

    private final int productId;
    private final String productName;
    private final int categoryId;
    private final String categoryName;
    private final BigDecimal price;
    private final BigDecimal costPrice;
    private final int stock;
    private final int minStock;
    private final LocalDate expiryDate;
    private final String productCondition;
    private final String barcode;
    private final boolean perishable;
    private final boolean active;

    public Product(int productId, String productName, int categoryId, String categoryName,
                   BigDecimal price, BigDecimal costPrice, int stock, int minStock,
                   LocalDate expiryDate, String productCondition) {
        this(productId, productName, categoryId, categoryName, price, costPrice,
                stock, minStock, expiryDate, productCondition, null, expiryDate != null, true);
    }

    public Product(int productId, String productName, int categoryId, String categoryName,
                   BigDecimal price, BigDecimal costPrice, int stock, int minStock,
                   LocalDate expiryDate, String productCondition,
                   String barcode, boolean perishable, boolean active) {
        super(productId, productName);
        this.productId = productId;
        this.productName = productName;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.price = price;
        this.costPrice = costPrice;
        this.stock = stock;
        this.minStock = minStock;
        this.expiryDate = expiryDate;
        this.productCondition = productCondition;
        this.barcode = (barcode == null || barcode.isBlank()) ? null : barcode.trim();
        this.perishable = perishable;
        this.active = active;
    }

    /**
     * Overloaded convenience constructor chaining via {@code this(...)}.
     */
    public Product(String productName, int categoryId, BigDecimal price, BigDecimal costPrice, int stock) {
        this(0, productName, categoryId, "Uncategorized", price, costPrice, stock, 5, null, "Good");
    }

    public int getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public BigDecimal getCostPrice() {
        return costPrice;
    }

    public int getStock() {
        return stock;
    }

    public int getMinStock() {
        return minStock;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public String getProductCondition() {
        return productCondition;
    }

    public String getBarcode() {
        return barcode;
    }

    public boolean isPerishable() {
        return perishable;
    }

    public boolean isActive() {
        return active;
    }

    public BigDecimal getInventoryValue() {
        if (price == null) {
            return BigDecimal.ZERO;
        }
        return price.multiply(BigDecimal.valueOf(stock));
    }

    public BigDecimal getProfitMarginPercent() {
        if (price == null || costPrice == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return price.subtract(costPrice)
                .multiply(BigDecimal.valueOf(100))
                .divide(price, 2, RoundingMode.HALF_UP);
    }

    @Override
    public String getShelfType() {
        return (perishable || expiryDate != null) ? "PERISHABLE" : "STANDARD";
    }

    @Override
    public String getHandlingInstruction() {
        if ("DAMAGED".equalsIgnoreCase(productCondition)) {
            return "Quarantine damaged item and inspect before sale.";
        }
        if (expiryDate != null) {
            return "Store under FEFO rotation (First-Expired, First-Out).";
        }
        return "Store on standard dry shelf.";
    }

    public BigDecimal calculateClearanceDiscountRate() {
        if ("DAMAGED".equalsIgnoreCase(productCondition)) {
            return new BigDecimal("0.30");
        }
        return BigDecimal.ZERO;
    }

    public String toCsvRow() {
        return productId + ","
                + escapeCsv(productName) + ","
                + categoryId + ","
                + escapeCsv(categoryName) + ","
                + price + ","
                + costPrice + ","
                + stock + ","
                + minStock + ","
                + (expiryDate == null ? "" : expiryDate) + ","
                + escapeCsv(productCondition);
    }

    public static String csvHeader() {
        return "product_id,product_name,category_id,category_name,price,cost_price,stock,min_stock,expiry_date,product_condition";
    }

    private static String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.contains(",") || trimmed.contains("\"")) {
            return "\"" + trimmed.replace("\"", "\"\"") + "\"";
        }
        return trimmed;
    }

    /**
     * Polymorphic factory returning a specialized {@link PerishableProduct} or {@link StandardProduct}.
     */
    public static Product asTypedProduct(Product source) {
        if (source == null) {
            return null;
        }
        if (source.isPerishable() || source.getExpiryDate() != null) {
            return new PerishableProduct(source, "2C-8C");
        }
        return new StandardProduct(source, "Aisle-General");
    }

    @Override
    public int compareTo(Product other) {
        if (other == null) {
            return 1;
        }
        String left = this.productName == null ? "" : this.productName;
        String right = other.productName == null ? "" : other.productName;
        int byName = left.compareToIgnoreCase(right);
        if (byName != 0) {
            return byName;
        }
        return Integer.compare(this.productId, other.productId);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Product other)) {
            return false;
        }
        if (this.productId > 0 && other.productId > 0) {
            return this.productId == other.productId;
        }
        return Objects.equals(this.productName, other.productName)
                && this.categoryId == other.categoryId;
    }

    @Override
    public int hashCode() {
        return productId > 0 ? Integer.hashCode(productId) : Objects.hash(productName, categoryId);
    }

    @Override
    public String toString() {
        return String.format("Product{#%d, name='%s', stock=%d, price=%s}",
                productId, productName, stock, price);
    }

    /**
     * Subclass representing perishable inventory with expiry-aware clearance pricing.
     */
    public static class PerishableProduct extends Product {
        private final String storageTempRange;

        public PerishableProduct(Product base, String storageTempRange) {
            super(base.getProductId(), base.getProductName(), base.getCategoryId(), base.getCategoryName(),
                    base.getPrice(), base.getCostPrice(), base.getStock(), base.getMinStock(),
                    base.getExpiryDate(), base.getProductCondition());
            this.storageTempRange = storageTempRange;
        }

        public String getStorageTempRange() {
            return storageTempRange;
        }

        public long daysUntilExpiry() {
            if (getExpiryDate() == null) {
                return Long.MAX_VALUE;
            }
            return ChronoUnit.DAYS.between(LocalDate.now(), getExpiryDate());
        }

        @Override
        public String getShelfType() {
            return "PERISHABLE (" + storageTempRange + ")";
        }

        @Override
        public String getHandlingInstruction() {
            long days = daysUntilExpiry();
            if (days < 0) {
                return "EXPIRED (" + Math.abs(days) + " days ago): Remove from shelf immediately.";
            }
            if (days <= 7) {
                return "URGENT FEFO (" + days + " days left): Prioritize front display & clearance.";
            }
            return "Keep chilled at " + storageTempRange + " (" + days + " days remaining).";
        }

        @Override
        public BigDecimal calculateClearanceDiscountRate() {
            long days = daysUntilExpiry();
            if (days < 0) {
                return BigDecimal.ONE;
            }
            if (days <= 7) {
                return new BigDecimal("0.40");
            }
            if (days <= 30) {
                return new BigDecimal("0.15");
            }
            return super.calculateClearanceDiscountRate();
        }
    }

    /**
     * Subclass representing non-perishable standard retail stock.
     */
    public static class StandardProduct extends Product {
        private final String aisleZone;

        public StandardProduct(Product base, String aisleZone) {
            super(base.getProductId(), base.getProductName(), base.getCategoryId(), base.getCategoryName(),
                    base.getPrice(), base.getCostPrice(), base.getStock(), base.getMinStock(),
                    base.getExpiryDate(), base.getProductCondition());
            this.aisleZone = aisleZone;
        }

        public String getAisleZone() {
            return aisleZone;
        }

        @Override
        public String getShelfType() {
            return "STANDARD (" + aisleZone + ")";
        }

        @Override
        public String getHandlingInstruction() {
            if ("DAMAGED".equalsIgnoreCase(getProductCondition())) {
                return "Move from " + aisleZone + " to Damaged Returns bin.";
            }
            return "Standard FIFO shelf stocking in " + aisleZone + ".";
        }
    }
}
