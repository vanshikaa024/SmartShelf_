package BatchManagement;

import java.sql.SQLException;
import java.util.List;

public class BatchService {
    private final BatchDAO dao = new BatchDAO();

    public List<Batch> forProduct(int productId) throws SQLException {
        if (productId <= 0) {
            throw new IllegalArgumentException("Enter a valid product ID.");
        }
        return dao.findByProduct(productId);
    }

    public List<Batch> expiringWithin(int days) throws SQLException {
        if (days < 0) {
            throw new IllegalArgumentException("Days cannot be negative.");
        }
        return dao.findExpiring(days);
    }

    public List<Batch> allActiveOrRemaining() throws SQLException {
        return dao.findAllWithRemaining();
    }

    public boolean writeOffDamaged(int batchId, int quantity, String remarks) throws SQLException {
        if (batchId <= 0) {
            throw new IllegalArgumentException("Batch ID must be positive.");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Damaged quantity must be positive.");
        }
        return dao.markBatchDamaged(batchId, quantity, remarks);
    }
}
