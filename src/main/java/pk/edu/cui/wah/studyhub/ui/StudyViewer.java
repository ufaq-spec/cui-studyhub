package pk.edu.cui.wah.studyhub.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.web.WebView;
import javafx.util.Duration;
import pk.edu.cui.wah.studyhub.model.Enrollment;
import pk.edu.cui.wah.studyhub.model.Material;
import pk.edu.cui.wah.studyhub.util.Check;
import pk.edu.cui.wah.studyhub.util.Chime;
import pk.edu.cui.wah.studyhub.util.Fmt;
import pk.edu.cui.wah.studyhub.util.StudyHubException;

import java.io.File;

/**
 * In-app material viewer: the teacher's Drive link, slides or PDF is shown on top in a
 * JavaFX WebView, and a live countdown timer bar is pinned directly below it.
 * The session is saved automatically when the timer finishes, when the viewer is closed,
 * or when the user walks away from the page.
 */
public final class StudyViewer implements Screen {
    private final AppContext ctx;
    private final VBox root = new VBox(10);
    private final WebView web = new WebView();
    private final Label clock = UI.label("00:00:00", "clock-label");
    private final Label fileName = UI.label("No file open yet", "muted");
    private final Label status = UI.chip("Ready", "green");
    private final ProgressBar progress = new ProgressBar(0);
    private final ComboBox<Integer> preset = new ComboBox<>();
    private final TextField note = UI.field("Quick note: what did you study?");
    private final Button stop = UI.button("Stop & save", "btn-gold", () -> finish(false, false));
    private final Button close = UI.button("Close viewer", "btn-ghost", () -> finish(false, true));
    private final Button openExternal = UI.button("Open externally", "btn-ghost", this::openCurrentFile);
    private final Timeline ticker = new Timeline(new KeyFrame(Duration.seconds(1), e -> tick()));

    private long plannedSeconds, remainingSeconds, endAt;
    private boolean running;
    private Enrollment course;
    private Material material;

    public StudyViewer(AppContext ctx) {
        this.ctx = ctx;
        ticker.setCycleCount(Timeline.INDEFINITE);
        preset.getItems().setAll(15, 25, 30, 45, 60, 90, 120);
        preset.setValue(30);
        preset.setPrefWidth(90);
        preset.setDisable(true);                     // the duration was chosen before the viewer opened
        progress.setPrefWidth(210);
        progress.setMaxWidth(210);
        stop.setDisable(true);
        openExternal.setDisable(true);
        note.setDisable(true);
        note.setPrefWidth(420);
        note.textProperty().addListener((o, a, b) -> {
            if (b != null && b.length() > 300) note.setText(b.substring(0, 300));
        });

        web.setPrefSize(1100, 620);
        web.setMinHeight(220);
        web.setMaxHeight(Double.MAX_VALUE);
        web.setContextMenuEnabled(true);

        fileName.setWrapText(true);
        VBox title = new VBox(2, UI.label("Study file", "h1"), fileName);
        HBox header = UI.row(12, title, UI.grow(), status);

        VBox timerBar = UI.card(8,
                UI.row(12, clock, progress, UI.grow(),
                        UI.label("Minutes:", "h3"), preset, openExternal, stop, close),
                UI.row(10, UI.label("Quick note:", "h3"), note));
        HBox.setHgrow(note, Priority.ALWAYS);

        VBox.setVgrow(web, Priority.ALWAYS);
        root.setPadding(new Insets(16));
        root.getChildren().addAll(header, web, timerBar);
        root.getStyleClass().add("viewer-root");
    }

    @Override public Node view() { return root; }

    @Override public void refresh() {
        // The viewer is populated by open(...) right after the shell shows this page.
    }

    /** Shows this material in the WebView and starts the countdown immediately. */
    public void open(String courseCode, int materialId, int minutes) {
        if (running) finish(false, false);           // switching files saves the previous session first

        Enrollment chosen = null;
        for (Enrollment e : ctx.hub.enrollments.accessibleOf(ctx.student())) {
            if (e.courseCode.equalsIgnoreCase(courseCode)) chosen = e;
        }
        Material m = ctx.hub.db.findMaterial(materialId);
        Check.found(chosen, "Save or enroll in this course before starting a study session.");
        Check.found(m, "This material is no longer available.");

        course = chosen;
        material = m;
        preset.setValue(minutes <= 0 ? 30 : minutes);
        plannedSeconds = preset.getValue() * 60L;
        remainingSeconds = plannedSeconds;
        endAt = System.currentTimeMillis() + plannedSeconds * 1000;
        running = true;

        note.clear();
        note.setDisable(false);
        stop.setDisable(false);
        openExternal.setDisable(false);
        preset.setDisable(true);
        clock.setText(Fmt.countdown(remainingSeconds));
        progress.setProgress(0);
        setStatus("File open", "green");
        fileName.setText(course.courseCode + "  |  " + ctx.hub.catalog.displayName(course.courseCode, course.courseName)
                + "  |  " + material.folder + " / " + material.title);
        load(material);
        ticker.play();
        ctx.nav.toast("Studying " + course.courseCode + " - " + material.title + " for " + preset.getValue() + " minutes");
    }

