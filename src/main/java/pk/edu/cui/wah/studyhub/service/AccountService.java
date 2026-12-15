package pk.edu.cui.wah.studyhub.service;

import pk.edu.cui.wah.studyhub.domain.Semester;
import pk.edu.cui.wah.studyhub.model.*;
import pk.edu.cui.wah.studyhub.persistence.Database;
import pk.edu.cui.wah.studyhub.util.Check;
import pk.edu.cui.wah.studyhub.util.Log;

/** Create account and login. */
public class AccountService {
    public static final String TEACHER_CODE = "CUI-WAH-TEACHER-2026";    // new teachers must type this
    private final Database db;

    public AccountService(Database db) { this.db = db; }

    /** Gmail is the only contact detail we accept. */
    public static String cleanGmail(String raw) {
        String g = raw == null ? "" : raw.trim().toLowerCase();
        Check.that(g.endsWith("@gmail.com") && g.length() >= 13 && g.indexOf(' ') < 0,
                "Enter a valid Gmail address (name@gmail.com). Only Gmail is used for contact.");
        return g;
    }

    public User login(String id, String password) {
        User u = db.findUser(id);
        Check.that(u != null && u.password.equals(password), "Wrong ID or password.");
        Log.info("AUTH", "Login: " + u.name + " (" + u.badge() + ")");
        return u;
    }

    public User register(boolean teacher, String name, String id, String gmail, String password, String confirm, String code) {
        String cleanName = Check.text("Name", name, 3, 40);
        String cleanId = id == null ? "" : id.trim().toUpperCase();
        String mail = cleanGmail(gmail);
        if (teacher) {
            Check.text("Teacher ID", cleanId, 3, 20);
            Check.that(cleanId.indexOf(' ') < 0, "Teacher ID cannot contain spaces.");
            Check.that(code != null && code.trim().equals(TEACHER_CODE), "Wrong teacher verification code.");
        } else {
            Check.that(Semester.isValidReg(cleanId), "Registration number must look like FA25-BCS-001.");
            Check.that(Semester.describe(cleanId, null).isVerified(), "That batch has not started yet. Check the number for typos.");
        }
        Check.that(password != null && password.length() >= 6, "Password must be at least 6 characters.");
        Check.that(password.equals(confirm), "Passwords do not match.");
        Check.that(db.findUser(cleanId) == null, "This ID is already registered.");
        for (User u : db.users) Check.that(!u.gmail.equals(mail), "This Gmail address is already used by another account.");

        User user = teacher ? new Teacher(cleanId, cleanName, mail, password) : new Student(cleanId, cleanName, mail, password);
        db.users.add(user);
        db.save();
        Log.info("AUTH", "Registered " + user.getClass().getSimpleName() + " " + cleanId);
        return user;
    }
}
