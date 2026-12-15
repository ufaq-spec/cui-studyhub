package pk.edu.cui.wah.studyhub.util;

/** Thrown when a rule is broken. The message is shown to the user in a dialog. */
public class StudyHubException extends RuntimeException {
    public StudyHubException(String message) { super(message); }
}
