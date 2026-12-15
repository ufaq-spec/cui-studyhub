package pk.edu.cui.wah.studyhub.ui;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.*;
import pk.edu.cui.wah.studyhub.model.*;
import pk.edu.cui.wah.studyhub.service.ProgressService;

import java.util.ArrayList;
import java.util.List;

/** Saved / enrolled courses with instructor, progress and quick actions. */
public final class MyCoursesView implements Screen {
    private final AppContext ctx;
    private final VBox root = new VBox(12);
    private final VBox list = new VBox(12);

    public MyCoursesView(AppContext ctx) {
        this.ctx = ctx;
        root.setPadding(new Insets(20));
        root.getChildren().addAll(UI.label("My Courses", "h1"),
                UI.label("Your saved and enrolled subjects. Open the Drive material of the instructor you chose.", "muted"), UI.scroll(list));
        VBox.setVgrow(root.getChildren().get(2), Priority.ALWAYS);
    }

    @Override public Node view() { return root; }

    @Override public void refresh() {
        list.getChildren().clear();
        List<Enrollment> mine = ctx.hub.enrollments.currentOf(ctx.student());
        mine.sort((a, b) -> a.courseCode.compareTo(b.courseCode));
        List<Enrollment> backlog = ctx.hub.enrollments.backlogOf(ctx.student());
        backlog.sort((a, b) -> a.courseCode.compareTo(b.courseCode));
        if (mine.isEmpty() && backlog.isEmpty()) {
            list.getChildren().add(UI.card(8, UI.label("Nothing saved yet", "h3"),
                    UI.label("Go to Course Catalogue and save or enroll in a subject.", "muted")));
            return;
        }
        for (Enrollment e : mine) list.getChildren().add(card(e));
        if (!backlog.isEmpty()) {
            list.getChildren().add(UI.label("Backlog / Repeat Courses", "h2"));
            list.getChildren().add(UI.label("Earlier-semester courses you are repeating with your teacher's approval.", "muted"));
            for (Enrollment e : backlog) list.getChildren().add(card(e));
        }
        Motion.slideIn(list);
    }

    private Node card(Enrollment e) {
        Course c = ctx.hub.catalog.find(e.courseCode);          // currentOf(...) and backlogOf(...) only return live courses
        boolean repeat = c.semester < ctx.student().semester().courseSemester();
        Label title = UI.label(e.courseCode + " - " + ctx.hub.catalog.displayName(e.courseCode, e.courseName), "h2");
        Label status = UI.chip(e.enrolled ? (repeat ? "Repeat" : "Enrolled") : "\u2605 Saved",
                repeat ? "gold" : e.enrolled ? "green" : "gold");
        HBox head = UI.row(10, title, status);

        User teacher = e.hasInstructor() ? ctx.hub.db.findUser(e.instructorId) : null;
        String instr = teacher == null ? "No instructor chosen yet" : "Instructor: " + teacher.name + "  (" + teacher.gmail + ")";
        Label meta = UI.label(c.creditHours + " credit hours  |  Semester " + c.semester + "  |  " + instr, "muted");

        ArrayList<Material> mats = teacher == null ? new ArrayList<Material>() : ctx.hub.materials.forStudent(ctx.student(), e.courseCode);
        ProgressService.Progress p = ctx.hub.progress.courseProgress(ctx.user.id, mats);
        ProgressBar bar = new ProgressBar(0);
        bar.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(bar, Priority.ALWAYS);
        Motion.progress(bar, p.fraction());
        Label pl = UI.label(p.done + " / " + p.total + " files (" + p.percent() + "%)", "muted");

        // FlowPane so the buttons wrap onto a second line instead of squeezing into "..." on narrow windows.
        FlowPane actions = new FlowPane(8, 8);
        actions.getChildren().addAll(
                UI.button("Teacher Drive Material", "btn-primary", () -> ctx.nav.goDrive(e.courseCode)),
                UI.button(teacher == null ? "Choose instructor" : "Change instructor", "btn-ghost", () -> changeInstructor(e)),
                UI.button("Message instructor", "btn-ghost", () -> {
                    Check(teacher != null, "Choose an instructor first.");
                    ctx.nav.goMessages(teacher.id, e.courseCode);
                }));
        if (!e.enrolled) {
            actions.getChildren().add(UI.button("Enroll", "btn-gold", () -> {
                ctx.hub.enrollments.put(ctx.student(), e.courseCode, e.instructorId, true);
                ctx.nav.toast("Enrolled in " + e.courseCode);
                ctx.nav.refreshAll();
            }));
        }
        actions.getChildren().add(UI.button("Remove", "btn-danger", () -> {
            if (UI.confirm("Remove " + e.courseCode + " from your list?\nYour study journal and completed files are kept.")) {
                ctx.hub.enrollments.remove(ctx.student(), e.courseCode);
                ctx.nav.refreshAll();
            }
        }));
        return UI.card(8, head, meta, UI.row(10, bar, pl), actions);
    }

    private static void Check(boolean ok, String msg) { pk.edu.cui.wah.studyhub.util.Check.that(ok, msg); }

    private void changeInstructor(Enrollment e) {
        if (e.hasInstructor() && ctx.hub.catalog.instructorsFor(e.courseCode).size() < 2) {
            UI.info("Instructor", "Only one teacher teaches this subject at the moment.");
            return;
        }
        String r = InstructorPicker.choose(ctx.hub, e.courseCode, e.instructorId);
        if (r != null && !r.isEmpty()) {
            ctx.hub.enrollments.setInstructor(ctx.student(), e.courseCode, r);
            ctx.nav.toast("Instructor updated for " + e.courseCode);
            ctx.nav.refreshAll();
        }
    }
}
