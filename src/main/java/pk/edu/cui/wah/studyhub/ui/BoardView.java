package pk.edu.cui.wah.studyhub.ui;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import pk.edu.cui.wah.studyhub.model.*;
import pk.edu.cui.wah.studyhub.service.BoardService;
import pk.edu.cui.wah.studyhub.util.Fmt;

import java.util.ArrayList;
import java.util.List;

/** Student-only peer Q&A board, one channel per enrolled course. Same-semester peers and seniors can answer. */
public final class BoardView implements Screen {
    private final AppContext ctx;
    private final HBox root = new HBox(14);
    private final ListView<String> channels = new ListView<>();
    private final TextField filter = UI.field("Search channels...");
    private final CheckBox seniorToggle = new CheckBox("Show Senior Help");
    private final Label title = UI.label("", "h2");
    private final VBox posts = new VBox(10);
    private final TextArea composer = new TextArea();
    private HBox comp;
    private final List<String> codes = new ArrayList<>();
    private String channel = BoardService.FYP_CHANNEL;
    private int replyTo;

    public BoardView(AppContext ctx) {
        this.ctx = ctx;
        if (!ctx.isStudent()) {
            root.setPadding(new Insets(20));
            root.getChildren().add(UI.card(10,
                    UI.label("Peer Discussion Board", "h1"),
                    UI.label("This board is for students only. Teachers contact students through private Messages.", "muted")));
            return;
        }
        filter.textProperty().addListener((o, a, b) -> loadChannels());
        seniorToggle.setTooltip(new Tooltip("Show lower-semester channels where you can answer juniors."));
        seniorToggle.selectedProperty().addListener((o, a, b) -> loadChannels());
        channels.getSelectionModel().selectedIndexProperty().addListener((o, a, b) -> {
            int i = b.intValue();
            if (i >= 0 && i < codes.size()) { channel = codes.get(i); replyTo = 0; buildPosts(); }
        });
        VBox left = new VBox(8, UI.label("Channels", "h2"), filter, seniorToggle, channels);
        VBox.setVgrow(channels, Priority.ALWAYS);
        left.setPrefWidth(300);
        left.setMinWidth(300);

        composer.setPromptText("Ask a question in this channel (at least 10 characters)");
        composer.setPrefRowCount(2);
        composer.setWrapText(true);
        HBox.setHgrow(composer, Priority.ALWAYS);
        comp = UI.row(8, composer, UI.button("Ask", "btn-primary", () -> {
            ctx.hub.board.ask(ctx.user, channel, composer.getText());
            composer.clear();
            buildPosts();
        }));
        comp.setVisible(ctx.user.canAskQuestions());
        comp.setManaged(ctx.user.canAskQuestions());
        ScrollPane sp = UI.scroll(posts);
        VBox.setVgrow(sp, Priority.ALWAYS);
        VBox right = new VBox(10, title,
                UI.label("Student-only academic discussion. Classmates in the course semester and seniors can answer.", "muted"), sp, comp);
        HBox.setHgrow(right, Priority.ALWAYS);
        root.setPadding(new Insets(20));
        root.getChildren().addAll(left, right);
    }

    @Override public Node view() { return root; }

    @Override public void refresh() {
        if (!ctx.isStudent()) return;
        loadChannels();
        buildPosts();
    }

