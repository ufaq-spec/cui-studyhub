package pk.edu.cui.wah.studyhub.ui;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import pk.edu.cui.wah.studyhub.model.*;
import pk.edu.cui.wah.studyhub.service.ProgressService;

import java.util.ArrayList;

/** Teacher Drive Material: the chosen instructor's folders and files, with tick-off progress. */
public class DriveView implements Screen {
    private final AppContext ctx;
    private final VBox root = new VBox(12);
    private final ComboBox<Enrollment> picker = new ComboBox<>();
    private final VBox content = new VBox(12);
    private boolean updating;

    public DriveView(AppContext ctx) {
        this.ctx = ctx;
        picker.setPrefWidth(480);
        picker.setConverter(new javafx.util.StringConverter<Enrollment>() {
            public String toString(Enrollment e) {
                if (e == null) return "";
                User t = e.hasInstructor() ? ctx.hub.db.findUser(e.instructorId) : null;
                Course c = ctx.hub.catalog.find(e.courseCode);
                boolean backlog = c != null && c.semester < ctx.student().semester().courseSemester();
                return e.courseCode + " - " + ctx.hub.catalog.displayName(e.courseCode, e.courseName)
                        + (backlog ? "  [backlog]" : "")
                        + (t == null ? "  (no instructor)" : "  (" + t.name + ")");
            }
            public Enrollment fromString(String s) { return null; }
        });
        picker.valueProperty().addListener((o, a, b) -> { if (!updating) build(); });
        ScrollPane sp = UI.scroll(content);
        VBox.setVgrow(sp, Priority.ALWAYS);
        root.setPadding(new Insets(20));
        root.getChildren().addAll(UI.label("Teacher Drive Material", "h1"),
                UI.label("Slides, notes and folders shared by the instructor you picked. Tick each file when you finish it.", "muted"),
                UI.row(10, UI.label("Course:", "h3"), picker), sp);
    }

    public Node view() { return root; }

    /** Opens the page with this course selected. */
    public void select(String courseCode) {
        refresh();
        for (Enrollment e : picker.getItems()) if (e.courseCode.equals(courseCode)) picker.setValue(e);
    }

    public void refresh() {
        String keep = picker.getValue() == null ? null : picker.getValue().courseCode;
        updating = true;
        picker.getItems().setAll(ctx.hub.enrollments.accessibleOf(ctx.student()));
        picker.setValue(null);
        for (Enrollment e : picker.getItems()) if (e.courseCode.equals(keep)) picker.setValue(e);
        if (picker.getValue() == null && !picker.getItems().isEmpty()) picker.setValue(picker.getItems().get(0));
        updating = false;
        build();
    }

