package pk.edu.cui.wah.studyhub.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import pk.edu.cui.wah.studyhub.domain.Semester;
import pk.edu.cui.wah.studyhub.domain.SemesterInfo;
import pk.edu.cui.wah.studyhub.model.User;
import pk.edu.cui.wah.studyhub.service.ServiceHub;
import pk.edu.cui.wah.studyhub.util.StudyHubException;

import java.io.File;
import java.util.function.Consumer;

/** Branded login / create-account page. */
public final class LoginView {
    private final ServiceHub hub;
    private final Consumer<User> onLogin;
    private final HBox root = new HBox();

    public LoginView(ServiceHub hub, Consumer<User> onLogin) {
        this.hub = hub;
        this.onLogin = onLogin;
        build();
    }

    public Node view() { return root; }

    private void build() {
        // ---- left brand panel
        Label title = UI.label("CUI Wah Study Hub", "h1", "on-dark");
        title.setStyle("-fx-font-size: 32px;");
        VBox brand = new VBox(14,
                loginLogo(110), title,
                UI.label("COMSATS University Islamabad - Wah Campus", "on-dark"),
                UI.wrap("Choose your instructor, follow their Drive slides, track every file you finish, "
                        + "and ask your teacher or seniors - all in one place.", "on-dark"),
                bullet("Course catalogue for the whole BS CS degree"),
                bullet("Teacher Drive materials with progress tracking"),
                bullet("Study journal with credit-hour based targets"),
                bullet("Direct messages with your teachers (Gmail only, no phone numbers)"));
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setPadding(new Insets(50));

        // campus photo from assets/background.jpg (falls back to the old blue gradient if missing)
        Image bg = loadAsset("background.jpg", 0);
        StackPane brandPane = new StackPane();
        if (bg != null) {
            Region photo = new Region();
            photo.setBackground(new Background(new BackgroundImage(bg,
                    BackgroundRepeat.NO_REPEAT, BackgroundRepeat.NO_REPEAT, BackgroundPosition.CENTER,
                    new BackgroundSize(1, 1, true, true, false, true))));   // cover
            Region shade = new Region();   // dark blue tint so the white text stays readable on the bright photo
            shade.setStyle("-fx-background-color: linear-gradient(to bottom, rgba(18,20,22,0.35), rgba(18,20,22,0.92));");
            brandPane.getChildren().addAll(photo, shade, brand);
        } else {
            brandPane.getStyleClass().add("login-brand");
            brandPane.getChildren().add(brand);
        }
        brandPane.setPrefWidth(520);

        // ---- right card
        TabPane tabs = new TabPane(new Tab("Login", loginPane()), new Tab("Create account", registerPane()));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox card = new VBox(tabs);
        card.getStyleClass().add("login-card");
        card.setMaxWidth(460);
        card.setPrefHeight(600);
        card.setMaxHeight(600);
        StackPane right = new StackPane(card);
        right.setStyle("-fx-background-color: #1c1d21;");
        right.setPadding(new Insets(30));
        HBox.setHgrow(right, Priority.ALWAYS);

        root.getChildren().addAll(brandPane, right);
        Motion.fadeIn(card, 600);
        Motion.slideIn(brand);
    }

    /** Loads assets/<name> from the project folder. Returns null if it is missing, so the old look still works. */
    private static Image loadAsset(String name, double size) {
        File f = new File("assets", name);
        if (!f.isFile()) return null;
        Image img = size > 0
                ? new Image(f.toURI().toString(), size * 2, size * 2, true, true)   // 2x for sharpness
                : new Image(f.toURI().toString());
        return img.isError() ? null : img;
    }

    /** Round CUI logo from assets/logo.png; falls back to the old badge if the file is missing. */
    private static Node loginLogo(double size) {
        Image img = loadAsset("logo.png", size);
        if (img == null) return LogoView.create(size);
        ImageView iv = new ImageView(img);
        iv.setFitWidth(size);
        iv.setFitHeight(size);
        iv.setPreserveRatio(true);
        iv.setSmooth(true);
        iv.setClip(new Circle(size / 2, size / 2, size / 2));
        StackPane holder = new StackPane(iv);
        holder.setMinSize(size, size);
        holder.setMaxSize(size, size);
        holder.setEffect(new DropShadow(14, 0, 4, Color.rgb(0, 0, 0, 0.35)));
        return holder;
    }