    private void loadChannels() {
        String f = filter.getText().trim().toLowerCase();
        List<String> names = new ArrayList<>();
        codes.clear();
        if (f.isEmpty() || "fyp semester project".contains(f)) { codes.add(BoardService.FYP_CHANNEL); names.add("FYP / Semester Project"); }

        // Current-semester courses and approved repeats are normal channels.
        int mySem = ctx.student().semester().courseSemester();
        List<Course> mine = new ArrayList<>();
        for (Enrollment e : ctx.hub.enrollments.accessibleOf(ctx.student())) {
            if (!e.enrolled) continue;
            Course c = ctx.hub.catalog.find(e.courseCode);
            if (c != null && !mine.contains(c)) mine.add(c);
        }
        for (Course c : mine) {
            if (f.isEmpty() || c.code.toLowerCase().contains(f) || c.name.toLowerCase().contains(f)) {
                codes.add(c.code);
                names.add(c.code + " - " + c.name + "  (Sem " + c.semester + (c.semester < mySem ? ", backlog" : "") + ")");
            }
        }

        // Senior Help: lower-semester courses where the student can answer juniors. Hidden until ticked.
        int myRank = ctx.student().semester().rank;
        seniorToggle.setDisable(myRank <= 1);
        if (seniorToggle.isSelected()) {
            List<String> known = new ArrayList<>();
            for (Enrollment e : ctx.hub.enrollments.of(ctx.user.id)) known.add(e.courseCode);
            for (Course c : ctx.hub.catalog.courses()) {
                if (c.semester >= myRank || known.contains(c.code)) continue;
                if (f.isEmpty() || c.code.toLowerCase().contains(f) || c.name.toLowerCase().contains(f)) {
                    codes.add(c.code);
                    names.add("[Senior Help] " + c.code + " - " + c.name + "  (Sem " + c.semester + ")");
                }
            }
        }
        channels.setItems(FXCollections.observableArrayList(names));
        int idx = codes.indexOf(channel);
        if (idx >= 0) {
            channels.getSelectionModel().select(idx);
        } else if (!codes.isEmpty()) {
            channel = codes.get(0);
            channels.getSelectionModel().select(0);
        } else {
            channel = BoardService.FYP_CHANNEL;
            posts.getChildren().setAll(UI.label("You are not enrolled in any course channel yet.", "muted"));
        }
    }

    private void buildPosts() {
        Course c = ctx.hub.catalog.find(channel);
        title.setText(c == null ? "FYP / Semester Project" : c.code + " - " + c.name);
        boolean canAskHere = channel.equals(BoardService.FYP_CHANNEL);
        for (Enrollment e : ctx.hub.enrollments.accessibleOf(ctx.student())) {
            if (e.enrolled && e.courseCode.equalsIgnoreCase(channel)) canAskHere = true;
        }
        comp.setVisible(ctx.user.canAskQuestions() && canAskHere);
        comp.setManaged(ctx.user.canAskQuestions() && canAskHere);
        posts.getChildren().clear();
        List<Post> qs = ctx.hub.board.questions(channel);
        if (qs.isEmpty()) posts.getChildren().add(UI.label("No questions in this channel yet.", "muted"));
        for (Post q : qs) posts.getChildren().add(questionCard(q));
        Motion.fadeIn(posts, 250);
    }

    private Node questionCard(Post q) {
        VBox card = UI.card(8,
                UI.row(8, UI.chip(q.tag().toString(), null), UI.label(ctx.hub.board.authorLabel(q.authorId) + " - " + Fmt.dateTime(q.time), "muted")),
                UI.wrap(q.text));
        for (Post a : ctx.hub.board.answersFor(q.id)) {
            HBox head = UI.row(8, UI.chip(a.tag().toString(), "green"), UI.label(ctx.hub.board.authorLabel(a.authorId) + " - " + Fmt.dateTime(a.time), "muted"));
            if (ctx.user.canDelete(a)) head.getChildren().add(UI.button("Delete", "btn-danger", () -> delete(a)));
            VBox av = new VBox(3, head, UI.wrap(a.text));
            av.setPadding(new Insets(4, 0, 4, 22));
            card.getChildren().add(av);
        }
        boolean can = ctx.hub.board.canAnswer(ctx.user, q);
        Button answer = UI.button("Answer", "btn-ghost", () -> { replyTo = q.id; buildPosts(); });
        answer.setDisable(!can);
        if (!can) answer.setTooltip(new Tooltip(q.authorId.equalsIgnoreCase(ctx.user.id)
                ? "You cannot answer your own question." : "Only students of the course semester or a higher semester can answer."));
        HBox actions = UI.row(8, answer);
        if (ctx.user.canDelete(q)) actions.getChildren().add(UI.button("Delete", "btn-danger", () -> delete(q)));
        card.getChildren().add(actions);
        if (replyTo == q.id) {
            TextField reply = UI.field("Your answer (tagged [ANSWER])");
            HBox.setHgrow(reply, Priority.ALWAYS);
            card.getChildren().add(UI.row(8, reply,
                    UI.button("Post", "btn-primary", () -> { ctx.hub.board.answer(ctx.user, q, reply.getText()); replyTo = 0; buildPosts(); }),
                    UI.button("Cancel", "btn-ghost", () -> { replyTo = 0; buildPosts(); })));
        }
        return card;
    }

    private void delete(Post p) {
        String msg = p.question ? "Delete this question and all its answers?" : "Delete this answer?";
        if (UI.confirm(msg)) { ctx.hub.board.delete(ctx.user, p); buildPosts(); }
    }
}
