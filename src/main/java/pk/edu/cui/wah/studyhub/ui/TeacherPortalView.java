package pk.edu.cui.wah.studyhub.ui;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import pk.edu.cui.wah.studyhub.model.*;
import pk.edu.cui.wah.studyhub.service.TeacherService;
import pk.edu.cui.wah.studyhub.util.Check;
import pk.edu.cui.wah.studyhub.util.Fmt;

import java.util.ArrayList;
import java.util.List;

/** Teacher Portal: subjects & classes, roster + Gmail/roll-number invites, Drive materials, semester override, audit log. */
public final class TeacherPortalView implements Screen {
    private final AppContext ctx;
    private final VBox root = new VBox(12);
    private final TabPane tabs = new TabPane();

    // subjects tab
    private final TableView<Assignment> subjects = new TableView<>();
    // students & invites tab
    private final ComboBox<String> rosterCourse = new ComboBox<>();
    private final TableView<Enrollment> roster = new TableView<>();
    private final TableView<Invite> sent = new TableView<>();
    private final TableView<Invite> repeatReq = new TableView<>();
    private final ComboBox<String> inviteClass = new ComboBox<>();
    // materials tab
    private final ComboBox<String> matCourse = new ComboBox<>();
    private final TableView<Material> mats = new TableView<>();
    // semester tab
    private final TableView<Student> students = new TableView<>();
    // audit tab
    private final TableView<AuditEntry> audit = new TableView<>();

    public TeacherPortalView(AppContext ctx) {
        this.ctx = ctx;
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(new Tab("My Subjects & Classes", subjectsTab()), new Tab("Students & Invites", studentsTab()),
                new Tab("Drive Materials", materialsTab()), new Tab("Semester Override", semesterTab()), new Tab("Audit Log", auditTab()));
        VBox.setVgrow(tabs, Priority.ALWAYS);
        root.setPadding(new Insets(20));
        root.getChildren().addAll(UI.label("Teacher Portal", "h1"),
                UI.label(ctx.user.name + "  |  " + ctx.user.gmail + "  |  contact is by Gmail only", "muted"), tabs);
    }

    @Override public Node view() { return root; }

    private List<String> myCourseCodes() {
        List<String> r = new ArrayList<>();
        for (Assignment a : ctx.hub.catalog.assignmentsOf(ctx.user.id)) if (!r.contains(a.courseCode)) r.add(a.courseCode);
        return r;
    }

    private String label(String code) { return code + " - " + ctx.hub.catalog.displayName(code, ""); }

    private static String codeOf(String label) { return label == null ? null : label.substring(0, label.indexOf(" - ")); }

    // ============================================================ subjects

    private Node subjectsTab() {
        subjects.getColumns().add(UI.<Assignment>col("Code", 80, x -> x.courseCode));
        subjects.getColumns().add(UI.<Assignment>col("Subject", 300, a -> ctx.hub.catalog.displayName(a.courseCode, "")));
        subjects.getColumns().add(UI.<Assignment>col("Target class", 110, x -> x.classLabel));
        subjects.getColumns().add(UI.<Assignment>col("Semester", 80, a -> { Course c = ctx.hub.catalog.find(a.courseCode); return c == null ? "-" : String.valueOf(c.semester); }));
        subjects.getColumns().add(UI.<Assignment>col("Enrolled students (roll numbers)", 420, a -> {
            StringBuilder sb = new StringBuilder();
            for (Enrollment e : ctx.hub.teachers.roster(ctx.user.id, a.courseCode)) sb.append(sb.length() == 0 ? "" : ", ").append(e.studentId);
            return sb.length() == 0 ? "-" : sb.toString();
        }));
        subjects.setPlaceholder(new Label("You do not teach any subject yet. Add one below."));
        VBox.setVgrow(subjects, Priority.ALWAYS);

        ComboBox<Course> course = new ComboBox<>(FXCollections.observableArrayList(ctx.hub.catalog.courses()));
        course.setPromptText("Subject");
        course.setPrefWidth(380);
        TextField cls = UI.field("Class, e.g. BCS-2A");
        Button add = UI.button("Add subject", "btn-primary", () -> {
            Check.found(course.getValue(), "Choose a subject.");
            ctx.hub.catalog.assign(ctx.teacher(), course.getValue().code, cls.getText());
            cls.clear();
            ctx.nav.refreshAll();
        });
        Button remove = UI.button("Remove selected", "btn-danger", () -> {
            Assignment a = Check.found(subjects.getSelectionModel().getSelectedItem(), "Select a row first.");
            if (UI.confirm("Stop teaching " + a.courseCode + " / " + a.classLabel + "?")) { ctx.hub.catalog.unassign(ctx.teacher(), a); ctx.nav.refreshAll(); }
        });
        return new VBox(12, new VBox(), subjects, UI.card(8, UI.label("Add a subject you teach", "h3"), UI.row(10, course, cls, add, remove)));
    }

