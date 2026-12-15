package pk.edu.cui.wah.studyhub.service;

import pk.edu.cui.wah.studyhub.domain.Semester;
import pk.edu.cui.wah.studyhub.model.*;
import pk.edu.cui.wah.studyhub.persistence.Database;
import pk.edu.cui.wah.studyhub.util.Check;
import pk.edu.cui.wah.studyhub.util.Log;

import java.util.ArrayList;
import java.util.Collections;

/** Teacher portal: class roster, invitations (roll number + Gmail) and the semester override. */
public class TeacherService {
    private final Database db;
    private final CatalogService catalog;
    private final EnrollmentService enrollments;
    private final ContentFilter filter;

    public TeacherService(Database db, CatalogService catalog, EnrollmentService enrollments, ContentFilter filter) {
        this.db = db;
        this.catalog = catalog;
        this.enrollments = enrollments;
        this.filter = filter;
    }

    /** The students who chose this teacher for the course. */
    public ArrayList<Enrollment> roster(String teacherId, String courseCode) {
        ArrayList<Enrollment> list = new ArrayList<>();
        for (Enrollment e : db.enrollments) {
            if (e.courseCode.equals(courseCode) && e.instructorId.equalsIgnoreCase(teacherId)) list.add(e);
        }
        return list;
    }

    // ---------------------------------------------------------------- invitations

    public Invite invite(Teacher t, String courseCode, String classLabel, String rollNo, String gmail) {
        Check.that(catalog.teaches(t.id, courseCode), "You can only invite students to subjects you teach.");
        Check.that(catalog.classLabels(t.id, courseCode).contains(classLabel), "Choose one of your classes for this subject.");
        String roll = rollNo == null ? "" : rollNo.trim().toUpperCase();
        Check.that(Semester.isValidReg(roll), "Roll number must look like SP26-BCS-014.");
        String mail = AccountService.cleanGmail(gmail);
        User existing = db.findUser(roll);
        if (existing != null) {
            Check.that(existing instanceof Student && existing.gmail.equals(mail), "No student matches that roll number and Gmail address.");
            Enrollment e = enrollments.find(roll, courseCode);
            Check.that(e == null || !e.instructorId.equalsIgnoreCase(t.id), "That student is already in your class for this subject.");
        }
        for (Invite i : db.invites) {
            // An invitation that no longer fits the student's semester does not block a new one.
            boolean live = !(existing instanceof Student) || !isExpired(i, (Student) existing);
            Check.that(!(live && i.status.equals("PENDING") && i.teacherId.equalsIgnoreCase(t.id)
                            && i.courseCode.equals(courseCode) && i.rollNo.equals(roll)),
                    "An invitation for this student is already pending.");
        }
        Invite inv = new Invite(db.nextId(), t.id, courseCode, classLabel, roll, mail);
        db.invites.add(inv);
        db.save();
        Log.info("TEACHER", t.id + " invited " + roll + " <" + mail + "> to " + courseCode + " / " + classLabel);
        return inv;
    }

    /** Invitations for this student's current semester: BOTH roll number and Gmail must match. Repeat requests are not class invitations. */
    public ArrayList<Invite> pendingFor(Student s) {
        ArrayList<Invite> list = new ArrayList<>();
        for (Invite i : db.invites) {
            if (!isRepeat(i) && !isExpired(i, s) && i.status.equals("PENDING")
                    && i.rollNo.equalsIgnoreCase(s.id) && i.gmail.equals(s.gmail)) list.add(i);
        }
        return list;
    }

    /** Every class invitation ever sent to this student, newest first, so the page can show a history. */
    public ArrayList<Invite> invitationsFor(Student s) {
        ArrayList<Invite> list = new ArrayList<>();
        for (Invite i : db.invites) {
            if (!isRepeat(i) && i.rollNo.equalsIgnoreCase(s.id) && i.gmail.equals(s.gmail)) list.add(i);
        }
        Collections.reverse(list);
        return list;
    }

    /** Repeat requests reuse Invite; an empty class label marks one (real class labels are never empty). */
    public static boolean isRepeat(Invite i) { return i.classLabel == null || i.classLabel.isEmpty(); }

