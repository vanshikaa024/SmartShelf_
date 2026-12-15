package Exceptions;

/**
 * Unchecked exception indicating that a requested SmartShelf record could not be located.
 */
public class EntityNotFoundException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final String entityType;
    private final int entityId;

    public EntityNotFoundException(String entityType, int entityId) {
        super(entityType + " with ID " + entityId + " was not found.");
        this.entityType = entityType;
        this.entityId = entityId;
    }

    public String getEntityType() {
        return entityType;
    }

    public int getEntityId() {
        return entityId;
    }
}