    // ============================================================ students & invites

    private Node studentsTab() {
        roster.getColumns().add(UI.<Enrollment>col("Roll no.", 130, x -> x.studentId));
        roster.getColumns().add(UI.<Enrollment>col("Name", 180, e -> { User u = ctx.hub.db.findUser(e.studentId); return u == null ? "?" : u.name; }));
        roster.getColumns().add(UI.<Enrollment>col("Gmail", 230, e -> { User u = ctx.hub.db.findUser(e.studentId); return u == null ? "?" : u.gmail; }));
        roster.getColumns().add(UI.<Enrollment>col("Semester", 160, e -> { User u = ctx.hub.db.findUser(e.studentId); return u instanceof Student ? ((Student) u).semester().label() : "?"; }));
        roster.getColumns().add(UI.<Enrollment>col("Status", 90, e -> e.enrolled ? "Enrolled" : "Saved"));
        roster.setPlaceholder(new Label("No student has chosen you for this subject yet."));
        roster.setPrefHeight(220);

        rosterCourse.setPrefWidth(420);
        rosterCourse.valueProperty().addListener((o, a, b) -> { loadClasses(); loadRoster(); });
        Button msg = UI.button("Message selected student", "btn-ghost", () -> {
            Enrollment e = Check.found(roster.getSelectionModel().getSelectedItem(), "Select a student first.");
            ctx.nav.goMessages(e.studentId, e.courseCode);
        });
        Button inviteAll = UI.button("Invite Entire Class", "btn-gold", () -> {
            String code = Check.found(codeOf(rosterCourse.getValue()), "Choose a subject first.");
            int n = ctx.hub.messaging.connectClass(ctx.teacher(), code);
            ctx.nav.toast(n == 0 ? "No enrolled students in this class yet." : "Connected " + n + " class chats in Messages");
        });

        TextField roll = UI.field("Roll number, e.g. SP26-BCS-014");
        TextField gmail = UI.field("Student Gmail");
        gmail.setPrefWidth(240);
        Button invite = UI.button("Send invitation", "btn-primary", () -> {
            String code = Check.found(codeOf(rosterCourse.getValue()), "Choose a subject first.");
            ctx.hub.teachers.invite(ctx.teacher(), code, Check.found(inviteClass.getValue(), "Choose a class."), roll.getText(), gmail.getText());
            roll.clear(); gmail.clear();
            ctx.nav.toast("Invitation sent");
            loadSent();
        });

        sent.getColumns().add(UI.<Invite>col("Roll no.", 130, x -> x.rollNo));
        sent.getColumns().add(UI.<Invite>col("Gmail", 230, x -> x.gmail));
        sent.getColumns().add(UI.<Invite>col("Subject", 100, x -> x.courseCode));
        sent.getColumns().add(UI.<Invite>col("Class", 90, i -> i.classLabel == null || i.classLabel.isEmpty() ? "Repeat" : i.classLabel));
        sent.getColumns().add(UI.<Invite>col("Semester", 90, i -> String.valueOf(ctx.hub.teachers.semesterOf(i))));
        sent.getColumns().add(UI.<Invite>col("Status", 150, i -> {
            User u = ctx.hub.db.findUser(i.rollNo);
            return u instanceof Student && ctx.hub.teachers.isExpired(i, (Student) u)
                    ? "EXPIRED (Semester " + ctx.hub.teachers.semesterOf(i) + ")" : i.status;
        }));
        sent.getColumns().add(UI.<Invite>col("Sent", 140, i -> Fmt.dateTime(i.createdAt)));
        sent.setPrefHeight(180);
        Button cancel = UI.button("Cancel selected invite", "btn-danger", () -> {
            Invite i = Check.found(sent.getSelectionModel().getSelectedItem(), "Select an invitation first.");
            ctx.hub.teachers.cancel(ctx.teacher(), i);
            loadSent();
        });
        sent.getSelectionModel().selectedItemProperty().addListener((o, a, i) ->
                cancel.setDisable(i == null || !i.status.equals("PENDING")));

        repeatReq.getColumns().add(UI.<Invite>col("Roll no.", 130, x -> x.rollNo));
        repeatReq.getColumns().add(UI.<Invite>col("Name", 170, i -> { User u = ctx.hub.db.findUser(i.rollNo); return u == null ? "?" : u.name; }));
        repeatReq.getColumns().add(UI.<Invite>col("Subject", 100, x -> x.courseCode));
        repeatReq.getColumns().add(UI.<Invite>col("Requested", 140, i -> Fmt.dateTime(i.createdAt)));
        repeatReq.setPrefHeight(140);
        repeatReq.setPlaceholder(new Label("No pending repeat requests."));
        Button approveRepeat = UI.button("Approve repeat", "btn-primary", () -> respondRepeat(true));
        Button rejectRepeat = UI.button("Reject repeat", "btn-danger", () -> respondRepeat(false));

        VBox v = new VBox(12, UI.row(10, UI.label("Subject:", "h3"), rosterCourse, msg, inviteAll), roster,
                UI.card(8, UI.label("Invite a student - both roll number and Gmail must match", "h3"), UI.row(10, inviteClass, roll, gmail, invite),
                        UI.label("Only Gmail addresses are used. Phone numbers are never stored or shown.", "muted")),
                UI.label("Repeat course requests", "h3"), repeatReq, UI.row(8, approveRepeat, rejectRepeat),
                UI.label("Invitations you sent", "h3"), sent, cancel);
        return UI.scroll(v);
    }