    /** Semester written into a class label ("BCS-3A" -> 3); 0 when there is none. Used only when the course is archived. */
    public static int semesterOfClass(String classLabel) {
        int n = 0;
        boolean seen = false;
        for (char c : (classLabel == null ? "" : classLabel).toCharArray()) {
            if (Character.isDigit(c)) { n = n * 10 + (c - '0'); seen = true; }
            else if (seen) break;
        }
        return n;
    }

    /** Semester an invitation belongs to: the course's semester (the same rule enrollment uses), with the class label as a fallback for an archived course. */
    public int semesterOf(Invite i) {
        Course c = catalog.find(i.courseCode);
        return c != null ? c.semester : semesterOfClass(i.classLabel);
    }

    /** An invitation stops fitting when the student's verified semester is not the course's semester. */
    public boolean isExpired(Invite i, Student s) {
        int sem = semesterOf(i), rank = s.semester().rank;
        return !isRepeat(i) && sem > 0 && rank >= 1 && rank <= 8 && sem != rank;
    }

    public ArrayList<Invite> sentBy(String teacherId) {
        ArrayList<Invite> list = new ArrayList<>();
        for (Invite i : db.invites) if (i.teacherId.equalsIgnoreCase(teacherId)) list.add(i);
        Collections.reverse(list);
        return list;
    }

    public void respond(Student s, Invite inv, boolean accept) {
        Check.that(inv.rollNo.equalsIgnoreCase(s.id) && inv.gmail.equals(s.gmail), "This invitation is not available any more.");
        Check.that(inv.status.equals("PENDING"), "This invitation is not available any more.");
        Check.that(!isExpired(inv, s), "This invitation is for Semester " + semesterOf(inv)
                + ", but you are now in " + s.semester().label() + ".");
        Check.that(pendingFor(s).contains(inv), "This invitation is not available any more.");
        if (accept) {
            Check.that(catalog.teaches(inv.teacherId, inv.courseCode), "The teacher no longer teaches this subject.");
            enrollments.put(s, inv.courseCode, inv.teacherId, true);
        }
        inv.status = accept ? "ACCEPTED" : "DECLINED";
        db.save();
        Log.info("TEACHER", s.id + (accept ? " accepted" : " declined") + " invitation #" + inv.id);
    }

    public void cancel(Teacher t, Invite inv) {
        Check.that(inv.teacherId.equalsIgnoreCase(t.id) && inv.status.equals("PENDING"), "Only your own pending invitations can be cancelled.");
        Check.that(!isRepeat(inv), "Repeat requests are answered in the Repeat requests list.");
        inv.status = "CANCELLED";
        db.save();
    }

    // ---------------------------------------------------------------- repeat course requests (teacher approval)

    /** Pending repeat requests sent to this teacher, newest first. */
    public ArrayList<Invite> repeatRequestsFor(String teacherId) {
        ArrayList<Invite> list = new ArrayList<>();
        for (Invite i : db.invites) {
            if (i.status.equals("PENDING") && i.teacherId.equalsIgnoreCase(teacherId) && isRepeat(i)) list.add(i);
        }
        Collections.reverse(list);
        return list;
    }

    /** The pending repeat request for this student and course, or null. */
    public Invite repeatFor(Student s, String courseCode) {
        for (Invite i : db.invites) {
            if (i.status.equals("PENDING") && isRepeat(i) && i.rollNo.equalsIgnoreCase(s.id)
                    && i.gmail.equalsIgnoreCase(s.gmail) && i.courseCode.equalsIgnoreCase(courseCode)) return i;
        }
        return null;
    }

    /** The newest repeat request (any status) for this student and course, or null. */
    public Invite lastRepeatFor(Student s, String courseCode) {
        Invite best = null;
        for (Invite i : db.invites) {
            if (isRepeat(i) && i.rollNo.equalsIgnoreCase(s.id) && i.gmail.equalsIgnoreCase(s.gmail)
                    && i.courseCode.equalsIgnoreCase(courseCode) && (best == null || i.createdAt >= best.createdAt)) best = i;
        }
        return best;
    }