    private void load(Material m) {
        String location = m.location == null ? "" : m.location.trim();
        if (location.startsWith("http://") || location.startsWith("https://")) {
            web.getEngine().load(location);
            return;
        }
        File f = new File(location);
        if (!f.exists()) {
            setStatus("File not found", "red");
            showNotice("File not found",
                    "This material points to a file that is not on this computer:\n" + location
                            + "\n\nA local path only works on the computer where the file exists. "
                            + "Ask your instructor to publish a Google Drive link instead.");
            return;
        }
        if (f.isDirectory()) {
            setStatus("Folder selected", "red");
            showNotice("This is a folder, not a file",
                    "The material points to a folder:\n" + location
                            + "\n\nAsk your instructor to publish the actual slides file or a Drive link.");
            return;
        }
        if (canShowInWebView(location)) {
            web.getEngine().load(f.toURI().toString());
            return;
        }
        openOutside(m, "This file type cannot be displayed inside the app.");
    }

    /** WebView can show HTML, text and images; PowerPoint, Word and PDF files cannot be rendered by it. */
    private static boolean canShowInWebView(String location) {
        String lower = location.toLowerCase();
        return lower.endsWith(".html") || lower.endsWith(".htm") || lower.endsWith(".txt")
                || lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")
                || lower.endsWith(".gif") || lower.endsWith(".bmp") || lower.endsWith(".svg")
                || lower.endsWith(".webp");
    }

    /** Opens a file that WebView cannot render in its normal desktop program, while the timer keeps running. */
    private void openOutside(Material m, String reason) {
        String error = LinkOpener.open(ctx.host, m);
        if (error == null) {
            setStatus("Opened in default program", "gold");
            showNotice("Opened outside the app",
                    reason + "\n\nThe file was opened in its default program (for example PowerPoint). "
                            + "The countdown is still running here. Press Stop & save when you finish.");
        } else {
            setStatus("Could not open file", "red");
            showNotice("Could not open this file", error);
        }
    }

    /** The "Open externally" button: useful for slides/PDFs and for reopening a file. */
    private void openCurrentFile() {
        if (material == null) return;
        String error = LinkOpener.open(ctx.host, material);
        if (error != null) UI.error(error);
    }

    private void showNotice(String heading, String message) {
        String body = escape(message).replace("\n", "<br>");
        web.getEngine().loadContent("<html><body style='font-family:Segoe UI,Arial;padding:32px;background:#121416;color:#ecedef'>"
                + "<h2>" + escape(heading) + "</h2><p>" + body + "</p></body></html>");
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void tick() {
        if (!running) return;
        remainingSeconds = Math.max(0, (endAt - System.currentTimeMillis() + 999) / 1000);
        clock.setText(Fmt.countdown(remainingSeconds));
        progress.setProgress(plannedSeconds == 0 ? 1 : 1.0 - (double) remainingSeconds / plannedSeconds);
        if (remainingSeconds <= 0) finish(true, false);
    }

    /**
     * Stops the countdown and saves the studied time. Called by Stop & save, by the timer
     * reaching 00:00:00, by Close viewer and by onHide() when the user leaves the page.
     */
    private void finish(boolean completed, boolean closeAfter) {
        if (!running) {
            if (closeAfter) ctx.nav.closeStudy();
            return;
        }
        running = false;
        ticker.stop();

        long remaining = Math.max(0, (endAt - System.currentTimeMillis() + 999) / 1000);
        long studied = Math.max(0, plannedSeconds - remaining);
        remainingSeconds = remaining;
        clock.setText(Fmt.countdown(remaining));
        if (remaining == 0) progress.setProgress(1);

        stop.setDisable(true);
        openExternal.setDisable(true);
        preset.setDisable(false);
        note.setDisable(true);
        long saved = 0;
        if (studied >= 60) {
            try {
                ctx.hub.progress.completeStudySession(ctx.student(), course.courseCode, material, studied, note.getText());
                saved = studied;
            } catch (StudyHubException e) {
                UI.error(e.getMessage());
            }
        }
        note.clear();

        if (saved > 0) {
            setStatus(completed ? "Session complete" : "Session saved", "gold");
            ctx.nav.toast("Saved " + Fmt.duration(saved) + " for " + course.courseCode
                    + " - " + material.title + " marked complete");
        } else {
            setStatus("Too short to save", "red");
            ctx.nav.toast("Sessions shorter than 1 minute are not saved");
        }

        if (completed) {
            Chime.play();
            UI.info("Study session complete",
                    "Time is up. Your " + Fmt.duration(saved > 0 ? saved : plannedSeconds) + " session for "
                            + course.courseCode + " has been saved.\n\n"
                            + material.title + " is marked as complete in your progress.");
        }
        if (closeAfter) ctx.nav.closeStudy();
    }

    private void setStatus(String text, String variant) {
        status.setText(text);
        status.getStyleClass().setAll("chip-" + variant);
    }

    /** Leaving the viewer (nav click, logout, window close) stops the timer and saves straight away. */
    @Override public void onHide() {
        if (running) finish(false, false);
        web.getEngine().load("about:blank");
    }
}
