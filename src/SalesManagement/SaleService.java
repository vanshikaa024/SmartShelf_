package SalesManagement;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Business service and validation for sales transactions.
 */
public class SaleService {

    private final SaleDAO dao = new SaleDAO();

    public boolean recordSale(Sale sale) throws SQLException {
        if (sale == null || sale.getItems() == null || sale.getItems().isEmpty()) {
            throw new IllegalArgumentException("At least one sale item is required.");
        }
        for (SaleItem item : sale.getItems()) {
            if (item.getProductId() <= 0) {
                throw new IllegalArgumentException("Product ID must be positive.");
            }
            if (item.getQuantity() <= 0) {
                throw new IllegalArgumentException("Sale quantity must be positive.");
            }
        }
        return dao.recordSale(sale);
    }

    public List<Map<String, Object>> getRecentSales() throws SQLException {
        return dao.getRecentSales();
    }

    public List<Map<String, Object>> getSaleItems(int saleId) throws SQLException {
        if (saleId <= 0) {
            throw new IllegalArgumentException("Sale ID must be positive.");
        }
        return dao.getSaleItems(saleId);
    }
}
