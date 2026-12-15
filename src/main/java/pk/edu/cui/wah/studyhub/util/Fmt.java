package pk.edu.cui.wah.studyhub.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Turns times and durations into readable text. */
public class Fmt {
    public static String dateTime(long millis) {
        return DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm").format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()));
    }

    public static String clock(long millis) {
        return DateTimeFormatter.ofPattern("HH:mm").format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()));
    }

    public static String day(long epochDay) {
        return DateTimeFormatter.ofPattern("dd MMM yyyy").format(LocalDate.ofEpochDay(epochDay));
    }

    /** 1800 seconds -> "00:30:00" (used by the study countdown). */
    public static String countdown(long seconds) {
        long s = Math.max(0, seconds);
        return String.format("%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60);
    }

    /** 5400 seconds -> "1h 30m" */
    public static String duration(long seconds) {
        long h = seconds / 3600, m = (seconds % 3600) / 60;
        return h > 0 ? h + "h " + m + "m" : m + "m";
    }

    public static String hours(double h) {
        long minutes = Math.round(h * 60);
        if (minutes > 0 && minutes < 60) return minutes + " min";
        return String.format("%.1f h", h);
    }
}