    private Node bullet(String text) {
        Label l = UI.wrap("\u2713  " + text, "on-dark");
        l.setStyle("-fx-text-fill: #c9cbd0;");
        return l;
    }

    private Node loginPane() {
        TextField id = UI.field("Registration no. (SP26-BCS-014) or teacher ID");
        PasswordField pw = new PasswordField();
        pw.setPromptText("Password");
        Label msg = UI.label("", "hint-bad");
        Button go = UI.button("Login", "btn-primary", () -> {});
        go.setMaxWidth(Double.MAX_VALUE);
        Runnable doLogin = () -> {
            try {
                User u = hub.accounts.login(id.getText(), pw.getText());
                pw.clear();
                onLogin.accept(u);
            } catch (StudyHubException e) {
                pw.clear();
                msg.setText(e.getMessage());
                Motion.shake(go);
            }
        };
        go.setOnAction(e -> doLogin.run());
        pw.setOnAction(e -> doLogin.run());
        id.setOnAction(e -> pw.requestFocus());
        VBox v = new VBox(10, UI.label("Welcome back", "h2"), UI.label("Sign in to continue", "muted"), id, pw, msg, go);
        v.setPadding(new Insets(16, 4, 4, 4));
        return v;
    }

    private Node registerPane() {
        ToggleGroup g = new ToggleGroup();
        RadioButton student = new RadioButton("Student");
        RadioButton teacher = new RadioButton("Teacher");
        student.setToggleGroup(g); teacher.setToggleGroup(g);
        student.setSelected(true);
        TextField name = UI.field("Full name");
        TextField id = UI.field("Registration no. (SP26-BCS-014)");
        TextField gmail = UI.field("Gmail address (name@gmail.com)");
        PasswordField pw = new PasswordField(); pw.setPromptText("Password (8+ characters, letter + digit)");
        PasswordField confirm = new PasswordField(); confirm.setPromptText("Confirm password");
        PasswordField code = new PasswordField(); code.setPromptText("Teacher verification code");
        Label hint = UI.label("", "hint-ok");
        Label msg = UI.label("", "hint-bad");
        code.managedProperty().bind(code.visibleProperty());
        code.setVisible(false);

        Runnable updateHint = () -> {
            if (teacher.isSelected()) { hint.setText(""); return; }
            String reg = id.getText().trim();
            if (reg.isEmpty()) { hint.setText(""); return; }
            if (!Semester.isValidReg(reg)) { hint.setText("Format: SP26-BCS-014"); hint.getStyleClass().setAll("label", "hint-bad"); return; }
            SemesterInfo info = Semester.describe(reg, null);
            if (!info.isVerified()) {
                hint.setText("That batch has not started yet - check for typos.");
                hint.getStyleClass().setAll("label", "hint-bad");
            } else {
                hint.setText("Detected: batch " + Semester.batch(reg) + " - " + info.label()
                        + (info.status.equals("GRADUATED") ? "" : "  (a teacher can correct this if you froze or repeated)"));
                hint.getStyleClass().setAll("label", "hint-ok");
            }
        };
        id.textProperty().addListener((o, a, b) -> updateHint.run());
        g.selectedToggleProperty().addListener((o, a, b) -> {
            boolean t = teacher.isSelected();
            code.setVisible(t);
            id.setPromptText(t ? "Teacher ID (e.g. NADIR.SHAH)" : "Registration no. (SP26-BCS-014)");
            updateHint.run();
        });

        Button create = UI.button("Create account", "btn-primary", () -> {
            try {
                hub.accounts.register(teacher.isSelected(), name.getText(), id.getText(),
                        gmail.getText(), pw.getText(), confirm.getText(), code.getText());
                msg.setText("");
                UI.info("Account created", "Your account is ready. You can log in now.");
                pw.clear(); confirm.clear(); code.clear();
            } catch (StudyHubException e) {
                msg.setText(e.getMessage());
            }
        });
        create.setMaxWidth(Double.MAX_VALUE);
        Label privacy = UI.wrap("Privacy: only your Gmail address is stored as contact detail. Phone numbers are never collected or shown.", "muted");
        VBox v = new VBox(8, UI.label("Create your account", "h2"), UI.row(14, student, teacher), name, id, hint, gmail, pw, confirm, code, msg, create, privacy);
        v.setPadding(new Insets(12, 4, 4, 4));
        return UI.scroll(v);
    }
}
