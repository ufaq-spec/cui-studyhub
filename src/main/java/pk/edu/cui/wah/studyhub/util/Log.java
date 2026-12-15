package pk.edu.cui.wah.studyhub.util;

import java.time.LocalTime;

/** Prints one tidy line to the console for every important event. */
public class Log {
    public static void info(String tag, String message) { print("INFO ", tag, message); }
    public static void warn(String tag, String message) { print("WARN ", tag, message); }

    private static void print(String level, String tag, String message) {
        String time = LocalTime.now().toString().substring(0, 8);
        System.out.println(time + " [" + level + "] [" + tag + "] " + message);
    }
}
