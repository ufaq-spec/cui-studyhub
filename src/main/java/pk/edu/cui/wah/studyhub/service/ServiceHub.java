package pk.edu.cui.wah.studyhub.service;

import pk.edu.cui.wah.studyhub.persistence.Database;
import pk.edu.cui.wah.studyhub.util.Log;

/** Creates the database and all services once, so every screen can reach them. */
public class ServiceHub {
    public final Database db;
    public final ContentFilter filter = new ContentFilter();
    public final AccountService accounts;
    public final CatalogService catalog;
    public final EnrollmentService enrollments;
    public final MaterialService materials;
    public final ProgressService progress;
    public final BoardService board;
    public final MessagingService messaging;
    public final TeacherService teachers;

    public ServiceHub() {
        db = Database.load();
        accounts = new AccountService(db);
        catalog = new CatalogService(db);
        enrollments = new EnrollmentService(db, catalog);
        materials = new MaterialService(db, catalog, enrollments, filter);
        progress = new ProgressService(db, catalog, enrollments, filter);
        board = new BoardService(db, catalog, filter);
        messaging = new MessagingService(db, enrollments, filter);
        teachers = new TeacherService(db, catalog, enrollments, filter);
        // Seed demo accounts only on the very first run. A saved data file always wins, so a
        // student's real journal, completions, enrollments and messages are never overwritten.
        DemoData demo = new DemoData(this);
        if (!Database.hasSavedData() && db.users.isEmpty()) demo.create();
        demo.ensureSemesterTwoTeachers();     // one-time migration: adds only missing Semester 2 teachers
        catalog.reconcile();
        Log.info("SYSTEM", "Services ready.");
    }
}
