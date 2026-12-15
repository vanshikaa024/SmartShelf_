package UI;

import Exceptions.ValidationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.function.Predicate;

/**
 * Shared terminal input, String/Wrapper, Generic, and thread-safe audit helpers
 * for all SmartShelf CLI menus.
 */
public final class ConsoleUtils {

    /**
     * Thread-safe buffer storing concurrent and session-level operational events.
     */
    private static final StringBuffer AUDIT_LOG_BUFFER = new StringBuffer();
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private ConsoleUtils() {
    }

    /**
     * Generic result wrapper demonstrating generic type parameters and diamond operator usage.
     */
    public static class OperationResult<T> {
        private final boolean success;
        private final String message;
        private final T data;

        public OperationResult(boolean success, String message, T data) {
            this.success = success;
            this.message = message;
            this.data = data;
        }

        public static <T> OperationResult<T> ok(String message, T data) {
            return new OperationResult<>(true, message, data);
        }

        public static <T> OperationResult<T> fail(String message) {
            return new OperationResult<>(false, message, null);
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }

        public T getData() {
            return data;
        }
    }

    /**
     * Generic bounded cache demonstrating type-safe HashMap storage.
     */
    public static class KeyValueCache<K, V> {
        private final Map<K, V> store = new HashMap<>();

        public void put(K key, V value) {
            store.put(key, value);
        }

        public V get(K key) {
            return store.get(key);
        }

        public boolean contains(K key) {
            return store.containsKey(key);
        }

        public int size() {
            return store.size();
        }

        public void clear() {
            store.clear();
        }

        public List<V> valuesCopy() {
            return new ArrayList<>(store.values());
        }
    }

