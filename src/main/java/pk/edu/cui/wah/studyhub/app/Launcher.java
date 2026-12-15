package pk.edu.cui.wah.studyhub.app;

import javafx.application.Application;

/** Plain main class (does not extend Application) so the app also starts from a classpath / fat jar. */
public final class Launcher {
    private Launcher() { }

    public static void main(String[] args) {
        Application.launch(StudyHubApp.class, args);
    }
}
