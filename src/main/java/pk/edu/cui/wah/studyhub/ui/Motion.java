package pk.edu.cui.wah.studyhub.ui;

import javafx.animation.*;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ProgressBar;
import javafx.util.Duration;

/** All animations in one place: fade/slide transitions, bubble pop-in, animated progress, hover scale. */
public final class Motion {
    private Motion() { }

    /** Smooth screen change: fade in while sliding up a little. */
    public static void slideIn(Node n) {
        n.setOpacity(0);
        n.setTranslateY(14);
        FadeTransition f = new FadeTransition(Duration.millis(260), n);
        f.setToValue(1);
        TranslateTransition t = new TranslateTransition(Duration.millis(260), n);
        t.setToY(0);
        t.setInterpolator(Interpolator.EASE_OUT);
        new ParallelTransition(f, t).play();
    }

    public static void fadeIn(Node n, int ms) {
        n.setOpacity(0);
        FadeTransition f = new FadeTransition(Duration.millis(ms), n);
        f.setToValue(1);
        f.play();
    }

    /** Chat bubble / toast pop. */
    public static void pop(Node n) {
        n.setOpacity(0);
        n.setScaleX(0.85);
        n.setScaleY(0.85);
        ScaleTransition s = new ScaleTransition(Duration.millis(220), n);
        s.setToX(1);
        s.setToY(1);
        s.setInterpolator(Interpolator.EASE_OUT);
        FadeTransition f = new FadeTransition(Duration.millis(220), n);
        f.setToValue(1);
        new ParallelTransition(s, f).play();
    }

    /** Animates a progress bar from its current value to {@code target} (0..1). */
    public static void progress(ProgressBar bar, double target) {
        Timeline tl = new Timeline(new KeyFrame(Duration.millis(550),
                new KeyValue(bar.progressProperty(), target, Interpolator.EASE_BOTH)));
        tl.play();
        if (target >= 0.999) { if (!bar.getStyleClass().contains("done")) bar.getStyleClass().add("done"); }
        else bar.getStyleClass().remove("done");
    }

    /** Subtle grow on hover for buttons. */
    public static void hoverScale(Button b) {
        b.setOnMouseEntered(e -> scale(b, 1.04));
        b.setOnMouseExited(e -> scale(b, 1.0));
    }

    private static void scale(Node n, double to) {
        ScaleTransition s = new ScaleTransition(Duration.millis(120), n);
        s.setToX(to);
        s.setToY(to);
        s.play();
    }

    public static void shake(Node n) {
        TranslateTransition t = new TranslateTransition(Duration.millis(60), n);
        t.setFromX(0);
        t.setByX(9);
        t.setCycleCount(6);
        t.setAutoReverse(true);
        t.setOnFinished(e -> n.setTranslateX(0));
        t.play();
    }
}
