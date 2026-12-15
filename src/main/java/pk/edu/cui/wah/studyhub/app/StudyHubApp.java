package pk.edu.cui.wah.studyhub.app;

import javafx.application.Application;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;
import pk.edu.cui.wah.studyhub.model.User;
import pk.edu.cui.wah.studyhub.service.ServiceHub;
import pk.edu.cui.wah.studyhub.ui.AppContext;
import pk.edu.cui.wah.studyhub.ui.LoginView;
import pk.edu.cui.wah.studyhub.ui.MainShell;
import pk.edu.cui.wah.studyhub.ui.UI;
import pk.edu.cui.wah.studyhub.util.Log;

/** JavaFX entry point: login page <-> main shell. */
public class StudyHubApp extends Application {
    private ServiceHub hub;
    private Stage stage;
    private Scene scene;
    private MainShell shell;

    @Override public void start(Stage primaryStage) throws Exception {
        this.stage = primaryStage;
        Log.info("SYSTEM", "CUI Wah Study Hub starting (Java " + System.getProperty("java.version") + ")");
        try {
            hub = new ServiceHub();
        } catch (Exception e) {
            Log.warn("SYSTEM", "Cannot start: " + e.getMessage());
            UI.error("The data folder could not be opened:\n" + e.getMessage());
            return;
        }
        // Fit the window on a normal laptop screen: about 85% of the usable desktop area.
        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
        double width = bounds.getWidth() * 0.85;
        double height = bounds.getHeight() * 0.85;
        scene = new Scene(new javafx.scene.layout.Pane(), width, height);
        scene.getStylesheets().add(getClass().getResource("/css/cui-theme.css").toExternalForm());
        // Theme only: pop-up dialogs open in their own windows, so give them the same stylesheet.
        String theme = getClass().getResource("/css/cui-theme.css").toExternalForm();
        javafx.stage.Window.getWindows().addListener((javafx.collections.ListChangeListener<javafx.stage.Window>) c -> {
            while (c.next()) for (javafx.stage.Window w : c.getAddedSubList())
                if (w instanceof Stage && w.getScene() != null && !w.getScene().getStylesheets().contains(theme))
                    w.getScene().getStylesheets().add(theme);
        });
        stage.setTitle("CUI Wah Study Hub");
        stage.setScene(scene);
        stage.setResizable(true);
        stage.setMinWidth(Math.min(1000, width));
        stage.setMinHeight(Math.min(640, height));
        stage.setMaxWidth(bounds.getWidth());
        stage.setMaxHeight(bounds.getHeight());
        stage.setOnCloseRequest(e -> { if (shell != null) shell.shutdown(); Log.info("SYSTEM", "Window closed"); });
        showLogin();
        stage.show();
        stage.centerOnScreen();
    }

    private void showLogin() {
        shell = null;
        scene.setRoot((javafx.scene.Parent) new LoginView(hub, this::showMain).view());
    }

    private void showMain(User user) {
        AppContext ctx = new AppContext(hub, user, getHostServices());
        shell = new MainShell(ctx, this::showLogin);
        scene.setRoot((javafx.scene.Parent) shell.view());
    }
}
