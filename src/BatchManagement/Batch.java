package BatchManagement;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Batch {
    private final int batchId;
    private final int productId;
    private final String productName;
    private final String batchNumber;
    private final LocalDate purchaseDate;
    private final BigDecimal purchasePrice;
    private final int originalQuantity;
    private final int remainingQuantity;
    private final LocalDate expiryDate;
    private final String batchStatus;

    public Batch(int batchId, int productId, String productName, String batchNumber,
                 BigDecimal purchasePrice, int originalQuantity, int remainingQuantity, LocalDate expiryDate) {
        this(batchId, productId, productName, batchNumber, null, purchasePrice,
                originalQuantity, remainingQuantity, expiryDate, "ACTIVE");
    }

    public Batch(int batchId, int productId, String productName, String batchNumber,
                 LocalDate purchaseDate, BigDecimal purchasePrice, int originalQuantity,
                 int remainingQuantity, LocalDate expiryDate, String batchStatus) {
        this.batchId = batchId;
        this.productId = productId;
        this.productName = productName;
        this.batchNumber = batchNumber;
        this.purchaseDate = purchaseDate;
        this.purchasePrice = purchasePrice;
        this.originalQuantity = originalQuantity;
        this.remainingQuantity = remainingQuantity;
        this.expiryDate = expiryDate;
        this.batchStatus = batchStatus;
    }

    public int getBatchId() { return batchId; }
    public int getProductId() { return productId; }
    public String getProductName() { return productName; }
    public String getBatchNumber() { return batchNumber; }
    public LocalDate getPurchaseDate() { return purchaseDate; }
    public BigDecimal getPurchasePrice() { return purchasePrice; }
    public int getOriginalQuantity() { return originalQuantity; }
    public int getRemainingQuantity() { return remainingQuantity; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public String getBatchStatus() { return batchStatus; }
}