    private void loadClasses() {
        inviteClass.getItems().clear();
        String code = codeOf(rosterCourse.getValue());
        if (code != null) { inviteClass.getItems().setAll(ctx.hub.catalog.classLabels(ctx.user.id, code)); inviteClass.getSelectionModel().selectFirst(); }
    }

    private void loadRoster() {
        String code = codeOf(rosterCourse.getValue());
        roster.getItems().setAll(code == null ? new ArrayList<Enrollment>() : ctx.hub.teachers.roster(ctx.user.id, code));
    }

    private void loadSent() {
        ArrayList<Invite> list = new ArrayList<>();
        for (Invite i : ctx.hub.teachers.sentBy(ctx.user.id))
            if (!(TeacherService.isRepeat(i) && i.status.equals("PENDING"))) list.add(i);   // repeats live in their own table
        sent.getItems().setAll(list);
        sent.refresh();
    }

    private void loadRepeat() { repeatReq.getItems().setAll(ctx.hub.teachers.repeatRequestsFor(ctx.user.id)); repeatReq.refresh(); }

    private void respondRepeat(boolean accept) {
        Invite i = Check.found(repeatReq.getSelectionModel().getSelectedItem(), "Select a repeat request first.");
        ctx.hub.teachers.respondRepeat(ctx.teacher(), i, accept);
        ctx.nav.toast(accept ? "Repeat approved for " + i.rollNo : "Repeat request rejected");
        loadRepeat();
        loadSent();
        ctx.nav.refreshAll();
    }

    // ============================================================ materials

