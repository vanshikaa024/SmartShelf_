package NotificationManagement;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Data access object for inventory notifications.
 */
public class NotificationDAO {

    public void createIfUnreadNotExists(Connection con, Integer productId,
                                        String notificationType, String message) throws SQLException {
        String sql = "INSERT INTO notifications (product_id, notification_type, message) "
                + "SELECT ?, ?, ? WHERE NOT EXISTS ("
                + "SELECT 1 FROM notifications WHERE product_id <=> ? AND notification_type = ? AND is_read = FALSE)";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            if (productId == null) {
                ps.setNull(1, Types.INTEGER);
                ps.setNull(4, Types.INTEGER);
            } else {
                ps.setInt(1, productId);
                ps.setInt(4, productId);
            }
            ps.setString(2, notificationType);
            ps.setString(3, message);
            ps.setString(5, notificationType);
            ps.executeUpdate();
        }
    }

    public List<Notification> findUnread(Connection con) throws SQLException {
        List<Notification> notifications = new ArrayList<>();
        String sql = "SELECT * FROM notifications WHERE is_read = FALSE ORDER BY created_at DESC, notification_id DESC";
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                notifications.add(new Notification(
                        rs.getInt("notification_id"),
                        (Integer) rs.getObject("product_id"),
                        rs.getString("notification_type"),
                        rs.getString("message"),
                        rs.getBoolean("is_read"),
                        rs.getTimestamp("created_at")
                ));
            }
        }
        return notifications;
    }

<<<<<<< HEAD
    public void upsertUnread(Connection con, Integer productId,
                             String notificationType, String message) throws SQLException {
        String updateSql = "UPDATE notifications SET message = ? "
                + "WHERE product_id <=> ? AND notification_type = ? AND is_read = FALSE";
        try (PreparedStatement ps = con.prepareStatement(updateSql)) {
            ps.setString(1, message);
            if (productId == null) {
                ps.setNull(2, Types.INTEGER);
            } else {
                ps.setInt(2, productId);
            }
            ps.setString(3, notificationType);
            if (ps.executeUpdate() > 0) {
                return;
            }
        }
        createIfUnreadNotExists(con, productId, notificationType, message);
    }

    public int markProductNotificationsRead(Connection con, int productId,
                                            String notificationType) throws SQLException {
        String sql = "UPDATE notifications SET is_read = TRUE "
                + "WHERE product_id = ? AND notification_type = ? AND is_read = FALSE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ps.setString(2, notificationType);
            return ps.executeUpdate();
        }
    }

    public int resolveStaleLowStockNotifications(Connection con) throws SQLException {
        String sql = "UPDATE notifications n "
                + "JOIN products p ON n.product_id = p.product_id "
                + "SET n.is_read = TRUE "
                + "WHERE n.notification_type = 'LOW_STOCK' AND n.is_read = FALSE "
                + "AND (p.is_active = FALSE OR COALESCE(("
                + "SELECT SUM(b.remaining_quantity) FROM batches b "
                + "WHERE b.product_id = p.product_id AND b.batch_status = 'ACTIVE' "
                + "AND b.remaining_quantity > 0 AND (b.expiry_date IS NULL OR b.expiry_date >= CURDATE())"
                + "), 0) > p.min_stock)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            return ps.executeUpdate();
        }
    }

    public int countUnreadByType(Connection con, String notificationType) throws SQLException {
        String sql = "SELECT COUNT(*) FROM notifications WHERE notification_type = ? AND is_read = FALSE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, notificationType);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

=======
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
    public boolean markAsRead(Connection con, int notificationId) throws SQLException {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE notification_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, notificationId);
            return ps.executeUpdate() == 1;
        }
    }
}
