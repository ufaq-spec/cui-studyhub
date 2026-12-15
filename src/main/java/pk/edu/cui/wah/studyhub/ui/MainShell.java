package pk.edu.cui.wah.studyhub.ui;

import javafx.animation.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;
import pk.edu.cui.wah.studyhub.util.Log;

import java.util.ArrayList;
import java.util.List;

/** Logged-in frame: branded top bar, role-based navigation, animated page switching, toasts, message polling. */
public final class MainShell implements Navigator {
    private final AppContext ctx;
    private final Runnable onLogout;
    private final BorderPane root = new BorderPane();
    private final StackPane stage = new StackPane();
    private final StackPane center = new StackPane();
    private final ScrollPane scroller = new ScrollPane(center);
    private final ToggleGroup group = new ToggleGroup();
    private final List<ToggleButton> buttons = new ArrayList<>();
    private final List<Screen> screens = new ArrayList<>();
    private final Label toastLabel = UI.label("", "toast");
    private Screen currentScreen;
    private DriveView drive;
    private JournalView journal;
    private StudyViewer viewer;
    private Screen viewerReturn;
    private MessagesView messages;
    private InvitationsView invitations;
    private ToggleButton messagesButton, invitesButton;

    public MainShell(AppContext ctx, Runnable onLogout) {
        this.ctx = ctx;
        this.onLogout = onLogout;
        ctx.nav = this;
        buildTop();
        buildNav();
        center.setPadding(Insets.EMPTY);
        scroller.setFitToWidth(true);
        scroller.setFitToHeight(true);
        scroller.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        toastLabel.setVisible(false);
        StackPane.setAlignment(toastLabel, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toastLabel, new Insets(0, 0, 24, 0));
        stage.getChildren().addAll(scroller, toastLabel);
        root.setCenter(stage);
        select(0);
        if (ctx.isStudent()) {
            int pending = ctx.hub.teachers.pendingFor(ctx.student()).size();
            if (pending > 0) toast(pending == 1 ? "You have 1 class invitation." : "You have " + pending + " class invitations.");
        }
    }

    public Node view() { return root; }

    // ------------------------------------------------------------ construction

    private void buildTop() {
        Label brand = UI.label("CUI Wah Study Hub", "brand");
        Label sub = UI.label("COMSATS University Islamabad - Wah Campus", "muted");
        sub.setStyle("-fx-text-fill: #94979e;");
        HBox who = UI.row(8, UI.label(ctx.user.name), UI.label("|"), UI.label(ctx.user.badge()));
        who.getStyleClass().add("chip-user");
        Button refresh = UI.button("Refresh", "btn-light", () -> { ctx.hub.catalog.reconcile(); refreshAll(); toast("Refreshed"); });
        Button logout = UI.button("Logout", "btn-light", this::logout);
        HBox bar = UI.row(14, LogoView.create(44), new VBox(0, brand, sub), UI.grow(), who, refresh, logout);
        bar.getStyleClass().add("topbar");
        Region line = new Region();
        line.getStyleClass().add("topbar-line");
        root.setTop(new VBox(bar, line));
    }

    private void buildNav() {
        VBox nav = new VBox(6);
        nav.getStyleClass().add("nav");
        if (ctx.isStudent()) {
            add(nav, "Course Catalogue", new CatalogView(ctx));
            add(nav, "My Courses", new MyCoursesView(ctx));
            drive = new DriveView(ctx);
            add(nav, "Teacher Drive Material", drive);
            journal = new JournalView(ctx);
            add(nav, "Study Journal", journal);
            viewer = new StudyViewer(ctx);          // no nav button: opened from Drive or the Journal
            addHidden(nav, viewer);
            add(nav, "Q&A Board", new BoardView(ctx));
            messages = new MessagesView(ctx);
            messagesButton = add(nav, "Messages", messages);
            invitations = new InvitationsView(ctx);
            invitesButton = add(nav, "Invitations", invitations);
            add(nav, "AI Assistant", new AiAssistantView(ctx));
        } else {
            add(nav, "Teacher Portal", new TeacherPortalView(ctx));
            messages = new MessagesView(ctx);
            messagesButton = add(nav, "Messages", messages);
        }
        nav.getChildren().add(UI.grow());
        nav.getChildren().add(UI.wrap("Contact is by Gmail only.\nNo phone numbers are stored.", "muted"));
        root.setLeft(nav);
        updateBadges();
    }

