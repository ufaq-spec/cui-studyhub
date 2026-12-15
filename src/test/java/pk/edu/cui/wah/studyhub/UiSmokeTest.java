package pk.edu.cui.wah.studyhub;

import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.WritableImage;
import pk.edu.cui.wah.studyhub.model.*;
import pk.edu.cui.wah.studyhub.service.ServiceHub;
import pk.edu.cui.wah.studyhub.ui.*;

import javax.imageio.ImageIO;
import java.io.File;
import java.nio.file.Files;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Builds every screen for a student and a teacher, drives a few actions and saves PNG screenshots. */
public final class UiSmokeTest {
    static Scene scene;
    static String outDir;

    public static void main(String[] args) throws Exception {
        outDir = args.length > 0 ? args[0] : "/tmp/shots";
        new File(outDir).mkdirs();
        CountDownLatch started = new CountDownLatch(1);
        Platform.startup(started::countDown);
        started.await();
        CountDownLatch done = new CountDownLatch(1);
        Throwable[] err = new Throwable[1];
        Platform.runLater(() -> {
            try { run(); } catch (Throwable t) { err[0] = t; } finally { done.countDown(); }
        });
        if (!done.await(120, TimeUnit.SECONDS)) { System.out.println("UI smoke: TIMEOUT"); System.exit(2); }
        if (err[0] != null) { err[0].printStackTrace(); System.out.println("UI smoke: FAILED"); System.exit(1); }
        System.out.println("UI smoke: OK");
        System.exit(0);
    }

    static void shot(String name, javafx.scene.Node n) throws Exception {
        scene.setRoot((Parent) n);
        scene.getRoot().applyCss();
        scene.getRoot().layout();
        Object key = new Object();
        javafx.animation.PauseTransition pt = new javafx.animation.PauseTransition(javafx.util.Duration.millis(900));
        pt.setOnFinished(e -> Platform.exitNestedEventLoop(key, null));
        pt.play();
        Platform.enterNestedEventLoop(key);
        WritableImage img = scene.snapshot(null);
        ImageIO.write(SwingFXUtils.fromFXImage(img, null), "png", new File(outDir, name + ".png"));
    }

    static void run() throws Exception {
        pk.edu.cui.wah.studyhub.persistence.Database.file = Files.createTempDirectory("cuiui").toString() + "/t.dat";
        ServiceHub hub = new ServiceHub();
        scene = new Scene(new javafx.scene.layout.Pane(), 1280, 800);
        scene.getStylesheets().add(UiSmokeTest.class.getResource("/css/cui-theme.css").toExternalForm());
        javafx.stage.Stage st = new javafx.stage.Stage();
        st.setScene(scene);
        st.show();

        shot("01_login", new LoginView(hub, u -> { }).view());

        // ---- student
        Student hassan = (Student) hub.accounts.login("SP26-BCS-014", "Demo@1234");
        AppContext sc = new AppContext(hub, hassan, null);
        MainShell shell = new MainShell(sc, () -> { });
        shot("02_student_shell", shell.view());

        hub.enrollments.put(hassan, "CSC241", "NADIR.SHAH", true);
        hub.enrollments.put(hassan, "PHY124", "", false);
        for (Material m : hub.materials.forStudent(hassan, "CSC241")) if (m.folder.startsWith("Unit 1") && m.id % 2 == 1) hub.progress.setDone(hassan, m, true);
        hub.progress.addEntry(hassan, "CSC241", 0, 5400, "Revised constructors and overloading");

        sc.nav = new Navigator() {
            public void toast(String m) { }
            public void refreshAll() { }
            public void goDrive(String c) { }
            public void goMessages(String o, String c) { }
        };
        CatalogView cat = new CatalogView(sc); cat.refresh(); shot("03_catalog", cat.view());
        MyCoursesView my = new MyCoursesView(sc); my.refresh(); shot("04_my_courses", my.view());
        DriveView drive = new DriveView(sc); drive.select("CSC241"); shot("05_drive", drive.view());
        JournalView jr = new JournalView(sc); jr.refresh(); shot("06_journal", jr.view());
        BoardView bv = new BoardView(sc); bv.refresh(); shot("07_board", bv.view());

        Teacher nadir = (Teacher) hub.db.findUser("NADIR.SHAH");
        Conversation conv = hub.messaging.open(hassan, nadir.id, "CSC241");
        hub.messaging.send(hassan, conv, "Sir, are constructors covered in Quiz 1?");
        hub.messaging.markDelivered(nadir.id);
        hub.messaging.send(nadir, conv, "Yes, up to constructor overloading. Slides 1-5 of Unit 1.");
        MessagesView mv = new MessagesView(sc); mv.refresh(); mv.openThread(nadir.id, "CSC241"); shot("08_messages_student", mv.view());
        InvitationsView iv = new InvitationsView(sc); iv.refresh(); shot("09_invites", iv.view());
        shell.shutdown();

        // ---- teacher
        AppContext tc = new AppContext(hub, nadir, null);
        tc.nav = sc.nav;
        TeacherPortalView tp = new TeacherPortalView(tc); tp.refresh(); shot("10_teacher_portal", tp.view());
        MessagesView tm = new MessagesView(tc); tm.refresh(); tm.openThread("SP26-BCS-014", "CSC241"); shot("11_messages_teacher", tm.view());
        BoardView tb = new BoardView(tc); tb.refresh(); shot("12_board_teacher", tb.view());
        MainShell tshell = new MainShell(tc, () -> { }); shot("13_teacher_shell", tshell.view()); tshell.shutdown();
    }
}
