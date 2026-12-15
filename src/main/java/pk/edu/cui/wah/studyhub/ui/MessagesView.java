package pk.edu.cui.wah.studyhub.ui;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import pk.edu.cui.wah.studyhub.model.*;
import pk.edu.cui.wah.studyhub.util.Check;
import pk.edu.cui.wah.studyhub.util.Fmt;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/** WhatsApp-style academic DMs: student list, chat bubbles, time + tick status, subject / roll-number context. */
public final class MessagesView implements Screen {
    private final AppContext ctx;
    private final HBox root = new HBox();
    private final VBox leftPanel = new VBox(10);

    // Student side: one row per conversation.
    private final ListView<Conversation> list = new ListView<>();

    // Teacher side: level 1 = courses, level 2 = enrolled students in the chosen course.
    private final ListView<String> courseList = new ListView<>();
    private final ListView<Enrollment> studentList = new ListView<>();
    private String selectedCourse;

    private final VBox chat = new VBox(6);
    private final ScrollPane chatScroll = new ScrollPane(chat);
    private final VBox headerBox = new VBox();
    private final TextArea composer = new TextArea();
    private final Button send = UI.button("Send", "btn-primary", this::sendMessage);
    private Conversation current;
    private int renderedUpTo;                 // highest message id already on screen (to animate only new bubbles)
    private boolean suppressSelect;

