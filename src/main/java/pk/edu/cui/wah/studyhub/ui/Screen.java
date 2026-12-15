package pk.edu.cui.wah.studyhub.ui;

import javafx.scene.Node;

/** One page of the application. The shell calls refresh() whenever the page is shown. */
public interface Screen {
    Node view();

    /** Re-read data from the services and rebuild what is on screen. */
    void refresh();

    /** Called when the user leaves the page (or logs out / closes the window). */
    default void onHide() { }
}
