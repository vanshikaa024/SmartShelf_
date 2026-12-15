package UserManagement;

import Database.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data access object for user authentication and administration.
 */
public class UserDAO {

    public Optional<User> authenticate(String username) throws SQLException {
        String sql = "SELECT user_id, username, role, status FROM users WHERE username = ? AND status = TRUE";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, username);
            try (ResultSet r = p.executeQuery()) {
                return r.next()
                        ? Optional.of(new User(r.getInt("user_id"), r.getString("username"), r.getString("role"), r.getBoolean("status")))
                        : Optional.empty();
            }
        }
    }

    public String getPasswordHash(String username) throws SQLException {
        String sql = "SELECT password_hash FROM users WHERE username = ? AND status = TRUE";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, username);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getString(1) : null;
            }
        }
    }

    public boolean existsByUsername(String username) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE LOWER(username) = LOWER(?) LIMIT 1";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, username);
            try (ResultSet r = p.executeQuery()) {
                return r.next();
            }
        }
    }

    public void create(String username, String encodedPassword, String role) throws SQLException {
        String sql = "INSERT INTO users(username, password_hash, role, status) VALUES(?, ?, ?, TRUE)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, username);
            p.setString(2, encodedPassword);
            p.setString(3, role);
            p.executeUpdate();
        }
    }

    public int countUsers() throws SQLException {
        String sql = "SELECT COUNT(*) FROM users";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql);
             ResultSet r = p.executeQuery()) {
            return r.next() ? r.getInt(1) : 0;
        }
    }

    public List<User> findAll() throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT user_id, username, role, status FROM users ORDER BY user_id";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql);
             ResultSet r = p.executeQuery()) {
            while (r.next()) {
                users.add(new User(
                        r.getInt("user_id"),
                        r.getString("username"),
                        r.getString("role"),
                        r.getBoolean("status")
                ));
            }
        }
        return users;
    }

    public boolean updateStatus(int userId, boolean active) throws SQLException {
        String sql = "UPDATE users SET status = ? WHERE user_id = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setBoolean(1, active);
            p.setInt(2, userId);
            return p.executeUpdate() == 1;
        }
    }
}
