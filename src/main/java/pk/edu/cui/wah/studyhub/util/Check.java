package pk.edu.cui.wah.studyhub.util;

/** Tiny helpers to check input. They throw StudyHubException when something is wrong. */
public class Check {
    public static void that(boolean ok, String message) {
        if (!ok) throw new StudyHubException(message);
    }

    /** Returns the trimmed text, or throws if its length is not between min and max. */
    public static String text(String label, String value, int min, int max) {
        String t = value == null ? "" : value.trim();
        that(t.length() >= min && t.length() <= max, label + " must be " + min + " to " + max + " characters.");
        return t;
    }

    /** Returns the same object back, or throws if it is null. */
    public static <T> T found(T value, String message) {
        that(value != null, message);
        return value;
    }

    public static boolean isDigits(String s) {
        if (s.isEmpty()) return false;
        for (int i = 0; i < s.length(); i++) if (!Character.isDigit(s.charAt(i))) return false;
        return true;
    }
}