    public static int readInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }

    public static int readPositiveInt(Scanner sc, String prompt) {
        while (true) {
            int value = readInt(sc, prompt);
            if (value > 0) {
                return value;
            }
            System.out.println("Value must be greater than zero.");
        }
    }

    public static int readNonNegativeInt(Scanner sc, String prompt) {
        while (true) {
            int value = readInt(sc, prompt);
            if (value >= 0) {
                return value;
            }
            System.out.println("Value cannot be negative.");
        }
    }

    public static BigDecimal readPositiveAmount(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                BigDecimal value = new BigDecimal(sc.nextLine().trim());
                if (value.compareTo(BigDecimal.ZERO) > 0) {
                    return value;
                }
                System.out.println("Amount must be greater than zero.");
            } catch (NumberFormatException e) {
                System.out.println("Enter a valid decimal amount.");
            }
        }
    }

    public static BigDecimal readNonNegativeAmount(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                BigDecimal value = new BigDecimal(sc.nextLine().trim());
                if (value.compareTo(BigDecimal.ZERO) >= 0) {
                    return value;
                }
                System.out.println("Amount cannot be negative.");
            } catch (NumberFormatException e) {
                System.out.println("Enter a valid decimal amount.");
            }
        }
    }

    public static LocalDate readOptionalDate(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = sc.nextLine().trim();
            if (input.isEmpty()) {
                return null;
            }
            try {
                return LocalDate.parse(input);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date format. Use YYYY-MM-DD.");
            }
        }
    }

    public static String readNonEmpty(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = sc.nextLine().trim();
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println("Input cannot be empty.");
        }
    }

    public static boolean confirm(Scanner sc, String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim().equalsIgnoreCase("Y");
    }

    // ==================== String, StringBuilder & StringBuffer Helpers ====================

    /**
     * Demonstrates String immutability (original string stays unchanged) and String pool interning.
     */
    public static String canonicalizeCode(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            throw new ValidationException("code", "Code cannot be empty.");
        }
        String normalized = rawCode.trim().toUpperCase().replaceAll("\\s+", "-");
        return normalized.intern();
    }

    /**
     * Builds a formatted terminal receipt or summary block using {@link StringBuilder}.
     */
    public static String formatReceipt(String title, List<String> lines, String footer) {
        StringBuilder sb = new StringBuilder(256);
        String border = buildSeparatorLine('=', 50);
        sb.append('\n').append(border).append('\n');
        sb.append("  ").append(title).append('\n');
        sb.append(border).append('\n');
        if (lines != null) {
            for (String line : lines) {
                sb.append(line).append('\n');
            }
        }
        sb.append(buildSeparatorLine('-', 50)).append('\n');
        if (footer != null && !footer.isBlank()) {
            sb.append(footer).append('\n');
        }
        sb.append(border);
        return sb.toString();
    }

    public static String buildSeparatorLine(char symbol, int length) {
        StringBuilder sb = new StringBuilder(Math.max(0, length));
        for (int i = 0; i < length; i++) {
            sb.append(symbol);
        }
        return sb.toString();
    }

    /**
     * Appends an entry to the thread-safe {@link StringBuffer} audit log.
     */
    public static void appendAuditLog(String source, String message) {
        String time = LocalTime.now().format(TIME_FMT);
        AUDIT_LOG_BUFFER.append('[')
                .append(time)
                .append("] [")
                .append(Thread.currentThread().getName())
                .append("] ")
                .append(source)
                .append(": ")
                .append(message)
                .append('\n');
    }

    public static String getAuditLogSnapshot() {
        return AUDIT_LOG_BUFFER.toString();
    }

    public static void clearAuditLog() {
        AUDIT_LOG_BUFFER.setLength(0);
    }

    // ==================== Wrapper Classes & Strict Validation Helpers ====================

    public static int parsePositiveIntStrict(String raw, String fieldName) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException(fieldName, fieldName + " is required.");
        }
        try {
            Integer boxed = Integer.valueOf(raw.trim());
            int value = boxed; // unboxing
            if (value <= 0) {
                throw new ValidationException(fieldName, fieldName + " must be greater than zero.");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldName, fieldName + " must be a valid integer: '" + raw + "'.");
        }
    }

    public static Integer parseIntegerWrapper(String raw, Integer fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Integer.valueOf(raw.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static Double parseDoubleWrapper(String raw, String fieldName) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException(fieldName, fieldName + " cannot be blank.");
        }
        try {
            Double parsed = Double.valueOf(raw.trim());
            if (parsed.isNaN() || parsed.isInfinite()) {
                throw new ValidationException(fieldName, fieldName + " must be a finite number.");
            }
            return parsed;
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldName, "Invalid decimal value for " + fieldName + ": '" + raw + "'.");
        }
    }

    public static boolean parseBooleanFlag(String raw) {
        if (raw == null) {
            return false;
        }
        String normalized = raw.trim().toLowerCase();
        return normalized.equals("y") || normalized.equals("yes") || Boolean.parseBoolean(normalized);
    }

    /**
     * Analyzes character composition using {@link Character} wrapper utilities.
     * Returns [letters, digits, others].
     */
    public static int[] countCharacterTypes(String text) {
        int[] counts = new int[3];
        if (text == null) {
            return counts;
        }
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (Character.isLetter(ch)) {
                counts[0]++;
            } else if (Character.isDigit(ch)) {
                counts[1]++;
            } else if (!Character.isWhitespace(ch)) {
                counts[2]++;
            }
        }
        return counts;
    }

    // ==================== Generic Bounded & Wildcard Utilities ====================

    public static <T extends Comparable<T>> List<T> sortedCopy(List<T> source) {
        List<T> copy = new ArrayList<>(source);
        Collections.sort(copy);
        return copy;
    }

    public static double sumNumbers(List<? extends Number> numbers) {
        double total = 0.0;
        if (numbers != null) {
            for (Number n : numbers) {
                if (n != null) {
                    total += n.doubleValue();
                }
            }
        }
        return total;
    }

    public static <T> void copyMatching(List<? extends T> source,
                                          List<? super T> destination,
                                          Predicate<? super T> filter) {
        if (source == null || destination == null || filter == null) {
            return;
        }
        for (T item : source) {
            if (filter.test(item)) {
                destination.add(item);
            }
        }
    }
}
