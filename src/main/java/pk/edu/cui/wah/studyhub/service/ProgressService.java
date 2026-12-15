package pk.edu.cui.wah.studyhub.service;

import pk.edu.cui.wah.studyhub.domain.Semester;
import pk.edu.cui.wah.studyhub.model.*;
import pk.edu.cui.wah.studyhub.persistence.Database;
import pk.edu.cui.wah.studyhub.util.Check;
import pk.edu.cui.wah.studyhub.util.Log;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;

/** Ticking off files, spaced revision, and the study journal. */
public class ProgressService {

    /** "5 of 9 done". */
    public static class Progress {
        public int done, total;
        public Progress(int done, int total) { this.done = done; this.total = total; }
        public double fraction() { return total == 0 ? 0 : (double) done / total; }
        public int percent() { return (int) Math.round(fraction() * 100); }
    }

    /** A revision that is due today or late. */
    public static class Reminder {
        public Material material;
        public long dueDay;
        public Reminder(Material material, long dueDay) { this.material = material; this.dueDay = dueDay; }
    }

    private final Database db;
    private final CatalogService catalog;
    private final EnrollmentService enrollments;
    private final ContentFilter filter;

    public ProgressService(Database db, CatalogService catalog, EnrollmentService enrollments, ContentFilter filter) {
        this.db = db;
        this.catalog = catalog;
        this.enrollments = enrollments;
        this.filter = filter;
    }

    private Completion record(String studentId, int materialId) {
        for (Completion c : db.completions) {
            if (c.studentId.equalsIgnoreCase(studentId) && c.materialId == materialId) return c;
        }
        return null;
    }

    /** Done means ticked for the CURRENT version. A tick for an older version is stale. */
    public boolean isDone(String studentId, Material m) {
        Completion c = record(studentId, m.id);
        return c != null && c.version == m.version;
    }

    public boolean isStale(String studentId, Material m) {
        Completion c = record(studentId, m.id);
        return c != null && c.version < m.version;
    }

    public void setDone(Student s, Material m, boolean done) {
        Enrollment e = Check.found(enrollments.find(s.id, m.courseCode), "Save this course first.");
        Check.that(e.instructorId.equalsIgnoreCase(m.ownerId), "This material belongs to a different instructor.");
        Completion old = record(s.id, m.id);
        if (old != null) db.completions.remove(old);
        if (done) db.completions.add(new Completion(s.id, m.id, m.version, Semester.today().toEpochDay()));
        db.save();
        Log.info("PROGRESS", s.id + (done ? " completed '" : " un-ticked '") + m.title + "' v" + m.version);
    }

    /** How many of these materials the student has finished. */
    public Progress courseProgress(String studentId, ArrayList<Material> materials) {
        int done = 0;
        for (Material m : materials) if (isDone(studentId, m)) done++;
        return new Progress(done, materials.size());
    }

    // ---------------------------------------------------------------- spaced revision (optional, set by the teacher)

    public ArrayList<Reminder> remindersFor(String studentId) {
        long today = Semester.today().toEpochDay();
        ArrayList<Reminder> list = new ArrayList<>();
        for (Completion c : db.completions) {
            Material m = db.findMaterial(c.materialId);
            if (!c.studentId.equalsIgnoreCase(studentId) || m == null || !m.spacedRevision || c.version != m.version) continue;
            long due = c.nextRevisionDay();
            if (due >= 0 && due <= today) list.add(new Reminder(m, due));
        }
        return list;
    }

    public void markRevised(Student s, Material m) {
        Completion c = Check.found(record(s.id, m.id), "Complete the material first.");
        long due = c.nextRevisionDay();
        Check.that(due >= 0 && due <= Semester.today().toEpochDay(), "No revision is due for this material yet.");
        c.revisionsDone++;
        db.save();
    }

    // ---------------------------------------------------------------- journal

    public JournalEntry addEntry(Student s, String courseCode, int materialId, long seconds, String note) {
        Course c = Check.found(catalog.find(courseCode), "This course is archived; new study time cannot be logged for it.");
        Check.found(enrollments.find(s.id, courseCode), "Save or enroll in the course first.");
        Check.that(seconds >= 60 && seconds <= 12 * 3600, "A study session must be between 1 minute and 12 hours.");
        String n = note == null ? "" : note.trim();
        Check.that(n.length() <= 300, "Journal note must be at most 300 characters.");
        filter.requireClean(n);
        JournalEntry j = new JournalEntry(db.nextId(), s.id, courseCode, c.name, materialId, Semester.today().toEpochDay(), seconds, n);
        db.journal.add(j);
        db.save();
        Log.info("PROGRESS", s.id + " logged " + seconds / 60 + " min for " + courseCode);
        return j;
    }

    /**
     * Finishes a material-linked timer session: saves the exact time in the journal and ticks the
     * material as completed for the current version. Weekly progress is read from these entries.
     */
    public JournalEntry completeStudySession(Student s, String courseCode, Material m, long seconds, String note) {
        int materialId = m == null ? 0 : m.id;
        JournalEntry entry = addEntry(s, courseCode, materialId, seconds, note);
        if (m != null) setDone(s, m, true);
        return entry;
    }

    public void deleteEntry(Student s, JournalEntry j) {
        Check.that(j.studentId.equalsIgnoreCase(s.id), "You can delete only your own journal entries.");
        db.journal.remove(j);
        db.save();
    }

    /** The student's entries, newest first. */
    public ArrayList<JournalEntry> entriesOf(String studentId) {
        ArrayList<JournalEntry> list = new ArrayList<>();
        for (JournalEntry j : db.journal) if (j.studentId.equalsIgnoreCase(studentId)) list.add(j);
        Collections.reverse(list);
        return list;
    }

    /** Seconds studied for this course since Monday. */
    public long weeklySeconds(String studentId, String courseCode) {
        LocalDate today = Semester.today();
        long monday = today.toEpochDay() - (today.getDayOfWeek().getValue() - 1);
        long total = 0;
        for (JournalEntry j : db.journal) {
            if (j.studentId.equalsIgnoreCase(studentId) && j.courseCode.equals(courseCode) && j.day >= monday) total += j.seconds;
        }
        return total;
    }
}
