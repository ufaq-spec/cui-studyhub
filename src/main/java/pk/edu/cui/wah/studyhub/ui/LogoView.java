package pk.edu.cui.wah.studyhub.ui;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;


/**
 * Logo slot. Drop the official file at src/main/resources/images/cui_wah_logo.png and it is used
 * automatically; until then a neutral "CUI Wah" placeholder badge is drawn.
 */
public final class LogoView {
    private LogoView() { }

    public static Node create(double size) {
        java.net.URL file = LogoView.class.getResource("/images/cui_wah_logo.png");
        if (file != null) return new StackPane(new ImageView(new Image(file.toExternalForm(), size, size, true, true)));
        Label cui = UI.label("CUI", "logo-text");
        cui.setStyle("-fx-font-size: " + (size * 0.34) + "px;");
        Label wah = UI.label("WAH", "logo-text");
        wah.setStyle("-fx-font-size: " + (size * 0.17) + "px; -fx-text-fill: #dba34d;");
        VBox v = new VBox(-2, cui, wah);
        v.setAlignment(javafx.geometry.Pos.CENTER);
        StackPane s = new StackPane(v);
        s.getStyleClass().add("logo-circle");
        s.setMinSize(size, size);
        s.setMaxSize(size, size);
        return s;
    }
}
