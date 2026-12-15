package pk.edu.cui.wah.studyhub.ui;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.*;
import pk.edu.cui.wah.studyhub.model.*;
import pk.edu.cui.wah.studyhub.util.Fmt;

import java.util.ArrayList;
import java.util.List;

/** Student side of class invitations (matched by roll number AND Gmail), with a full history. */
public final class InvitationsView implements Screen {
    private final AppContext ctx;
    private final VBox root = new VBox(12);
    private final VBox list = new VBox(12);

    public InvitationsView(AppContext ctx) {
        this.ctx = ctx;
        root.setPadding(new Insets(20));
        root.getChildren().addAll(UI.label("Class Invitations", "h1"),
                UI.label("Teachers invite you using your roll number and Gmail. Accepting enrolls you, adds your name and Gmail to that teacher's class list, and picks them as your instructor.", "muted"), UI.scroll(list));
        VBox.setVgrow(root.getChildren().get(2), Priority.ALWAYS);
    }

    @Override public Node view() { return root; }

    @Override public void refresh() {
        list.getChildren().clear();
        Student me = ctx.student();
        List<Invite> pending = ctx.hub.teachers.pendingFor(me);
        if (pending.isEmpty()) {
            list.getChildren().add(UI.card(8, UI.label("No pending invitations", "h3"),
                    UI.label("When a teacher invites you for your semester, it appears here.", "muted")));
        } else {
            list.getChildren().add(UI.label("Pending invitations", "h3"));
            for (Invite i : pending) list.getChildren().add(card(i, me, true));
        }
        List<Invite> history = new ArrayList<>();
        for (Invite i : ctx.hub.teachers.invitationsFor(me)) if (!pending.contains(i)) history.add(i);
        if (!history.isEmpty()) {
            list.getChildren().add(UI.label("History", "h3"));
            for (Invite i : history) list.getChildren().add(card(i, me, false));
        }
        Motion.slideIn(list);
    }

    /** One invitation: actionable while pending, read-only once answered or once the semester changed. */
    private Node card(Invite i, Student me, boolean pending) {
        User t = ctx.hub.db.findUser(i.teacherId);
        Course c = ctx.hub.catalog.find(i.courseCode);
        boolean expired = ctx.hub.teachers.isExpired(i, me);
        String state;
        if (pending) state = "Waiting for your answer";
        else if (expired && i.status.equals("PENDING"))
            state = "Not valid for " + me.semester().label() + " (invitation is for Semester " + ctx.hub.teachers.semesterOf(i) + ")";
        else if (i.status.equals("ACCEPTED") && ctx.hub.enrollments.find(me.id, i.courseCode) == null)
            state = "Accepted earlier - this course is no longer in your list";
        else state = "Status: " + i.status;
        VBox box = UI.card(8,
                UI.label(i.courseCode + " - " + (c == null ? "" : c.name), "h2"),
                UI.label("From " + (t == null ? i.teacherId : t.name + " (" + t.gmail + ")") + "  |  class "
                        + i.classLabel + "  |  Semester " + ctx.hub.teachers.semesterOf(i)
                        + "  |  " + Fmt.dateTime(i.createdAt), "muted"),
                UI.label(state, "muted"));
        if (pending) {
            Button accept = UI.button("Accept & enroll", "btn-primary", () -> {
                ctx.hub.teachers.respond(me, i, true);
                ctx.nav.toast("Enrolled in " + i.courseCode);
                ctx.nav.refreshAll();
            });
            accept.setDisable(expired);
            Button decline = UI.button("Decline", "btn-danger", () -> {
                ctx.hub.teachers.respond(me, i, false);
                ctx.nav.refreshAll();
            });
            box.getChildren().add(UI.row(8, accept, decline));
        }
        return box;
    }
}
