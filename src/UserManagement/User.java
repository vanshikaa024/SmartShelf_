package UserManagement;

/**
 * Represents an authenticated or registered SmartShelf system user.
 */
public class User {
    private final int userId;
    private final String username;
    private final String role;
    private final boolean active;

    public User(int userId, String username, String role) {
        this(userId, username, role, true);
    }

    public User(int userId, String username, String role, boolean active) {
        this.userId = userId;
        this.username = username;
        this.role = role;
        this.active = active;
    }

    public int getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }
}
