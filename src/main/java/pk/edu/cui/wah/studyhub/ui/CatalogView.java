package pk.edu.cui.wah.studyhub.ui;

import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import pk.edu.cui.wah.studyhub.model.*;


/** Browse the whole BS CS catalogue; save (star) or enroll, choosing an instructor. */
public final class CatalogView implements Screen {
    private final AppContext ctx;
    private final VBox root = new VBox(12);
    private final TableView<Course> table = new TableView<>();
    private final FilteredList<Course> filtered;
    private final TextField search = UI.field("Search code or subject...");
    private final ComboBox<String> category = new ComboBox<>();
    private final ComboBox<String> semester = new ComboBox<>();
    private final Label detail = UI.wrap("Select a subject to see details.", "muted");
    private final Button save = UI.button("\u2605 Save", "btn-ghost", this::save);
    private final Button enroll = UI.button("Enroll", "btn-primary", this::enroll);
    private final Button repeat = UI.button("Repeat", "btn-gold", this::requestRepeat);
    private final Button remove = UI.button("Remove", "btn-danger", this::removeSaved);

    public CatalogView(AppContext ctx) {
        this.ctx = ctx;
        this.filtered = new FilteredList<>(FXCollections.observableArrayList(ctx.hub.catalog.courses()));
        build();
    }

    @Override public Node view() { return root; }

    private void build() {
        category.getItems().add("All categories");
        for (String c : Course.CATEGORIES) category.getItems().add(c);
        category.getSelectionModel().selectFirst();
        semester.getItems().add("All semesters");
        for (int i = 1; i <= 8; i++) semester.getItems().add("Semester " + i);
        semester.getSelectionModel().selectFirst();
        search.setPrefWidth(260);
        Runnable apply = () -> filtered.setPredicate(c -> {
            String q = search.getText().trim().toLowerCase();
            boolean text = q.isEmpty() || c.code.toLowerCase().contains(q) || c.name.toLowerCase().contains(q);
            int ci = category.getSelectionModel().getSelectedIndex();
            boolean cat = ci <= 0 || c.category == ci - 1;
            int si = semester.getSelectionModel().getSelectedIndex();
            return text && cat && (si <= 0 || c.semester == si);
        });
        search.textProperty().addListener((o, a, b) -> apply.run());
        category.valueProperty().addListener((o, a, b) -> apply.run());
        semester.valueProperty().addListener((o, a, b) -> apply.run());

        table.getColumns().add(UI.<Course>col("Code", 80, x -> x.code));
        table.getColumns().add(UI.<Course>col("Subject", 290, x -> x.name));
        table.getColumns().add(UI.<Course>col("Cr", 45, c -> String.valueOf(c.creditHours)));
        table.getColumns().add(UI.<Course>col("Sem", 45, c -> String.valueOf(c.semester)));
        table.getColumns().add(UI.<Course>col("Category", 190, c -> c.categoryName()));
        table.getColumns().add(UI.<Course>col("Instructors", 210, c -> {
            String names = "";
            for (Teacher t : ctx.hub.catalog.instructorsFor(c.code)) names += (names.isEmpty() ? "" : ", ") + t.name;
            return names.isEmpty() ? "-" : names;
        }));
        table.getColumns().add(UI.<Course>col("Your status", 120, c -> {
            if (c.semester < ctx.student().semester().courseSemester()) {
                if (ctx.hub.enrollments.isRepeating(ctx.student(), c.code)) return "Repeating";
                if (ctx.hub.teachers.repeatFor(ctx.student(), c.code) != null) return "Repeat pending";
                return ctx.hub.enrollments.repeatProblem(ctx.student(), c).isEmpty() ? "Repeat" : "";
            }
            Enrollment e = ctx.hub.enrollments.find(ctx.user.id, c.code);
            return e == null ? "" : e.enrolled ? "Enrolled" : "\u2605 Saved";
        }));
        table.setItems(filtered);
        // Fit every column inside the table instead of cutting the last ones off (no sideways scrolling).
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.getSelectionModel().selectedItemProperty().addListener((o, a, c) -> showDetail(c));
        table.setPlaceholder(new Label("No subjects match your filters."));

        HBox filters = UI.row(10, search, category, semester);
        // Full-width buttons: a row of narrow buttons used to cut every label down to "...".
        VBox actions = new VBox(8, save, enroll, repeat, remove);
        for (Button b : new Button[]{save, enroll, repeat, remove}) {
            b.setMaxWidth(Double.MAX_VALUE);
            b.setMinWidth(Region.USE_PREF_SIZE);
        }
        save.setTooltip(new Tooltip("Save this subject to your list now and enroll later."));
        enroll.setTooltip(new Tooltip("Enroll in this subject and choose whose Drive material to follow."));
        repeat.setTooltip(new Tooltip("Ask the subject's teacher for approval to repeat an earlier-semester course."));
        remove.setTooltip(new Tooltip("Remove this saved course from your list."));
        VBox side = UI.card(10, UI.label("Subject details", "h3"), detail,
                UI.label("What you can do", "muted"), actions);
        side.setPrefWidth(330);
        side.setMinWidth(330);
        HBox body = new HBox(14, table, side);
        table.setMinWidth(420);
        HBox.setHgrow(table, Priority.ALWAYS);
        VBox.setVgrow(body, Priority.ALWAYS);
        root.setPadding(new Insets(20));
        root.getChildren().addAll(UI.label("Course Catalogue", "h1"),
                UI.label("Save a subject with the star, or enroll. If several teachers teach it, you choose whose Drive material to follow.", "muted"),
                filters, body);
        showDetail(null);
    }

