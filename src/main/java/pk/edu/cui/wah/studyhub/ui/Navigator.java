package pk.edu.cui.wah.studyhub.ui;

/** What screens may ask the shell to do. */
public interface Navigator {
    void toast(String message);
    void refreshAll();
    void goDrive(String courseCode);
    void goMessages(String otherUserId, String courseCode);

    /** Opens the Study Journal with this course/material selected and the timer running. */
    default void goJournal(String courseCode, int materialId) { }

    /** Opens a material inside the app viewer and starts a countdown for the given minutes. */
    default void goStudy(String courseCode, int materialId, int minutes) { }

    /** Closes the in-app viewer and returns to the page that opened it. */
    default void closeStudy() { }
}
