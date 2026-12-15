package pk.edu.cui.wah.studyhub.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;
import javafx.util.StringConverter;
import pk.edu.cui.wah.studyhub.domain.Semester;
import pk.edu.cui.wah.studyhub.model.*;
import pk.edu.cui.wah.studyhub.service.ProgressService;
import pk.edu.cui.wah.studyhub.util.Check;
import pk.edu.cui.wah.studyhub.util.Chime;
import pk.edu.cui.wah.studyhub.util.Fmt;
import pk.edu.cui.wah.studyhub.util.StudyHubException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Study Journal: credit-hour weekly targets, a countdown study timer, manual logging, notes, revision reminders. */
public final class JournalView implements Screen {
    private final AppContext ctx;
    private final VBox root = new VBox(12);
    private final VBox planner = new VBox(10);
    private final VBox reminders = new VBox(8);
    private final VBox history = new VBox(8);
    private final ComboBox<Enrollment> course = new ComboBox<>();
    private final ComboBox<Material> material = new ComboBox<>();
    private final TextArea note = new TextArea();
    private final Label clock = UI.label("00:00:00", "clock-label");
    private final Button start = UI.button("Start", "btn-primary", this::startTimer);
    private final Button stop = UI.button("Stop & save", "btn-gold", this::stopTimer);
    private final ComboBox<Integer> preset = new ComboBox<>();
    private final Spinner<Integer> minutes = new Spinner<>(1, 720, 30);   // manual logging only
    private final Timeline ticker = new Timeline(new KeyFrame(Duration.seconds(1), e -> tick()));
    private long plannedSeconds, remainingSeconds, endAt;
    private boolean running;
    private Enrollment runningCourse;

    public JournalView(AppContext ctx) {
        this.ctx = ctx;
        ticker.setCycleCount(Timeline.INDEFINITE);
        course.setPrefWidth(340);
        course.setConverter(new StringConverter<Enrollment>() {
            @Override public String toString(Enrollment e) { return e == null ? "" : e.courseCode + " - " + ctx.hub.catalog.displayName(e.courseCode, e.courseName); }
            @Override public Enrollment fromString(String s) { return null; }
        });
        material.setPrefWidth(340);
        material.setPromptText("Choose a Drive file (Start opens it inside the app and times it)");
        material.setConverter(new StringConverter<Material>() {
            @Override public String toString(Material m) { return m == null ? "" : m.folder + " / " + m.title; }
            @Override public Material fromString(String s) { return null; }
        });
        preset.getItems().setAll(15, 25, 30, 45, 60, 90, 120);
        preset.setValue(30);
        preset.setPrefWidth(90);
        course.valueProperty().addListener((o, a, b) -> loadMaterials());
        note.setPromptText("Journal note: what did you study, what is still unclear?");
        note.setPrefRowCount(3);
        note.setWrapText(true);
        note.textProperty().addListener((o, a, b) -> {
            if (b != null && b.length() > 300) note.setText(b.substring(0, 300));
        });
        minutes.setEditable(true);
        minutes.setPrefWidth(95);
        stop.setDisable(true);

        VBox timer = UI.card(10, UI.label("Study session", "h2"), UI.row(10, UI.label("Course", "h3"), course),
                UI.row(10, UI.label("File", "h3"), material),
                UI.row(10, UI.label("Countdown timer:", "h3"), preset, UI.label("minutes", "muted")),
                clock, UI.row(10, start, stop), note,
                UI.row(10, UI.label("or log manually:", "muted"), minutes, UI.label("minutes", "muted"),
                        UI.button("Add entry", "btn-ghost", this::manual)));
        VBox left = new VBox(14, UI.card(10, UI.label("This week (credit-hour targets)", "h2"), planner), UI.card(8, UI.label("Revision reminders", "h2"), reminders));
        VBox right = new VBox(14, timer, UI.card(8, UI.label("Journal history", "h2"), history));
        left.setPrefWidth(480);
        HBox body = new HBox(14, left, right);
        HBox.setHgrow(right, Priority.ALWAYS);
        ScrollPane sp = UI.scroll(body);
        VBox.setVgrow(sp, Priority.ALWAYS);
        root.setPadding(new Insets(20));
        root.getChildren().addAll(UI.label("Study Journal", "h1"),
                UI.label("Weekly targets: 4-credit courses need about 4 hours, labs / 1-credit courses at least 2 hours. "
                        + "Choose a file and press Start: it opens inside the app with the countdown timer below it.", "muted"), sp);
    }

    @Override public Node view() { return root; }

