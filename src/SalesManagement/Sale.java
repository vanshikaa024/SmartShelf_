package SalesManagement;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class Sale {
    private Integer saleId;
    private Timestamp saleDate;
    private BigDecimal totalAmount;
    private final List<SaleItem> items;
    private final List<String> lowStockAlerts = new ArrayList<>();

    public Sale(List<SaleItem> items) {
        this.items = items;
    }

    public Integer getSaleId() {
        return saleId;
    }

    public void setSaleId(Integer saleId) {
        this.saleId = saleId;
    }

    public Timestamp getSaleDate() {
        return saleDate;
    }

    public void setSaleDate(Timestamp saleDate) {
        this.saleDate = saleDate;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public List<SaleItem> getItems() {
        return items;
    }

    public List<String> getLowStockAlerts() {
        return lowStockAlerts;
    }

    public void addLowStockAlert(String alert) {
        if (alert != null && !alert.isBlank()) {
            lowStockAlerts.add(alert);
        }
    }
}
