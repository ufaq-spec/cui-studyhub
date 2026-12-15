package pk.edu.cui.wah.studyhub.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.*;
import pk.edu.cui.wah.studyhub.util.Log;
import pk.edu.cui.wah.studyhub.util.StudyHubException;

import java.util.function.Function;

/** Small builders so the screens stay short and look the same. */
public final class UI {
    private UI() { }

    public static Label label(String text, String... styleClasses) {
        Label l = new Label(text);
        l.getStyleClass().addAll(styleClasses);
        return l;
    }

    public static Label wrap(String text, String... styleClasses) {
        Label l = label(text, styleClasses);
        l.setWrapText(true);
        return l;
    }

    public static Button button(String text, String style, Runnable action) {
        Button b = new Button(text);
        b.getStyleClass().add(style);
        b.setOnAction(e -> attempt(action));
        return b;
    }

    public static VBox card(double spacing, Node... children) {
        VBox v = new VBox(spacing, children);
        v.getStyleClass().add("card");
        return v;
    }

    public static Region grow() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        VBox.setVgrow(r, Priority.ALWAYS);
        return r;
    }

    public static HBox row(double spacing, Node... children) {
        HBox h = new HBox(spacing, children);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    public static VBox page(Node... children) {
        VBox v = new VBox(14, children);
        v.setPadding(new Insets(20));
        return v;
    }

    public static ScrollPane scroll(Node content) {
        ScrollPane s = new ScrollPane(content);
        s.setFitToWidth(true);
        return s;
    }

    public static TextField field(String prompt) {
        TextField t = new TextField();
        t.setPromptText(prompt);
        return t;
    }

    public static Label chip(String text, String variant) {
        return label(text, variant == null ? "chip" : "chip-" + variant);
    }

    public static <T> TableColumn<T, String> col(String title, double width, Function<T, String> f) {
        TableColumn<T, String> c = new TableColumn<>(title);
        c.setPrefWidth(width);
        c.setCellValueFactory(cd -> new javafx.beans.property.SimpleStringProperty(f.apply(cd.getValue())));
        return c;
    }

    /** Runs an action and turns business-rule errors into a friendly dialog instead of a crash. */
    public static void attempt(Runnable action) {
        try {
            action.run();
        } catch (StudyHubException e) {
            error(e.getMessage());
        } catch (RuntimeException e) {
            Log.warn("SYSTEM", "Unexpected error: " + e);
            e.printStackTrace();
            error("Something went wrong: " + e.getMessage());
        }
    }

    public static void error(String message) {
        Alert a = new Alert(Alert.AlertType.WARNING, message, ButtonType.OK);
        a.setHeaderText(null);
        a.setTitle("CUI Wah Study Hub");
        a.showAndWait();
    }

    public static void info(String title, String message) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        a.setHeaderText(null);
        a.setTitle(title);
        a.getDialogPane().setMinWidth(420);
        a.showAndWait();
    }

    public static boolean confirm(String message) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        a.setHeaderText(null);
        a.setTitle("Please confirm");
        return a.showAndWait().orElse(null) == ButtonType.YES;
    }

    /** Single-line input dialog; returns null when cancelled. */
    public static String ask(String title, String prompt) {
        TextInputDialog d = new TextInputDialog();
        d.setTitle(title);
        d.setHeaderText(null);
        d.setContentText(prompt);
        d.getDialogPane().setMinWidth(460);
        return d.showAndWait().orElse(null);
    }

    public static void copy(String text) {
        ClipboardContent c = new ClipboardContent();
        c.putString(text);
        Clipboard.getSystemClipboard().setContent(c);
    }

    public static String initials(String name) {
        String[] p = name.trim().split("\\s+");
        String s = p[0].substring(0, 1) + (p.length > 1 ? p[p.length - 1].substring(0, 1) : "");
        return s.toUpperCase();
    }

    public static StackPane avatar(String name, double size) {
        Label t = label(initials(name), "avatar-text");
        StackPane s = new StackPane(t);
        s.getStyleClass().add("avatar");
        s.setMinSize(size, size);
        s.setMaxSize(size, size);
        return s;
    }
}