    private void loadMaterials() {
        Enrollment e = course.getValue();
        Material keep = running ? null : material.getValue();
        material.getItems().clear();
        if (e != null) material.getItems().addAll(ctx.hub.materials.forStudent(ctx.student(), e.courseCode));
        if (keep != null) {
            for (Material m : material.getItems()) if (m.id == keep.id) material.setValue(m);
        }
    }

    @Override public void refresh() {
        Enrollment keep = course.getValue();
        List<Enrollment> current = new ArrayList<>(ctx.hub.enrollments.currentOf(ctx.student()));
        List<Enrollment> all = new ArrayList<>(ctx.hub.enrollments.accessibleOf(ctx.student()));
        course.getItems().setAll(all);
        if (keep != null) for (Enrollment e : all) if (e.courseCode.equals(keep.courseCode)) course.setValue(e);
        if (course.getValue() == null && !all.isEmpty()) course.setValue(all.get(0));
        course.setDisable(running);
        material.setDisable(running);
        preset.setDisable(running);
        start.setDisable(running);
        stop.setDisable(!running);
        buildPlanner(current);        // weekly targets stay current-semester only
        buildReminders();
        buildHistory();
    }

    private void buildPlanner(List<Enrollment> live) {
        planner.getChildren().clear();
        if (live.isEmpty()) { planner.getChildren().add(UI.label("Save or enroll in a current-semester course to get a weekly target.", "muted")); return; }
        double totalTarget = 0, totalDone = 0;
        for (Enrollment e : live) {
            Course c = ctx.hub.catalog.find(e.courseCode);
            double target = ctx.hub.catalog.weeklyTargetHours(c);
            long secs = ctx.hub.progress.weeklySeconds(ctx.user.id, e.courseCode);
            if (running && runningCourse != null && runningCourse.courseCode.equals(e.courseCode)) {
                secs += Math.max(0, plannedSeconds - remainingSeconds);
            }
            double studied = secs / 3600.0;
            totalTarget += target; totalDone += Math.min(studied, target);
            ProgressBar b = new ProgressBar(0);
            b.setMaxWidth(Double.MAX_VALUE);
            double frac = Math.min(1.0, studied / target);
            Motion.progress(b, frac);
            planner.getChildren().add(new VBox(3,
                    UI.label(c.code + " - " + c.name + "  (" + c.creditHours + " cr)", "h3"), b,
                    UI.label(Fmt.hours(studied) + " of " + Fmt.hours(target) + " this week  |  about " + ctx.hub.catalog.dailyMinutes(c) + " min/day", "muted")));
        }
        planner.getChildren().add(UI.label("Total: " + Fmt.hours(totalDone) + " of " + Fmt.hours(totalTarget) + " recommended", "h3"));
    }

    private void buildReminders() {
        reminders.getChildren().clear();
        List<ProgressService.Reminder> due = ctx.hub.progress.remindersFor(ctx.user.id);
        if (due.isEmpty()) { reminders.getChildren().add(UI.label("Nothing to revise. Teachers can switch spaced revision on for important files.", "muted")); return; }
        for (ProgressService.Reminder r : due) {
            reminders.getChildren().add(UI.row(8, UI.label(r.material.courseCode + " - " + r.material.title, "h3"), UI.grow(),
                    UI.chip("due " + Fmt.day(r.dueDay), "gold"),
                    UI.button("Revised", "btn-ghost", () -> { ctx.hub.progress.markRevised(ctx.student(), r.material); refresh(); })));
        }
    }

    private void buildHistory() {
        history.getChildren().clear();
        List<JournalEntry> entries = ctx.hub.progress.entriesOf(ctx.user.id);
        if (entries.isEmpty()) { history.getChildren().add(UI.label("No sessions logged yet.", "muted")); return; }
        long thisMonday = mondayOf(Semester.today().toEpochDay());
        long heading = Long.MIN_VALUE;
        int shown = 0;
        for (JournalEntry j : entries) {
            if (shown++ >= 40) break;
            long week = mondayOf(j.day);
            if (week != heading) {
                heading = week;
                String title = week == thisMonday ? "This week (since " + Fmt.day(week) + ")"
                        : week == thisMonday - 7 ? "Last week (since " + Fmt.day(week) + ")"
                        : "Week of " + Fmt.day(week);
                history.getChildren().add(UI.label(title, "h3"));
            }
            Material m = j.materialId == 0 ? null : ctx.hub.db.findMaterial(j.materialId);
            String what = j.courseCode + " - " + ctx.hub.catalog.displayName(j.courseCode, j.courseName);
            VBox v = new VBox(2, UI.label(what, "h3"),
                    UI.label(Fmt.day(j.day) + "  |  " + Fmt.duration(j.seconds) + (m != null ? "  |  " + m.title : j.materialId != 0 ? "  |  (removed file)" : ""), "muted"));
            if (!j.note.isEmpty()) v.getChildren().add(UI.wrap(j.note));
            HBox r = UI.row(8, v, UI.grow(), UI.button("Delete", "btn-danger", () -> {
                if (UI.confirm("Delete this journal entry?")) { ctx.hub.progress.deleteEntry(ctx.student(), j); refresh(); }
            }));
            r.getStyleClass().add("card-flat");
            history.getChildren().add(r);
        }
    }

