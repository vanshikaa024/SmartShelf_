package Exceptions;

/**
 * Unchecked exception thrown when user or file input violates SmartShelf business rules.
 * Extends {@link IllegalArgumentException} for seamless compatibility with existing CLI menus.
 */
public class ValidationException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    private final String fieldName;

    public ValidationException(String message) {
        this("general", message);
    }

    public ValidationException(String fieldName, String message) {
        super(message);
        this.fieldName = fieldName;
    }

    public String getFieldName() {
        return fieldName;
    }
}
