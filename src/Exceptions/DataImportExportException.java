package Exceptions;

/**
 * Checked exception representing file import, export, or parsing failures.
 * Callers must handle or propagate this exception explicitly via {@code throws}.
 */
public class DataImportExportException extends Exception {
    private static final long serialVersionUID = 1L;

    private final String filePath;
    private final int lineNumber;

    public DataImportExportException(String message, String filePath) {
        this(message, filePath, -1, null);
    }

    public DataImportExportException(String message, String filePath, Throwable cause) {
        this(message, filePath, -1, cause);
    }

    public DataImportExportException(String message, String filePath, int lineNumber, Throwable cause) {
        super(message + (lineNumber > 0 ? " (line " + lineNumber + ")" : "") + " [" + filePath + "]", cause);
        this.filePath = filePath;
        this.lineNumber = lineNumber;
    }

    public String getFilePath() {
        return filePath;
    }

    public int getLineNumber() {
        return lineNumber;
    }
}