    /** Monday (epoch day) of the week this day belongs to; the weekly progress bar uses the same week. */
    private static long mondayOf(long day) {
        return day - (LocalDate.ofEpochDay(day).getDayOfWeek().getValue() - 1);
    }

    // ---------------------------------------------------------- timer

    /** Opens the Study Journal with this material selected, then opens the file and starts the timer. */
    public void openStudy(String courseCode, int materialId) {
        if (running) stopTimer();
        refresh();
        Enrollment chosen = null;
        for (Enrollment e : course.getItems()) if (e.courseCode.equalsIgnoreCase(courseCode)) chosen = e;
        if (chosen == null) {
            UI.info("Study Journal", "Enroll in this course before starting a study session.");
            return;
        }
        course.setValue(chosen);
        loadMaterials();
        material.setValue(null);
        for (Material m : material.getItems()) if (m.id == materialId) material.setValue(m);
        startTimer();
    }

    private int presetMinutes() {
        Integer value = preset.getValue();
        return value == null ? 30 : value;
    }

    private void startTimer() {
        Enrollment e = Check.found(course.getValue(), "Choose a course first.");
        Material m = material.getValue();

        // A file opens in the in-app viewer with the countdown bar pinned below it.
        if (m != null) {
            ctx.nav.goStudy(e.courseCode, m.id, presetMinutes());
            return;
        }

        running = true;
        runningCourse = e;
        plannedSeconds = presetMinutes() * 60L;
        remainingSeconds = plannedSeconds;
        endAt = System.currentTimeMillis() + plannedSeconds * 1000;
        course.setDisable(true);
        material.setDisable(true);
        preset.setDisable(true);
        start.setDisable(true);
        stop.setDisable(false);
        clock.setText(Fmt.countdown(remainingSeconds));
        ticker.play();
        ctx.nav.toast("Countdown started: " + presetMinutes() + " minutes for " + e.courseCode);
    }

    private void tick() {
        if (!running) return;
        remainingSeconds = Math.max(0, (endAt - System.currentTimeMillis() + 999) / 1000);
        clock.setText(Fmt.countdown(remainingSeconds));
        if (remainingSeconds <= 0) finishTimer(true);
    }

    private void stopTimer() { finishTimer(false); }

    /**
     * Stops the countdown and saves the session. Called by Stop & save, by the timer reaching
     * 00:00:00, and by onHide() when the user leaves the page.
     */
    private void finishTimer(boolean completed) {
        if (!running) return;
        ticker.stop();
        long remaining = Math.max(0, (endAt - System.currentTimeMillis() + 999) / 1000);
        long studied = Math.max(0, plannedSeconds - remaining);
        remainingSeconds = remaining;
        Enrollment e = runningCourse;

        running = false; runningCourse = null;
        course.setDisable(false); material.setDisable(false); preset.setDisable(false);
        start.setDisable(false); stop.setDisable(true);
        clock.setText(Fmt.countdown(0));

        if (studied < 60) {
            ctx.nav.toast("Sessions shorter than 1 minute are not saved");
            refresh();
            return;
        }
        try {
            ctx.hub.progress.completeStudySession(ctx.student(), e.courseCode, null, studied, note.getText());
        } catch (StudyHubException ex) {
            UI.error(ex.getMessage());
            refresh();
            return;
        }
        note.clear();
        ctx.nav.toast("Saved " + Fmt.duration(studied) + " for " + e.courseCode);
        if (completed) {
            Chime.play();
            UI.info("Study session complete",
                    "Time is up. Your " + Fmt.duration(studied) + " session for " + e.courseCode + " has been saved.");
        }
        refresh();
    }

    private void manual() {
        Enrollment e = Check.found(course.getValue(), "Choose a course first.");
        Material m = material.getValue();
        minutes.increment(0);                          // commits typed text
        ctx.hub.progress.addEntry(ctx.student(), e.courseCode, m == null ? 0 : m.id, minutes.getValue() * 60L, note.getText());
        note.clear();
        ctx.nav.toast("Entry added");
        refresh();
    }

    /** A running session is saved when the user leaves the page, logs out or closes the window. */
    @Override public void onHide() { if (running) stopTimer(); }
}