    private Node materialsTab() {
        matCourse.setPrefWidth(420);
        matCourse.valueProperty().addListener((o, a, b) -> loadMats());
        mats.getColumns().add(UI.<Material>col("Folder", 150, x -> x.folder));
        mats.getColumns().add(UI.<Material>col("Title", 220, x -> x.title));
        mats.getColumns().add(UI.<Material>col("Type", 90, m -> m.type));
        mats.getColumns().add(UI.<Material>col("Owner", 130, m -> { User u = ctx.hub.db.findUser(m.ownerId); return (u == null ? m.ownerId : u.name) + (m.ownerId.equalsIgnoreCase(ctx.user.id) ? " (you)" : ""); }));
        mats.getColumns().add(UI.<Material>col("Ver", 45, m -> "v" + m.version));
        mats.getColumns().add(UI.<Material>col("Link", 110, m -> m.linkStatus.toString()));
        mats.getColumns().add(UI.<Material>col("Revision", 70, m -> m.spacedRevision ? "on" : "-"));
        mats.setPrefHeight(260);

        TextField folder = UI.field("Folder, e.g. Week 3");
        TextField title = UI.field("Title");
        TextField desc = UI.field("Short description (optional)");
        ComboBox<String> type = new ComboBox<>(FXCollections.observableArrayList(Material.TYPES));
        type.getSelectionModel().selectFirst();
        TextField loc = UI.field("Google Drive link (https://...) or full file path");
        loc.setPrefWidth(380);
        CheckBox spaced = new CheckBox("Spaced-revision reminders");
        Button add = UI.button("Add material", "btn-primary", () -> {
            String code = Check.found(codeOf(matCourse.getValue()), "Choose one of your subjects.");
            ctx.hub.materials.add(ctx.teacher(), code, folder.getText(), title.getText(), desc.getText(), type.getValue(), loc.getText(), spaced.isSelected());
            title.clear(); desc.clear(); loc.clear();
            ctx.nav.toast("Material added (v1)");
            loadMats();
        });

        Button open = UI.button("Open", "btn-ghost", () -> {
            Material m = Check.found(mats.getSelectionModel().getSelectedItem(), "Select a material first.");
            String error = LinkOpener.open(ctx.host, m);
            if (error != null) UI.error(error);
        });
        Button check = UI.button("Check link", "btn-ghost", () -> checkLink(Check.found(mats.getSelectionModel().getSelectedItem(), "Select a material first.")));
        Button version = UI.button("Publish new version", "btn-gold", this::newVersion);
        Button revision = UI.button("Toggle revision", "btn-ghost", () -> {
            Material m = Check.found(mats.getSelectionModel().getSelectedItem(), "Select a material first.");
            ctx.hub.materials.setSpacedRevision(ctx.teacher(), m, !m.spacedRevision);
            mats.refresh();
        });
        Button history = UI.button("History", "btn-ghost", () -> {
            Material m = Check.found(mats.getSelectionModel().getSelectedItem(), "Select a material first.");
            UI.info("Version history", String.join("\n", m.history));
        });
        Button remove = UI.button("Remove", "btn-danger", this::removeMaterial);

        FlowPane matActions = new FlowPane(8, 8);
        matActions.getChildren().addAll(open, check, version, revision, history, remove);

        VBox v = new VBox(12, UI.row(10, UI.label("Subject:", "h3"), matCourse), mats, matActions,
                UI.label("You may remove any material that is wrong; for someone else's material you must give a reason, which is recorded in the audit log.", "muted"),
                UI.card(8, UI.label("Add Drive material", "h3"), UI.row(10, folder, title, type), UI.row(10, desc, loc), UI.row(10, spaced, add)));
        return UI.scroll(v);
    }

    private void loadMats() {
        String code = codeOf(matCourse.getValue());
        mats.getItems().setAll(code == null ? new ArrayList<Material>() : ctx.hub.materials.forCourse(code));
    }

    private void checkLink(Material m) {
        ctx.hub.materials.check(m);
        mats.refresh();
        ctx.nav.toast("File check: " + m.linkStatus);
    }

    private void newVersion() {
        Material m = Check.found(mats.getSelectionModel().getSelectedItem(), "Select a material first.");
        Check.that(m.ownerId.equalsIgnoreCase(ctx.user.id), "Only the owner can publish a new version.");
        TextInputDialog d = new TextInputDialog(m.location);
        d.setTitle("New version");
        d.setHeaderText("Publish v" + (m.version + 1) + " of \"" + m.title + "\"\nStudents who finished the old version will be asked to review it again.");
        d.setContentText("New link / path:");
        d.getDialogPane().setMinWidth(560);
        String loc = d.showAndWait().orElse(null);
        if (loc == null) return;
        String note = UI.ask("Version note", "What changed?");
        if (note == null) return;
        ctx.hub.materials.publishNewVersion(ctx.teacher(), m, loc, note);
        mats.refresh();
    }

    private void removeMaterial() {
        Material m = Check.found(mats.getSelectionModel().getSelectedItem(), "Select a material first.");
        boolean owner = m.ownerId.equalsIgnoreCase(ctx.user.id);
        String reason = "";
        if (owner) {
            if (!UI.confirm("Delete your material \"" + m.title + "\"?\nStudents' completion ticks for it are removed too.")) return;
        } else {
            reason = UI.ask("Moderator removal", "You do not own this material. Reason for removing it (recorded in the audit log):");
            if (reason == null) return;
        }
        ctx.hub.materials.remove(ctx.user, m, reason);
        ctx.nav.toast("Material removed");
        loadMats();
        audit.getItems().setAll(ctx.hub.teachers.auditLog());
    }

    // ============================================================ semester override

