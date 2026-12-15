package pk.edu.cui.wah.studyhub.ui;

import javafx.application.HostServices;
import pk.edu.cui.wah.studyhub.model.Material;
import pk.edu.cui.wah.studyhub.util.Log;

import java.awt.Desktop;
import java.io.File;

/** Opens a material: web links in the browser, local files in the computer's default program. */
public class LinkOpener {

    /** Returns null if it worked, otherwise a message for the user. */
    public static String open(HostServices host, Material m) {
        Log.info("MATERIAL", "Open requested: '" + m.title + "' v" + m.version);
        String lower = m.location.toLowerCase();
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            host.showDocument(m.location);
            return null;
        }
        File f = new File(m.location);
        if (!f.exists()) return "This file no longer exists:\n" + m.location;
        try {
            Desktop.getDesktop().open(f);
            return null;
        } catch (Exception e) {
            return "Cannot open this file: " + e.getMessage();
        }
    }
}
