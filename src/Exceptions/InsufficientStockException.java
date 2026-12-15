package Exceptions;

/**
 * Unchecked domain exception thrown when requested sale or transfer quantity exceeds available stock.
 */
public class InsufficientStockException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    private final int productId;
    private final int availableStock;
    private final int requestedQuantity;

    public InsufficientStockException(int productId, String productName, int availableStock, int requestedQuantity) {
        super("Insufficient stock for " + productName + " (available: " + availableStock
                + ", requested: " + requestedQuantity + ").");
        this.productId = productId;
        this.availableStock = availableStock;
        this.requestedQuantity = requestedQuantity;
    }

    public int getProductId() {
        return productId;
    }

    public int getAvailableStock() {
        return availableStock;
    }

    public int getRequestedQuantity() {
        return requestedQuantity;
    }
}