    public MessagesView(AppContext ctx) {
        this.ctx = ctx;
        buildConversationList();
        buildTeacherLists();
        buildLeftPanel();

        chat.setPadding(new Insets(14));
        chatScroll.setFitToWidth(true);
        chatScroll.getStyleClass().add("chat-bg");
        chat.getStyleClass().add("chat-bg");
        VBox.setVgrow(chatScroll, Priority.ALWAYS);

        composer.setPromptText("Type a message - Enter to send, Shift+Enter for a new line");
        composer.setPrefRowCount(2);
        composer.setWrapText(true);
        composer.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER && !e.isShiftDown()) { e.consume(); UI.attempt(this::sendMessage); }
        });
        HBox.setHgrow(composer, Priority.ALWAYS);
        HBox bar = UI.row(10, composer, send);
        bar.getStyleClass().add("composer");

        VBox right = new VBox(headerBox, chatScroll, bar);
        HBox.setHgrow(right, Priority.ALWAYS);
        root.getChildren().addAll(leftPanel, right);
        showEmpty();
    }

    @Override public Node view() { return root; }

    // ------------------------------------------------------------ lists

    private void buildConversationList() {
        list.setCellFactory(lv -> new ListCell<Conversation>() {
            @Override protected void updateItem(Conversation c, boolean empty) {
                super.updateItem(c, empty);
                setGraphic(empty || c == null ? null : conversationRow(c));
                setText(null);
            }
        });
        list.getSelectionModel().selectedItemProperty().addListener((o, a, c) -> { if (!suppressSelect && c != null) open(c); });
        list.setPlaceholder(UI.label("No conversations yet.\nPress \"New chat\".", "muted"));
    }

    private void buildTeacherLists() {
        courseList.setPlaceholder(UI.label("You do not teach any course yet.", "muted"));
        courseList.setPrefHeight(170);
        courseList.setMinHeight(120);
        courseList.getSelectionModel().selectedItemProperty().addListener((o, a, label) -> {
            if (suppressSelect || label == null) return;
            selectedCourse = codeOf(label);
            loadTeacherStudents();
        });

        studentList.setCellFactory(lv -> new ListCell<Enrollment>() {
            @Override protected void updateItem(Enrollment e, boolean empty) {
                super.updateItem(e, empty);
                if (empty || e == null) { setGraphic(null); setText(null); return; }
                User s = ctx.hub.db.findUser(e.studentId);
                String name = s == null ? e.studentId : s.name;
                String mail = s == null ? "" : s.gmail;
                Label n = UI.label(name, "h3");
                Label m = UI.label(e.studentId + "  |  " + mail, "muted");
                setGraphic(UI.row(10, UI.avatar(name, 36), new VBox(2, n, m)));
                setText(null);
            }
        });
        studentList.getSelectionModel().selectedItemProperty().addListener((o, a, e) -> {
            if (!suppressSelect && e != null) {
                Conversation c = ctx.hub.messaging.open(ctx.user, e.studentId, e.courseCode);
                open(c);
            }
        });
        studentList.setPlaceholder(UI.label("No enrolled students in this course yet.", "muted"));
    }

    private void buildLeftPanel() {
        leftPanel.setPadding(new Insets(16));
        leftPanel.setPrefWidth(340);
        leftPanel.setMinWidth(340);
        leftPanel.setStyle("-fx-background-color: #1c1d21; -fx-border-color: #34363b; -fx-border-width: 0 1 0 0;");

        if (ctx.isStudent()) {
            Button newChat = UI.button("+ New chat", "btn-primary", this::newChat);
            leftPanel.getChildren().addAll(UI.row(8, UI.label("Messages", "h1"), UI.grow(), newChat), list);
            VBox.setVgrow(list, Priority.ALWAYS);
        } else {
            VBox.setVgrow(studentList, Priority.ALWAYS);
            leftPanel.getChildren().addAll(
                    UI.label("Messages", "h1"),
                    UI.label("1. Choose a course", "h3"),
                    courseList,
                    UI.label("2. Choose a student", "h3"),
                    studentList);
        }
    }

    private Node conversationRow(Conversation c) {
        User other = ctx.hub.db.findUser(c.otherParty(ctx.user.id));
        String name = other == null ? c.otherParty(ctx.user.id) : other.name;
        Message last = ctx.hub.messaging.last(c.id);
        int unread = ctx.hub.messaging.unread(ctx.user.id, c.id);
        Label n = UI.label(name, "h3");
        Label time = UI.label(last == null ? "" : Fmt.clock(last.time), "muted");
        String preview = last == null ? "No messages yet" : (last.senderId.equalsIgnoreCase(ctx.user.id) ? "You: " : "") + last.text.replace('\n', ' ');
        Label p = UI.label(preview.replace("\n", " "), "muted");
        p.setMaxWidth(170);
        p.setTextOverrun(OverrunStyle.ELLIPSIS);
        HBox top = UI.row(6, n, UI.grow(), time);
        HBox bottom = UI.row(6, UI.chip(c.courseCode, null), p, UI.grow());
        if (unread > 0) bottom.getChildren().add(UI.label(String.valueOf(unread), "unread-badge"));
        HBox row = UI.row(10, UI.avatar(name, 42), new VBox(3, top, bottom));
        HBox.setHgrow(row.getChildren().get(1), Priority.ALWAYS);
        row.getStyleClass().add("conv-item");
        row.setMaxWidth(290);
        return row;
    }

    @Override public void refresh() {
        ctx.hub.messaging.markDelivered(ctx.user.id);
        if (!ctx.isStudent()) {
            refreshTeacherLists();
            if (current != null) renderChat(false);
            return;
        }
        Conversation keep = current;
        List<Conversation> all = ctx.hub.messaging.conversationsOf(ctx.user.id);
        suppressSelect = true;
        list.getItems().setAll(all);
        list.refresh();
        if (keep != null) for (Conversation c : all) if (c.id == keep.id) { list.getSelectionModel().select(c); current = c; }
        suppressSelect = false;
        if (current != null) renderChat(false);
    }

    /** Level 1: the courses taught by this teacher. */
    private void refreshTeacherLists() {
        List<String> labels = new ArrayList<>();
        List<String> codes = new ArrayList<>();
        for (Assignment a : ctx.hub.catalog.assignmentsOf(ctx.user.id)) {
            if (!codes.contains(a.courseCode)) {
                codes.add(a.courseCode);
                labels.add(a.courseCode + " - " + ctx.hub.catalog.displayName(a.courseCode, ""));
            }
        }
        String keep = selectedCourse;
        suppressSelect = true;
        courseList.getItems().setAll(labels);
        if (keep != null && codes.contains(keep)) {
            courseList.getSelectionModel().select(codes.indexOf(keep));
            selectedCourse = keep;
        } else if (!labels.isEmpty()) {
            courseList.getSelectionModel().select(0);
            selectedCourse = codes.get(0);
        } else {
            selectedCourse = null;
        }
        suppressSelect = false;
        loadTeacherStudents();

        // Keep the student of the open chat highlighted when the screen refreshes.
        if (current != null && current.courseCode.equalsIgnoreCase(selectedCourse)) {
            suppressSelect = true;
            for (Enrollment e : studentList.getItems()) {
                if (e.studentId.equalsIgnoreCase(current.studentId)) studentList.getSelectionModel().select(e);
            }
            suppressSelect = false;
        }
    }

    /** Level 2: enrolled students of the selected course. */
    private void loadTeacherStudents() {
        List<Enrollment> students = new ArrayList<>();
        if (selectedCourse != null) {
            for (Enrollment e : ctx.hub.teachers.roster(ctx.user.id, selectedCourse)) {
                if (e.enrolled) students.add(e);
            }
        }
        suppressSelect = true;
        studentList.getItems().setAll(students);
        studentList.refresh();
        suppressSelect = false;
    }

    private static String codeOf(String label) {
        if (label == null) return null;
        int i = label.indexOf(" - ");
        return i < 0 ? label : label.substring(0, i);
    }

    // ------------------------------------------------------------ chat

    public void openThread(String otherId, String courseCode) {
        Conversation c = ctx.hub.messaging.open(ctx.user, otherId, courseCode);
        if (!ctx.isStudent()) {
            selectedCourse = courseCode;
            refreshTeacherLists();
            suppressSelect = true;
            for (Enrollment e : studentList.getItems()) {
                if (e.studentId.equalsIgnoreCase(otherId)) studentList.getSelectionModel().select(e);
            }
            suppressSelect = false;
        } else {
            refresh();
            for (Conversation x : list.getItems()) if (x.id == c.id) { list.getSelectionModel().select(x); }
        }
        open(c);
    }

    private void open(Conversation c) {
        current = c;
        renderedUpTo = 0;
        ctx.hub.messaging.markRead(ctx.user.id, c);
        buildHeader(c);
        renderChat(true);
        if (ctx.isStudent()) list.refresh();
    }

    private void showEmpty() {
        headerBox.getChildren().clear();
        String hint = ctx.isStudent()
                ? "Select a conversation, or start a new chat with your instructor."
                : "Choose a course, then a student, to open their private chat.";
        chat.getChildren().setAll(UI.label(hint, "muted"));
        composer.setDisable(true);
        send.setDisable(true);
    }

    private void buildHeader(Conversation c) {
        User other = ctx.hub.db.findUser(c.otherParty(ctx.user.id));
        Student student = (Student) ctx.hub.db.findUser(c.studentId);
        String subject = c.courseCode + " - " + ctx.hub.catalog.displayName(c.courseCode, "");
        String context = ctx.isStudent()
                ? subject + "   |   " + (other == null ? "" : other.gmail)
                : subject + "   |   Roll no. " + c.studentId + "   |   " + (student == null ? "" : student.semester().label() + "   |   " + student.gmail);
        User learner = ctx.hub.db.findUser(c.studentId);
        boolean canSend = !(learner instanceof Student) || ctx.hub.enrollments.canMessage((Student) learner, c.courseCode);
        VBox names = new VBox(2, UI.label(other == null ? "?" : other.name, "h3"), UI.label(context, "muted"));
        if (!canSend) names.getChildren().add(UI.label(ctx.isStudent()
                ? "Read-only: this subject is not in your current semester."
                : "Read-only: this subject is not in the student's current semester.", "muted"));
        HBox h = UI.row(12, UI.avatar(other == null ? "?" : other.name, 42), names);
        h.getStyleClass().add("chat-header");
        headerBox.getChildren().setAll(h);
        composer.setDisable(!canSend);
        send.setDisable(!canSend);
    }

    private void renderChat(boolean forceScroll) {
        if (current == null) return;
        List<Message> msgs = ctx.hub.messaging.messagesOf(current.id);
        chat.getChildren().clear();
        long lastDay = Long.MIN_VALUE;
        int maxId = renderedUpTo;
        for (Message m : msgs) {
            long day = java.time.Instant.ofEpochMilli(m.time).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay();
            if (day != lastDay) {
                chat.getChildren().add(centered(UI.label(day == LocalDate.now().toEpochDay() ? "Today" : Fmt.day(day), "day-pill")));
                lastDay = day;
            }
            Node b = bubble(m);
            chat.getChildren().add(b);
            if (m.id > renderedUpTo && renderedUpTo > 0) Motion.pop(((HBox) b).getChildren().get(0));
            maxId = Math.max(maxId, m.id);
        }
        if (msgs.isEmpty()) chat.getChildren().add(centered(UI.label("Say hello - ask your question about " + current.courseCode + ".", "muted")));
        boolean grew = maxId > renderedUpTo;
        renderedUpTo = maxId;
        if (forceScroll || grew) Platform.runLater(() -> chatScroll.setVvalue(1.0));
    }

    private Node centered(Node n) {
        HBox h = new HBox(n);
        h.setAlignment(Pos.CENTER);
        h.setPadding(new Insets(6, 0, 6, 0));
        return h;
    }

    private Node bubble(Message m) {
        boolean mine = m.senderId.equalsIgnoreCase(ctx.user.id);
        Label text = UI.wrap(m.text);
        text.setMaxWidth(440);
        HBox foot = UI.row(5, UI.label(Fmt.clock(m.time), "ticks"));
        foot.setAlignment(Pos.CENTER_RIGHT);
        if (mine) {
            Label t = UI.label(m.ticks(), m.status == Message.READ ? "ticks-read" : "ticks");
            foot.getChildren().add(t);
        }
        VBox b = new VBox(2, text, foot);
        b.getStyleClass().add(mine ? "bubble-me" : "bubble-them");
        b.setMaxWidth(480);
        HBox row = new HBox(b);
        row.setAlignment(mine ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        return row;
    }

    private void sendMessage() {
        Check.found(current, "Select a conversation first.");
        ctx.hub.messaging.send(ctx.user, current, composer.getText());
        composer.clear();
        refresh();
        renderChat(true);
    }

    // ------------------------------------------------------------ new chat (student)

    private void newChat() {
        List<Enrollment> options = new ArrayList<>();
        for (Enrollment e : ctx.hub.enrollments.accessibleOf(ctx.student())) if (e.hasInstructor()) options.add(e);
        if (options.isEmpty()) { UI.info("New chat", "Save a course and choose an instructor first (My Courses)."); return; }
        ChoiceDialog<Enrollment> d = new ChoiceDialog<>(options.get(0), options);
        d.setTitle("New chat");
        d.setHeaderText("Message the instructor of which subject?");
        d.setContentText("Subject:");
        d.getDialogPane().setMinWidth(520);
        Enrollment r = d.showAndWait().orElse(null);
        if (r != null) openThread(r.instructorId, r.courseCode);
    }
}
