package UserManagement;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

/**
 * Handles password hashing, user authentication, and user management validation.
 */
public class UserService {

    private final UserDAO dao = new UserDAO();

    public Optional<User> login(String username, String password) throws SQLException {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            return Optional.empty();
        }
        String name = username.trim();
        String stored = dao.getPasswordHash(name);
        if (stored == null || !verify(password, stored)) {
            return Optional.empty();
        }
        return dao.authenticate(name);
    }

    public boolean hasAnyUsers() throws SQLException {
        return dao.countUsers() > 0;
    }

    public void createUser(String username, String password, String role) throws SQLException {
        if (username == null || username.isBlank() || username.trim().length() > 50) {
            throw new IllegalArgumentException("Username is required (maximum 50 characters).");
        }
        String trimmedUsername = username.trim();
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters.");
        }
        String normalizedRole = (role == null || role.isBlank()) ? "STAFF" : role.trim().toUpperCase();
        if (!normalizedRole.equals("ADMIN") && !normalizedRole.equals("STAFF")) {
            throw new IllegalArgumentException("Role must be ADMIN or STAFF.");
        }
        if (dao.existsByUsername(trimmedUsername)) {
            throw new IllegalArgumentException("Username '" + trimmedUsername + "' already exists. Please choose another.");
        }
        dao.create(trimmedUsername, hash(password), normalizedRole);
    }

    public void signUp(String username, String password, String confirmPassword, String role) throws SQLException {
        if (password == null || !password.equals(confirmPassword)) {
            throw new IllegalArgumentException("Password and confirmation password do not match.");
        }
        createUser(username, password, role);
    }

    public List<User> listUsers() throws SQLException {
        return dao.findAll();
    }

    public boolean setUserStatus(int userId, boolean active) throws SQLException {
        if (userId <= 0) {
            throw new IllegalArgumentException("User ID must be positive.");
        }
        return dao.updateStatus(userId, active);
    }

    private String hash(String value) {
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            byte[] key = derive(value.toCharArray(), salt, 210000);
            return "pbkdf2$210000$"
                    + Base64.getEncoder().encodeToString(salt) + "$"
                    + Base64.getEncoder().encodeToString(key);
        } catch (Exception e) {
            throw new IllegalStateException("Password hashing failed", e);
        }
    }

    private boolean verify(String value, String encoded) {
        try {
            String[] parts = encoded.split("\\$");
            if (parts.length != 4 || !parts[0].equals("pbkdf2")) {
                return false;
            }
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            byte[] actual = derive(value.toCharArray(), Base64.getDecoder().decode(parts[2]), Integer.parseInt(parts[1]));
            return MessageDigest.isEqual(expected, actual);
        } catch (Exception e) {
            return false;
        }
    }

    private byte[] derive(char[] password, byte[] salt, int rounds) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password, salt, rounds, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }
}