    private ToggleButton add(VBox nav, String title, Screen screen) {
        ToggleButton b = new ToggleButton(title);
        b.getStyleClass().add("nav-button");
        b.setToggleGroup(group);
        int index = buttons.size();
        b.setOnAction(e -> { if (!b.isSelected()) b.setSelected(true); select(index); });
        buttons.add(b);
        screens.add(screen);
        nav.getChildren().add(b);
        return b;
    }

    /** Registers a page that has no visible nav button (for example the in-app file viewer). */
    private void addHidden(VBox nav, Screen screen) {
        ToggleButton b = new ToggleButton(screen.getClass().getSimpleName());
        b.setToggleGroup(group);
        b.setVisible(false);
        b.setManaged(false);
        buttons.add(b);
        screens.add(screen);
        nav.getChildren().add(b);
    }

    // ------------------------------------------------------------ navigation

    private void select(int index) {
        if (currentScreen != null && currentScreen != screens.get(index)) currentScreen.onHide();
        currentScreen = screens.get(index);
        buttons.get(index).setSelected(true);
        updateBadges();
        try {
            currentScreen.refresh();
        } catch (RuntimeException e) {
            Log.warn("SYSTEM", "Screen refresh failed: " + e);
            e.printStackTrace();
        }
        Node v = currentScreen.view();
        center.getChildren().setAll(v);
        scroller.setVvalue(0);            // every page opens at the top
        Motion.slideIn(v);
        Log.info("SYSTEM", ctx.user.id + " opened '" + buttons.get(index).getText() + "'");
    }

    @Override public void goDrive(String courseCode) {
        select(screens.indexOf(drive));
        drive.select(courseCode);
    }

    @Override public void goMessages(String otherUserId, String courseCode) {
        select(screens.indexOf(messages));
        messages.openThread(otherUserId, courseCode);
    }

    @Override public void goJournal(String courseCode, int materialId) {
        if (journal == null) return;
        select(screens.indexOf(journal));
        journal.openStudy(courseCode, materialId);
    }

    @Override public void goStudy(String courseCode, int materialId, int minutes) {
        if (viewer == null) return;
        if (currentScreen != viewer) viewerReturn = currentScreen;
        select(screens.indexOf(viewer));
        viewer.open(courseCode, materialId, minutes);
    }

    @Override public void closeStudy() {
        Screen back = viewerReturn == null ? journal : viewerReturn;
        if (back == null || !screens.contains(back)) back = journal;
        if (back != null) select(screens.indexOf(back));
    }

    @Override public void refreshAll() {
        if (currentScreen != null) currentScreen.refresh();
        updateBadges();
    }

    private void updateBadges() {
        if (messagesButton != null) {
            int n = ctx.hub.messaging.totalUnread(ctx.user.id);
            messagesButton.setText(n > 0 ? "Messages  (" + n + " new)" : "Messages");
        }
        if (invitesButton != null) {
            int n = ctx.hub.teachers.pendingFor(ctx.student()).size();
            invitesButton.setText(n > 0 ? "Invitations  (" + n + ")" : "Invitations");
        }
    }

    // ------------------------------------------------------------ toast / logout

    @Override public void toast(String message) {
        toastLabel.setText(message);
        toastLabel.setVisible(true);
        Motion.pop(toastLabel);
        PauseTransition pause = new PauseTransition(Duration.seconds(2.4));
        pause.setOnFinished(e -> {
            FadeTransition f = new FadeTransition(Duration.millis(300), toastLabel);
            f.setToValue(0);
            f.setOnFinished(x -> toastLabel.setVisible(false));
            f.play();
        });
        pause.play();
    }

    /** Stops timers and saves a running study session. Also used when the window closes. */
    public void shutdown() {
        for (Screen s : screens) s.onHide();
    }

    private void logout() {
        shutdown();
        Log.info("AUTH", "Logout: " + ctx.user.id);
        onLogout.run();
    }
}