    private Node semesterTab() {
        students.getColumns().add(UI.<Student>col("Roll no.", 130, x -> x.id));
        students.getColumns().add(UI.<Student>col("Name", 170, x -> x.name));
        students.getColumns().add(UI.<Student>col("Gmail", 220, x -> x.gmail));
        students.getColumns().add(UI.<Student>col("Semester", 190, s -> s.semester().label()));
        students.getColumns().add(UI.<Student>col("Status", 110, s -> s.semester().status));
        students.getColumns().add(UI.<Student>col("Override reason", 260, x -> x.overrideNote));
        students.setRowFactory(tv -> new TableRow<Student>() {
            @Override protected void updateItem(Student s, boolean empty) {
                super.updateItem(s, empty);
                setStyle(!empty && s != null && !s.semester().isVerified() ? "-fx-background-color: #3d321c;" : "");
            }
        });
        VBox.setVgrow(students, Priority.ALWAYS);
        Button set = UI.button("Set semester...", "btn-primary", this::setOverride);
        Button clear = UI.button("Clear override", "btn-ghost", () -> {
            Student s = Check.found(students.getSelectionModel().getSelectedItem(), "Select a student first.");
            ctx.hub.teachers.clearOverride(ctx.teacher(), s);
            refreshStudents();
        });
        return new VBox(12, UI.wrap("The semester is calculated from the registration number, which cannot know about a freeze, a repeated term or a transfer. "
                + "Correct it here for students in your own classes. Yellow (unverified) students are shown to every teacher so their semester can be fixed. "
                + "Every change is recorded in the audit log.", "muted"),
                students, UI.row(10, set, clear));
    }

    private void setOverride() {
        Student s = Check.found(students.getSelectionModel().getSelectedItem(), "Select a student first.");
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Set semester");
        d.setHeaderText(s.id + " - " + s.name + "\nCurrently: " + s.semester().label());
        Spinner<Integer> sem = new Spinner<>(1, 9, Math.max(1, Math.min(9, s.semester().rank)));
        TextField reason = UI.field("Reason (e.g. froze Fall 2026)");
        reason.setPrefWidth(320);
        VBox box = new VBox(10, UI.row(10, UI.label("Semester (9 = graduate):"), sem), reason);
        box.setPadding(new Insets(10));
        d.getDialogPane().setContent(box);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        if (d.showAndWait().orElse(null) == ButtonType.OK) {
            ctx.hub.teachers.overrideSemester(ctx.teacher(), s, sem.getValue(), reason.getText());
            ctx.nav.toast("Semester updated for " + s.id);
            ctx.nav.refreshAll();
        }
    }

    private void refreshStudents() {
        List<Student> visible = new ArrayList<>();
        for (Student s : ctx.hub.teachers.students()) {
            if (!s.semester().isVerified() || ctx.hub.teachers.canOverride(ctx.teacher(), s)) visible.add(s);
        }
        students.getItems().setAll(visible);
        students.refresh();
    }

    // ============================================================ audit

    private Node auditTab() {
        audit.getColumns().add(UI.<AuditEntry>col("When", 140, e -> Fmt.dateTime(e.time)));
        audit.getColumns().add(UI.<AuditEntry>col("Teacher", 130, x -> x.actorId));
        audit.getColumns().add(UI.<AuditEntry>col("Action", 180, x -> x.action));
        audit.getColumns().add(UI.<AuditEntry>col("Target", 280, x -> x.target));
        audit.getColumns().add(UI.<AuditEntry>col("Reason", 280, x -> x.reason));
        audit.setPlaceholder(new Label("Nothing recorded yet."));
        VBox.setVgrow(audit, Priority.ALWAYS);
        return new VBox(12, audit);
    }

    // ============================================================ refresh

    @Override public void refresh() {
        subjects.getItems().setAll(ctx.hub.catalog.assignmentsOf(ctx.user.id));
        subjects.refresh();
        List<String> labels = new ArrayList<>();
        for (String c : myCourseCodes()) labels.add(label(c));
        keep(rosterCourse, labels);
        keep(matCourse, labels);
        loadClasses(); loadRoster(); loadSent(); loadRepeat(); loadMats(); refreshStudents();
        audit.getItems().setAll(ctx.hub.teachers.auditLog());
    }

    private static void keep(ComboBox<String> box, List<String> items) {
        String sel = box.getValue();
        box.getItems().setAll(items);
        if (sel != null && items.contains(sel)) box.setValue(sel);
        else if (!items.isEmpty()) box.setValue(items.get(0));
        else box.setValue(null);
    }
}
