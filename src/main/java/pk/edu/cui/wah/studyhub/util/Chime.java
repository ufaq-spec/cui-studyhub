package pk.edu.cui.wah.studyhub.util;

/**
 * Plays a short system beep when a study countdown reaches 00:00:00.
 * The beep is requested from the operating system, so the JavaFX UI is not blocked
 * and no audio file or background thread is needed.
 */
public final class Chime {

    private Chime() { }

    /** Plays one short system beep. Safe to call even on a computer without a sound card. */
    public static void play() {
        try {
            java.awt.Toolkit.getDefaultToolkit().beep();
        } catch (Throwable ignored) {
            // No sound card or no desktop: the study session is already saved, so nothing else is needed.
        }
    }
}