    private void build() {
        content.getChildren().clear();
        Enrollment e = picker.getValue();
        if (e == null) {
            content.getChildren().add(UI.card(8, UI.label("No course selected", "h3"), UI.label("Save a course from the catalogue first.", "muted")));
            return;
        }
        User teacher = e.hasInstructor() ? ctx.hub.db.findUser(e.instructorId) : null;
        if (teacher == null) {
            content.getChildren().add(UI.card(8, UI.label("Choose an instructor", "h3"),
                    UI.label("Go to My Courses and choose whose Drive material you want to follow for " + e.courseCode + ".", "muted")));
            return;
        }
        ArrayList<Material> mats = ctx.hub.materials.forStudent(ctx.student(), e.courseCode);
        ProgressService.Progress all = ctx.hub.progress.courseProgress(ctx.user.id, mats);

        ProgressBar total = bar(all.fraction());
        HBox.setHgrow(total, Priority.ALWAYS);
        content.getChildren().add(UI.card(8, UI.label(teacher.name, "h2"), UI.label("Instructor Gmail: " + teacher.gmail, "muted"),
                UI.row(10, total, UI.label(all.done + " of " + all.total + " files completed  -  " + all.percent() + "%", "h3")),
                UI.button("Check files", "btn-ghost", () -> {
                    for (Material m : mats) ctx.hub.materials.check(m);
                    ctx.nav.toast("Checked " + mats.size() + " files");
                    build();
                })));

        for (ProgressService.Reminder r : ctx.hub.progress.remindersFor(ctx.user.id)) {
            if (r.material.courseCode.equals(e.courseCode)) {
                content.getChildren().add(UI.card(6, UI.label("Revision due: " + r.material.title, "h3"),
                        UI.button("Mark revised", "btn-gold", () -> { ctx.hub.progress.markRevised(ctx.student(), r.material); build(); })));
            }
        }
        if (mats.isEmpty()) {
            content.getChildren().add(UI.card(8, UI.label("No materials yet", "h3"),
                    UI.label(teacher.name + " has not uploaded anything for this course. Use Message instructor to ask.", "muted")));
            return;
        }

        // one section per folder, in the order the folders first appear
        ArrayList<String> folders = new ArrayList<>();
        for (Material m : mats) if (!folders.contains(m.folder)) folders.add(m.folder);
        for (String folder : folders) {
            ArrayList<Material> inFolder = new ArrayList<>();
            for (Material m : mats) if (m.folder.equals(folder)) inFolder.add(m);
            ProgressService.Progress fp = ctx.hub.progress.courseProgress(ctx.user.id, inFolder);
            ProgressBar fb = bar(fp.fraction());
            fb.setPrefWidth(160);
            HBox header = UI.row(12, UI.label(folder, "h3"), UI.grow(), fb, UI.label(fp.done + "/" + fp.total + "  (" + fp.percent() + "%)", "h3"));
            VBox rows = new VBox(6);
            for (Material m : inFolder) rows.getChildren().add(fileRow(m));
            TitledPane pane = new TitledPane();
            pane.setGraphic(header);
            header.prefWidthProperty().bind(pane.widthProperty().subtract(50));
            pane.setContent(rows);
            content.getChildren().add(pane);
        }
        Motion.slideIn(content);
    }

    private ProgressBar bar(double target) {
        ProgressBar b = new ProgressBar(0);
        b.setMaxWidth(Double.MAX_VALUE);
        Motion.progress(b, target);
        return b;
    }

    private Node fileRow(Material m) {
        String sid = ctx.user.id;
        CheckBox done = new CheckBox();
        done.setSelected(ctx.hub.progress.isDone(sid, m));
        done.setOnAction(ev -> UI.attempt(() -> { ctx.hub.progress.setDone(ctx.student(), m, done.isSelected()); build(); }));

        HBox meta = UI.row(6, UI.chip(m.type, null), UI.chip("v" + m.version, null), UI.chip(m.linkStatus, m.linkStatus.contains("missing") ? "red" : m.linkStatus.contains("found") ? "green" : null));
        if (m.spacedRevision) meta.getChildren().add(UI.chip("spaced revision", "gold"));
        if (ctx.hub.progress.isStale(sid, m)) meta.getChildren().add(UI.chip("updated since you finished - review again", "red"));
        VBox text = new VBox(3, UI.label(m.title, "h3"), meta);
        if (!m.description.isEmpty()) text.getChildren().add(UI.label(m.description, "muted"));

        HBox row = UI.row(12, done, text, UI.grow(),
                UI.button("Start Study Now", "btn-primary", () -> startStudy(m)),
                UI.button("Copy link", "btn-ghost", () -> { UI.copy(m.location); ctx.nav.toast("Link copied"); }),
                UI.button("History", "btn-ghost", () -> UI.info("Version history - " + m.title, "Owner: " + m.ownerId + "\n\n" + String.join("\n", m.history))));
        row.getStyleClass().add("card-flat");
        return row;
    }

    /** Opens the file inside the app (WebView) with a countdown timer bar below it. */
    private void startStudy(Material m) {
        String text = UI.ask("Start Study Now",
                m.courseCode + " - " + m.title
                        + "\n\nCountdown timer in minutes (15, 25, 30, 45, 60, 90 or 120).\nLeave empty for 30:");
        int minutes = 30;
        if (text != null && !text.trim().isEmpty()) {
            try {
                minutes = Integer.parseInt(text.trim());
            } catch (NumberFormatException e) {
                minutes = 30;
            }
            if (minutes < 1 || minutes > 120) minutes = 30;
        }
        ctx.nav.goStudy(m.courseCode, m.id, minutes);
    }
}
