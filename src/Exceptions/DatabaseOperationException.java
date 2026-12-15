package Exceptions;

import java.sql.SQLException;

/**
 * Checked exception wrapping low-level JDBC errors with operation context.
 */
public class DatabaseOperationException extends Exception {
    private static final long serialVersionUID = 1L;

    private final String operation;

    public DatabaseOperationException(String operation, SQLException cause) {
        super("Database operation '" + operation + "' failed: " + cause.getMessage(), cause);
        this.operation = operation;
    }

    public String getOperation() {
        return operation;
    }
}
