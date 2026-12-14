package transport;

import java.util.Locale;

public final class Validation {
    private Validation() {}
    public static String optional(String value, String label, int max) {
        String s = value == null ? "" : value.strip();
        if (s.length() > max || s.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException(label + " contains invalid characters or is too long (max " + max + ").");
        return s;
    }
    public static String required(String value, String label, int max) {
        String s = optional(value, label, max);
        if (s.isEmpty()) throw new IllegalArgumentException(label + " is required.");
        return s;
    }
    public static String email(String value) {
        String s = required(value, "Email", 150).toLowerCase(Locale.ROOT);
        if (!s.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
            throw new IllegalArgumentException("Enter a valid email address.");
        return s;
    }
    public static String phone(String value) {
        String s = required(value, "Phone", 30);
        int count = s.replaceAll("[^0-9]", "").length();
        if (!s.matches("[+0-9() .-]+") || count < 7 || count > 15)
            throw new IllegalArgumentException("Enter a valid phone number (7–15 digits).");
        return s;
    }
    public static int id(String value) {
        try {
            int n = Integer.parseInt(value.strip());
            if (n <= 0) throw new NumberFormatException();
            return n;
        } catch (RuntimeException e) { throw new IllegalArgumentException("Enter a positive numeric ID."); }
    }
}