    private void showDetail(Course c) {
        if (c == null) {
            save.setDisable(true);
            enroll.setDisable(true);
            repeat.setDisable(true);
            remove.setDisable(true);
            detail.setText("Select a subject to see details.");
            return;
        }
        Enrollment existing = ctx.hub.enrollments.find(ctx.user.id, c.code);
        String problem = ctx.hub.enrollments.semesterProblem(ctx.student(), c);
        boolean earlier = c.semester < ctx.student().semester().courseSemester();
        String repeatProblem = earlier ? ctx.hub.enrollments.repeatProblem(ctx.student(), c) : "";
        boolean repeating = earlier && ctx.hub.enrollments.isRepeating(ctx.student(), c.code);
        save.setDisable(!problem.isEmpty());
        enroll.setDisable(!problem.isEmpty());
        repeat.setDisable(!(earlier && !repeating && repeatProblem.isEmpty()
                && ctx.hub.teachers.repeatFor(ctx.student(), c.code) == null));
        remove.setDisable(existing == null || existing.enrolled);
        String teachers = "";
        for (Teacher t : ctx.hub.catalog.instructorsFor(c.code)) {
            teachers += (teachers.isEmpty() ? "" : "\n  ") + t.name + " (" + ctx.hub.catalog.classLabels(t.id, c.code) + ")";
        }
        String repeatInfo = "";
        if (earlier) {
            Invite last = ctx.hub.teachers.lastRepeatFor(ctx.student(), c.code);
            if (!repeatProblem.isEmpty()) repeatInfo = repeatProblem;
            else if (repeating) repeatInfo = "You are repeating this course with your teacher's approval.";
            else if (last != null && last.status.equals("PENDING")) {
                User t = ctx.hub.db.findUser(last.teacherId);
                repeatInfo = "Repeat request pending with " + (t == null ? last.teacherId : t.name) + ".";
            } else if (last != null && last.status.equals("DECLINED")) {
                repeatInfo = "Your repeat request was rejected. You can request again.";
            } else {
                repeatInfo = "This is an earlier-semester course. Press Repeat to ask its teacher for approval.";
            }
        }
        String gate = problem.isEmpty() || earlier ? "" : problem + "\n\n";
        detail.setText(gate + (repeatInfo.isEmpty() ? "" : repeatInfo + "\n\n")
                + c.code + " - " + c.name + "\n\nCategory: " + c.categoryName()
                + "\nTypical semester: " + c.semester + "\nCredit hours: " + c.creditHours
                + "\nSuggested self-study: " + String.format("%.1f", ctx.hub.catalog.weeklyTargetHours(c)) + " h / week"
                + "\n\nInstructors:\n  " + (teachers.isEmpty() ? "none yet" : teachers));
        detail.getStyleClass().remove("muted");
    }

    private void save() { put(false); }
    private void enroll() { put(true); }

    private void removeSaved() {
        Course c = table.getSelectionModel().getSelectedItem();
        if (c == null) return;
        if (UI.confirm("Remove " + c.code + " from your saved list?\nYour study journal and completed files are kept.")) {
            ctx.hub.enrollments.remove(ctx.student(), c.code);
            ctx.nav.toast("Removed " + c.code);
            table.refresh();
            showDetail(c);
            ctx.nav.refreshAll();
        }
    }

    private void put(boolean enrolled) {
        Course c = table.getSelectionModel().getSelectedItem();
        if (c == null) return;
        String problem = ctx.hub.enrollments.semesterProblem(ctx.student(), c);
        if (!problem.isEmpty()) { UI.error(problem); return; }
        Enrollment existing = ctx.hub.enrollments.find(ctx.user.id, c.code);
        String instr = (existing != null && existing.hasInstructor()) ? existing.instructorId : InstructorPicker.choose(ctx.hub, c.code, null);
        if (instr == null) return;                            // student cancelled
        ctx.hub.enrollments.put(ctx.student(), c.code, instr, enrolled);
        ctx.nav.toast((enrolled ? "Enrolled in " : "Saved ") + c.code);
        table.refresh();
        ctx.nav.refreshAll();
    }

    /** A repeat is never direct: the student picks the teacher and that teacher must approve it. */
    private void requestRepeat() {
        Course c = table.getSelectionModel().getSelectedItem();
        if (c == null) return;
        String problem = ctx.hub.enrollments.repeatProblem(ctx.student(), c);
        if (!problem.isEmpty()) { UI.error(problem); return; }
        if (ctx.hub.enrollments.isRepeating(ctx.student(), c.code)) { UI.error("You are already repeating this course."); return; }
        String instructor = InstructorPicker.choose(ctx.hub, c.code, null);
        if (instructor == null) return;                       // student cancelled
        if (instructor.isEmpty()) {
            UI.info("No instructor yet", "No teacher has claimed this subject yet, so a repeat request cannot be sent.");
            return;
        }
        User u = ctx.hub.db.findUser(instructor);
        if (!(u instanceof Teacher)) { UI.error("Choose a teacher for this subject."); return; }
        ctx.hub.teachers.requestRepeat(ctx.student(), (Teacher) u, c.code);
        ctx.nav.toast("Repeat request sent to " + u.name);
        table.refresh();
        showDetail(c);
        ctx.nav.refreshAll();
    }

    @Override public void refresh() { table.refresh(); showDetail(table.getSelectionModel().getSelectedItem()); }
}