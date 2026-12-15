package pk.edu.cui.wah.studyhub.ui;

import javafx.concurrent.Worker;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;

/**
 * Student AI Assistant. One WebView is created with the shell and kept alive for the whole
 * session, so switching pages and coming back never reloads Duck.ai and never loses the chat.
 * The Close / Reset button is the only thing that starts a fresh session.
 */
public final class AiAssistantView implements Screen {
    private static final String URL = "https://duck.ai";
    // JavaFX WebView identifies itself as "JavaFX"; a normal browser name avoids most "unsupported browser" pages.
    private static final String BROWSER_USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
            + "AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Safari/605.1.15";

    private final VBox root = new VBox(10);
    private final WebView webView = new WebView();
    private final WebEngine engine = webView.getEngine();
    private final Label status = UI.wrap("Loading Duck.ai...", "muted");

    public AiAssistantView(AppContext ctx) {
        root.setPadding(new Insets(20));

        engine.setUserAgent(BROWSER_USER_AGENT);
        engine.getLoadWorker().stateProperty().addListener((o, old, state) -> {
            if (state == Worker.State.RUNNING) status.setText("Loading Duck.ai...");
            else if (state == Worker.State.SUCCEEDED) status.setText("Connected. Chat stays alive while you open other pages.");
            else if (state == Worker.State.FAILED) status.setText("Duck.ai could not load. Check your internet connection, then press Close / Reset Chat.");
        });

        Button reset = UI.button("Close / Reset Chat", "btn-danger", this::resetChat);
        reset.setTooltip(new Tooltip("Close this chat and load Duck.ai again with a fresh session."));
        VBox titles = new VBox(4, UI.label("AI Assistant", "h1"),
                UI.label("Ask Duck.ai anything about your studies. The same chat is kept when you move between pages.", "muted"));
        HBox head = UI.row(12, titles, UI.grow(), reset);

        webView.setContextMenuEnabled(true);
        webView.setPrefSize(1000, 620);
        VBox.setVgrow(webView, Priority.ALWAYS);
        root.getChildren().addAll(head, status, webView);

        resetChat();                         // the one and only initial load
    }

    /** Only this action clears the page: local chat state is dropped and Duck.ai is loaded again. */
    private void resetChat() {
        status.setText("Loading Duck.ai...");
        try {
            engine.executeScript("try { localStorage.clear(); sessionStorage.clear(); } catch (e) { }");
        } catch (RuntimeException ignored) {
            // the page may not be loaded yet; a reload below is still enough
        }
        engine.load(URL);
    }

    @Override public Node view() { return root; }

    /** The shell calls this every time the page is shown. It must never reload the WebView. */
    @Override public void refresh() { }
}