    /** Student asks the chosen teacher for permission to repeat an earlier-semester course. */
    public Invite requestRepeat(Student s, Teacher t, String courseCode) {
        Course c = Check.found(catalog.find(courseCode), "That course is not in the catalogue.");
        Check.that(catalog.teaches(t.id, courseCode), "That teacher does not teach this course.");
        String problem = enrollments.repeatProblem(s, c);
        Check.that(problem.isEmpty(), problem);
        Check.that(!enrollments.isRepeating(s, courseCode), "You are already repeating this course.");
        Check.that(repeatFor(s, courseCode) == null, "A repeat request for this course is already pending.");
        Invite inv = new Invite(db.nextId(), t.id, courseCode, "", s.id, s.gmail);
        db.invites.add(inv);
        db.save();
        Log.info("TEACHER", s.id + " requested a repeat of " + courseCode + " from " + t.id);
        return inv;
    }

    /** The chosen teacher approves or rejects a repeat request. Approval enrolls the student as a repeat. */
    public void respondRepeat(Teacher t, Invite inv, boolean accept) {
        Check.that(inv.teacherId.equalsIgnoreCase(t.id), "Only the chosen teacher can answer this request.");
        Check.that(inv.status.equals("PENDING") && isRepeat(inv), "This request is not available any more.");
        if (accept) {
            User u = db.findUser(inv.rollNo);
            Check.that(u instanceof Student, "That student account no longer exists.");
            Student s = (Student) u;
            Check.that(s.gmail.equalsIgnoreCase(inv.gmail), "The student's Gmail no longer matches this request.");
            Course c = Check.found(catalog.find(inv.courseCode), "That course is no longer in the catalogue.");
            Check.that(catalog.teaches(t.id, inv.courseCode), "You no longer teach this subject.");
            String problem = enrollments.repeatProblem(s, c);
            Check.that(problem.isEmpty(), problem);
            enrollments.put(s, inv.courseCode, t.id, true, true);
        }
        inv.status = accept ? "ACCEPTED" : "DECLINED";
        db.save();
        Log.info("TEACHER", t.id + (accept ? " approved" : " rejected") + " repeat request #" + inv.id + " for " + inv.rollNo);
    }

    // ---------------------------------------------------------------- semester override

    public ArrayList<Student> students() {
        ArrayList<Student> list = new ArrayList<>();
        for (User u : db.users) if (u instanceof Student) list.add((Student) u);
        return list;
    }

    /**
     * A teacher may change the semester only of a student who is in one of their classes.
     * Unverified students are the exception: their semester cannot be calculated and only a
     * teacher can fix it, so any teacher may correct them (otherwise they would be stuck).
     */
    public boolean canOverride(Teacher t, Student s) {
        if (!s.semester().isVerified()) return true;
        for (Enrollment e : db.enrollments) {
            if (e.studentId.equalsIgnoreCase(s.id) && e.instructorId.equalsIgnoreCase(t.id)) return true;
        }
        return false;
    }

    /** Fixes a wrong semester (freeze, repeat, transfer). 1 to 8, or 9 for graduate. */
    public void overrideSemester(Teacher t, Student s, int semester, String reason) {
        Check.that(semester >= 1 && semester <= 9, "Semester must be 1 to 8 (or 9 for graduate).");
        String r = Check.text("Reason", reason, 5, 120);
        filter.requireClean(r);
        Check.that(canOverride(t, s), "This student is not in any of your classes.");
        s.semesterOverride = semester;
        s.overrideNote = r;
        writeAudit(t, "SEMESTER_OVERRIDE", s.id + " -> " + semester, r);
    }

    public void clearOverride(Teacher t, Student s) {
        Check.that(canOverride(t, s), "This student is not in any of your classes.");
        Check.that(s.semesterOverride != null, "This student has no override.");
        s.semesterOverride = null;
        s.overrideNote = "";
        writeAudit(t, "SEMESTER_OVERRIDE_CLEARED", s.id, "Back to the calculated semester");
    }

    private void writeAudit(Teacher t, String action, String target, String reason) {
        db.audit.add(new AuditEntry(t.id, action, target, reason));
        db.save();
        Log.warn("TEACHER", "AUDIT: " + t.id + " " + action + " " + target + " - " + reason);
    }

    /** Newest first. */
    public ArrayList<AuditEntry> auditLog() {
        ArrayList<AuditEntry> list = new ArrayList<>(db.audit);
        Collections.reverse(list);
        return list;
    }
}
