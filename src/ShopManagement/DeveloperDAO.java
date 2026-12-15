package ShopManagement;

import Database.DBConnection;
import java.sql.*;

public class DeveloperDAO {

    public int createShop(
        String shopName,
        int ownerUserId,
        int developerId
    ) throws SQLException {

        String insertShop =
            "INSERT INTO shops (shop_name) VALUES (?)";

        String assignOwner =
            "INSERT INTO shop_users (shop_id, user_id, role) " +
            "VALUES (?, ?, 'OWNER')";

        String audit =
            "INSERT INTO audit_logs " +
            "(actor_type, actor_id, shop_id, action, details) " +
            "VALUES ('DEVELOPER', ?, ?, 'SHOP_CREATED', ?)";

        try (Connection con = DBConnection.getConnection()) {

            con.setAutoCommit(false);

            try {
                // Verify that the proposed owner exists and is active.
                try (PreparedStatement ps = con.prepareStatement(
                    "SELECT user_id FROM users " +
                    "WHERE user_id = ? AND status = TRUE")) {

                    ps.setInt(1, ownerUserId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException(
                                "Owner account does not exist or is inactive."
                            );
                        }
                    }
                }

                int shopId;

                try (PreparedStatement ps = con.prepareStatement(
                    insertShop, Statement.RETURN_GENERATED_KEYS)) {

                    ps.setString(1, shopName.trim());
                    ps.executeUpdate();

                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (!rs.next()) {
                            throw new SQLException(
                                "Could not create shop."
                            );
                        }

                        shopId = rs.getInt(1);
                    }
                }

                try (PreparedStatement ps = con.prepareStatement(assignOwner)) {
                    ps.setInt(1, shopId);
                    ps.setInt(2, ownerUserId);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = con.prepareStatement(audit)) {
                    ps.setInt(1, developerId);
                    ps.setInt(2, shopId);
                    ps.setString(3,
                        "Created " + shopName +
                        " and assigned owner user ID " + ownerUserId);
                    ps.executeUpdate();
                }

                con.commit();
                return shopId;

            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    public void transferOwnership(
        int shopId,
        int newOwnerUserId,
        int developerId
    ) throws SQLException {

        try (Connection con = DBConnection.getConnection()) {

            con.setAutoCommit(false);

            try {
                // Lock shop while transferring ownership.
                try (PreparedStatement ps = con.prepareStatement(
                    "SELECT shop_id FROM shops " +
                    "WHERE shop_id = ? FOR UPDATE")) {

                    ps.setInt(1, shopId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Shop not found.");
                        }
                    }
                }

                // Check new owner's account.
                try (PreparedStatement ps = con.prepareStatement(
                    "SELECT user_id FROM users " +
                    "WHERE user_id = ? AND status = TRUE")) {

                    ps.setInt(1, newOwnerUserId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException(
                                "New owner account is not active."
                            );
                        }
                    }
                }

                // Revoke previous owner's shop access.
                try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE shop_users SET status = FALSE " +
                    "WHERE shop_id = ? AND role = 'OWNER'")) {

                    ps.setInt(1, shopId);
                    ps.executeUpdate();
                }

                // Give ownership to the new owner.
                try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO shop_users " +
                    "(shop_id, user_id, role, status) " +
                    "VALUES (?, ?, 'OWNER', TRUE) " +
                    "ON DUPLICATE KEY UPDATE " +
                    "role = 'OWNER', status = TRUE")) {

                    ps.setInt(1, shopId);
                    ps.setInt(2, newOwnerUserId);
                    ps.executeUpdate();
                }

                // Record the ownership transfer.
                try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO audit_logs " +
                    "(actor_type, actor_id, shop_id, action, details) " +
                    "VALUES ('DEVELOPER', ?, ?, 'OWNERSHIP_TRANSFER', ?)")) {

                    ps.setInt(1, developerId);
                    ps.setInt(2, shopId);
                    ps.setString(3,
                        "New owner user ID: " + newOwnerUserId);
                    ps.executeUpdate();
                }

                con.commit();

            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    public boolean updateShopStatus(
        int shopId,
        String status,
        int developerId
    ) throws SQLException {

        if (!"ACTIVE".equals(status) &&
            !"SUSPENDED".equals(status)) {
            throw new IllegalArgumentException("Invalid shop status.");
        }

        try (Connection con = DBConnection.getConnection()) {

            con.setAutoCommit(false);

            try {
                String update =
                    "UPDATE shops SET status = ? WHERE shop_id = ?";

                int changed;

                try (PreparedStatement ps = con.prepareStatement(update)) {
                    ps.setString(1, status);
                    ps.setInt(2, shopId);
                    changed = ps.executeUpdate();
                }

                if (changed == 0) {
                    con.rollback();
                    return false;
                }

                String audit =
                    "INSERT INTO audit_logs " +
                    "(actor_type, actor_id, shop_id, action, details) " +
                    "VALUES ('DEVELOPER', ?, ?, 'SHOP_STATUS_CHANGED', ?)";

                try (PreparedStatement ps = con.prepareStatement(audit)) {
                    ps.setInt(1, developerId);
                    ps.setInt(2, shopId);
                    ps.setString(3, "Shop status changed to " + status);
                    ps.executeUpdate();
                }

                con.commit();
                return true;

            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }
}

