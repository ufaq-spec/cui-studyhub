package pk.edu.cui.wah.studyhub.service;

import pk.edu.cui.wah.studyhub.model.*;
import pk.edu.cui.wah.studyhub.persistence.Database;
import pk.edu.cui.wah.studyhub.util.Check;
import pk.edu.cui.wah.studyhub.util.Log;

import java.util.ArrayList;

/** The course list and who teaches what. */
public class CatalogService {
    private final CourseCatalog catalog = new CourseCatalog();
    private final Database db;

    public CatalogService(Database db) { this.db = db; }

    public ArrayList<Course> courses() { return catalog.courses; }

    public Course find(String code) {
        for (Course c : catalog.courses) if (c.code.equalsIgnoreCase(code)) return c;
        return null;
    }

    public boolean isArchived(String code) { return find(code) == null; }

    /** Current name of the course, or the saved name marked "(archived)" if the course was removed. */
    public String displayName(String code, String savedName) {
        Course c = find(code);
        if (c != null) return c.name;
        return (savedName.isEmpty() ? code : savedName) + " (archived)";
    }

    /** Weekly self-study target based on the course's credit hours (see Course). */
    public double weeklyTargetHours(Course c) { return c.weeklySelfStudyHours(); }

    /** Suggested minutes per day when studying 6 days a week. */
    public int dailyMinutes(Course c) { return (int) Math.round(weeklyTargetHours(c) * 60 / 6.0); }

    // ---------------------------------------------------------------- who teaches what

    public ArrayList<Teacher> instructorsFor(String courseCode) {
        ArrayList<Teacher> list = new ArrayList<>();
        for (Assignment a : db.assignments) {
            User u = db.findUser(a.teacherId);
            if (a.courseCode.equals(courseCode) && u instanceof Teacher && !list.contains(u)) list.add((Teacher) u);
        }
        return list;
    }

    public ArrayList<Assignment> assignmentsOf(String teacherId) {
        ArrayList<Assignment> list = new ArrayList<>();
        for (Assignment a : db.assignments) if (a.teacherId.equalsIgnoreCase(teacherId)) list.add(a);
        return list;
    }

    public ArrayList<String> classLabels(String teacherId, String courseCode) {
        ArrayList<String> list = new ArrayList<>();
        for (Assignment a : assignmentsOf(teacherId)) if (a.courseCode.equals(courseCode)) list.add(a.classLabel);
        return list;
    }

    public boolean teaches(String teacherId, String courseCode) { return !classLabels(teacherId, courseCode).isEmpty(); }

    public void assign(Teacher t, String courseCode, String classLabel) {
        Check.found(find(courseCode), "Please choose a course.");
        String label = Check.text("Class", classLabel, 2, 20).toUpperCase();
        Check.that(!classLabels(t.id, courseCode).contains(label), "You already teach this course to that class.");
        db.assignments.add(new Assignment(t.id, courseCode, label));
        db.save();
        Log.info("TEACHER", t.name + " now teaches " + courseCode + " to " + label);
    }

    public void unassign(Teacher t, Assignment a) {
        Check.that(a.teacherId.equalsIgnoreCase(t.id), "You can only change your own subjects.");
        db.assignments.remove(a);
        db.save();
        Log.info("TEACHER", t.name + " stopped teaching " + a.courseCode + " / " + a.classLabel);
    }

    /**
     * Study logs belong to students but courses are shared. If a course was renamed we refresh the saved name;
     * if it was removed we keep the history and show it as "(archived)".
     */
    public void reconcile() {
        int archived = 0;
        for (Enrollment e : db.enrollments) {
            Course c = find(e.courseCode);
            if (c == null) archived++; else e.courseName = c.name;
        }
        for (JournalEntry j : db.journal) {
            Course c = find(j.courseCode);
            if (c != null) j.courseName = c.name;
        }
        db.save();
        Log.info("CATALOG", catalog.courses.size() + " courses loaded, " + archived + " archived enrollments kept");
    }
}
