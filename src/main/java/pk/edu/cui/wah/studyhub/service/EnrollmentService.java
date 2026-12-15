package pk.edu.cui.wah.studyhub.service;

import pk.edu.cui.wah.studyhub.model.*;
import pk.edu.cui.wah.studyhub.persistence.Database;
import pk.edu.cui.wah.studyhub.util.Check;
import pk.edu.cui.wah.studyhub.util.Log;

import java.util.ArrayList;

/** Save (star) or enroll in a course and choose the instructor. */
public class EnrollmentService {
    private final Database db;
    private final CatalogService catalog;

    public EnrollmentService(Database db, CatalogService catalog) {
        this.db = db;
        this.catalog = catalog;
    }

    public ArrayList<Enrollment> of(String studentId) {
        ArrayList<Enrollment> list = new ArrayList<>();
        for (Enrollment e : db.enrollments) if (e.studentId.equalsIgnoreCase(studentId)) list.add(e);
        return list;
    }

    /** Saved and enrolled courses of the student's active semester; older rows stay in the data as history. */
    public ArrayList<Enrollment> currentOf(Student s) {
        ArrayList<Enrollment> list = new ArrayList<>();
        for (Enrollment e : of(s.id)) {
            Course c = catalog.find(e.courseCode);
            if (c != null && c.semester == s.semester().courseSemester()) list.add(e);
        }
        return list;
    }

    /**
     * Enrolled earlier-semester courses the student is repeating after a teacher approved it.
     * Older rows that were never approved stay hidden as history, exactly like before.
     */
    public ArrayList<Enrollment> backlogOf(Student s) {
        ArrayList<Enrollment> list = new ArrayList<>();
        int mine = s.semester().courseSemester();
        for (Enrollment e : of(s.id)) {
            Course c = catalog.find(e.courseCode);
            if (e.enrolled && c != null && c.semester < mine && repeatApproved(s, e)) list.add(e);
        }
        return list;
    }

    /** True when a teacher already accepted a repeat request for this student and course. */
    private boolean repeatApproved(Student s, Enrollment e) {
        for (Invite i : db.invites) {
            if (i.status.equals("ACCEPTED") && TeacherService.isRepeat(i)
                    && i.rollNo.equalsIgnoreCase(s.id) && i.gmail.equalsIgnoreCase(s.gmail)
                    && i.courseCode.equalsIgnoreCase(e.courseCode)) return true;
        }
        return false;
    }

    /** True when this course is already in the student's approved backlog. */
    public boolean isRepeating(Student s, String courseCode) {
        for (Enrollment e : backlogOf(s)) if (e.courseCode.equalsIgnoreCase(courseCode)) return true;
        return false;
    }

    /** True when messaging is allowed: the course is in the current semester or an approved repeat. */
    public boolean canMessage(Student s, String courseCode) {
        for (Enrollment e : accessibleOf(s)) if (e.courseCode.equalsIgnoreCase(courseCode)) return true;
        return false;
    }

    /** Current-semester courses plus earlier-semester repeats, for screens that show every active course. */
    public ArrayList<Enrollment> accessibleOf(Student s) {
        ArrayList<Enrollment> list = new ArrayList<>(currentOf(s));
        for (Enrollment e : backlogOf(s)) if (!list.contains(e)) list.add(e);
        return list;
    }

    public Enrollment find(String studentId, String courseCode) {
        for (Enrollment e : db.enrollments) {
            if (e.studentId.equalsIgnoreCase(studentId) && e.courseCode.equals(courseCode)) return e;
        }
        return null;
    }

    /** Returns "" if the student may save/enroll in this course, otherwise the reason why not. */
    public String semesterProblem(Student s, Course c) { return semesterProblem(s, c, false); }

    /**
     * backlog = true is used only after a teacher approved a repeat: an earlier-semester course is
     * allowed, a future-semester course is still blocked. Unverified and graduated students stay blocked.
     */
    public String semesterProblem(Student s, Course c, boolean backlog) {
        if (!s.semester().isVerified()) {
            return "Your semester is unverified, so you cannot save or enroll in courses. Ask a teacher to set your semester.";
        }
        if (s.semester().rank == 9) {
            return "You have graduated, so you cannot save or enroll in new courses.";
        }
        int mine = s.semester().courseSemester();
        if (backlog) {
            if (c.semester > mine) return "You cannot save or enroll in a future semester course.";
        } else if (c.semester != mine) {
            return "You are currently in Semester " + mine + ", so you can only save or enroll in Semester " + mine + " courses.";
        }
        return "";
    }

    /** Returns "" when this earlier-semester course may be requested for a repeat. */
    public String repeatProblem(Student s, Course c) {
        if (!s.semester().isVerified()) {
            return "Your semester is unverified, so you cannot request a repeat. Ask a teacher to set your semester.";
        }
        if (s.semester().rank == 9) {
            return "You have graduated, so you cannot request a repeat.";
        }
        if (c.semester >= s.semester().courseSemester()) {
            return "Repeat is only for a course from an earlier semester.";
        }
        return "";
    }

    /** Saves or enrolls. instructorId may be "" (choose later). A saved course can be upgraded to enrolled, never downgraded. */
    public Enrollment put(Student s, String courseCode, String instructorId, boolean enrolled) {
        return put(s, courseCode, instructorId, enrolled, false);
    }

    /** Same as put(...), but backlog = true is used only for a teacher-approved repeat course. */
    public Enrollment put(Student s, String courseCode, String instructorId, boolean enrolled, boolean backlog) {
        Course c = Check.found(catalog.find(courseCode), "That course is not in the catalogue.");
        Check.that(instructorId.isEmpty() || catalog.teaches(instructorId, courseCode), "That teacher does not teach this course.");
        Check.that(semesterProblem(s, c, backlog).isEmpty(), semesterProblem(s, c, backlog));
        Enrollment e = find(s.id, courseCode);
        if (e == null) {
            e = new Enrollment(s.id, courseCode, c.name, instructorId, enrolled);
            db.enrollments.add(e);
        } else {
            if (!instructorId.isEmpty()) e.instructorId = instructorId;
            if (enrolled) e.enrolled = true;
        }
        db.save();
        Log.info("ENROLL", s.id + (e.enrolled ? " enrolled in " : " saved ") + courseCode + (e.hasInstructor() ? " with " + e.instructorId : ""));
        return e;
    }

    public void setInstructor(Student s, String courseCode, String instructorId) {
        Enrollment e = Check.found(find(s.id, courseCode), "Save the course first.");
        Check.that(catalog.teaches(instructorId, courseCode), "That teacher does not teach this course.");
        e.instructorId = instructorId;
        db.save();
        Log.info("ENROLL", s.id + " chose instructor " + instructorId + " for " + courseCode);
    }

    /** Removes the course from the list. Journal entries and ticks are kept as history. */
    public void remove(Student s, String courseCode) {
        db.enrollments.remove(Check.found(find(s.id, courseCode), "Course not found in your list."));
        db.save();
    }
}