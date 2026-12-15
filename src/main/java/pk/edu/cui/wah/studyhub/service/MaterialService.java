package pk.edu.cui.wah.studyhub.service;

import pk.edu.cui.wah.studyhub.model.*;
import pk.edu.cui.wah.studyhub.persistence.Database;
import pk.edu.cui.wah.studyhub.util.Check;
import pk.edu.cui.wah.studyhub.util.Fmt;
import pk.edu.cui.wah.studyhub.util.Log;

import java.io.File;
import java.util.ArrayList;

/** Study materials. Each one belongs to the teacher who added it and has a version history. */
public class MaterialService {
    private final Database db;
    private final CatalogService catalog;
    private final EnrollmentService enrollments;
    private final ContentFilter filter;

    public MaterialService(Database db, CatalogService catalog, EnrollmentService enrollments, ContentFilter filter) {
        this.db = db;
        this.catalog = catalog;
        this.enrollments = enrollments;
        this.filter = filter;
    }

    /** A student only sees the materials of the instructor they chose for that course. */
    public ArrayList<Material> forStudent(Student s, String courseCode) {
        ArrayList<Material> list = new ArrayList<>();
        Enrollment e = enrollments.find(s.id, courseCode);
        if (e == null || !e.hasInstructor()) return list;
        for (Material m : db.materials) {
            if (m.courseCode.equals(courseCode) && m.ownerId.equalsIgnoreCase(e.instructorId)) list.add(m);
        }
        return list;
    }

    public ArrayList<Material> forCourse(String courseCode) {
        ArrayList<Material> list = new ArrayList<>();
        for (Material m : db.materials) if (m.courseCode.equals(courseCode)) list.add(m);
        return list;
    }

    /** A material location is a web link (http/https) or the path of a file that exists on this computer. */
    private String checkLocation(String raw) {
        String loc = Check.text("Link or file path", raw, 1, 300);
        String lower = loc.toLowerCase();
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            Check.that(loc.indexOf(' ') < 0 && loc.length() > 10, "That link is not a valid web address.");
        } else {
            Check.that(new File(loc).exists(), "Use an https:// link, or the full path of a file that exists on this computer.");
        }
        return loc;
    }

    public Material add(Teacher t, String courseCode, String folder, String title, String description,
                        String type, String location, boolean spacedRevision) {
        Check.found(catalog.find(courseCode), "Please choose a course.");
        Check.that(catalog.teaches(t.id, courseCode), "You can only add materials to subjects you teach. Add the subject in My Subjects first.");
        String f = folder == null || folder.trim().isEmpty() ? "General" : Check.text("Folder", folder, 1, 40);
        String ti = Check.text("Title", title, 3, 80);
        String de = description == null ? "" : description.trim();
        Check.that(de.length() <= 300, "Description must be at most 300 characters.");
        filter.requireClean(f);
        filter.requireClean(ti);
        filter.requireClean(de);
        String loc = checkLocation(location);
        for (Material m : db.materials) {
            Check.that(!(m.ownerId.equalsIgnoreCase(t.id) && m.courseCode.equals(courseCode) && m.location.equals(loc)),
                    "You already added this link for this course.");
        }
        Material m = new Material(db.nextId(), courseCode, t.id, f, ti, de, type, loc, spacedRevision);
        m.history.add("v1  " + Fmt.dateTime(System.currentTimeMillis()) + "  " + t.id + "  -  First version");
        db.materials.add(m);
        db.save();
        Log.info("MATERIAL", t.id + " added '" + ti + "' (v1) to " + courseCode + " / " + f);
        return m;
    }

    /** The owner uploads a new version: same material, new link, version + 1. Students' old ticks become stale. */
    public void publishNewVersion(Teacher t, Material m, String newLocation, String note) {
        Check.that(m.ownerId.equalsIgnoreCase(t.id), "Only the owner can publish a new version.");
        String loc = checkLocation(newLocation);
        String n = Check.text("Version note", note, 3, 120);
        filter.requireClean(n);
        m.location = loc;
        m.version++;
        m.linkStatus = "Not checked";
        m.history.add("v" + m.version + "  " + Fmt.dateTime(System.currentTimeMillis()) + "  " + t.id + "  -  " + n);
        db.save();
        Log.info("MATERIAL", t.id + " published v" + m.version + " of '" + m.title + "'");
    }

    public void setSpacedRevision(Teacher t, Material m, boolean on) {
        Check.that(m.ownerId.equalsIgnoreCase(t.id), "Only the owner can change revision reminders.");
        m.spacedRevision = on;
        db.save();
    }

    /**
     * The owner can delete freely. Any other teacher may remove a wrong material too,
     * but must give a reason, and it is written to the audit log.
     */
    public void remove(User actor, Material m, String reason) {
        Check.that(actor.isTeacher(), "Only teachers can remove materials.");
        if (!m.ownerId.equalsIgnoreCase(actor.id)) {
            String r = Check.text("Reason", reason, 5, 200);
            filter.requireClean(r);
            db.audit.add(new AuditEntry(actor.id, "REMOVE_MATERIAL", "#" + m.id + " " + m.title + " (owner " + m.ownerId + ")", r));
            Log.warn("MATERIAL", "AUDIT: " + actor.id + " removed material #" + m.id + " owned by " + m.ownerId + " - " + r);
        }
        db.materials.remove(m);
        for (int i = db.completions.size() - 1; i >= 0; i--) {
            if (db.completions.get(i).materialId == m.id) db.completions.remove(i);
        }
        db.save();
    }

    /** Checks that a local file still exists. (A web link cannot be checked without internet code.) */
    public void check(Material m) {
        String lower = m.location.toLowerCase();
        if (lower.startsWith("http")) m.linkStatus = "Web link";
        else m.linkStatus = new File(m.location).exists() ? "File found" : "File missing";
        db.save();
        Log.info("MATERIAL", "Checked #" + m.id + ": " + m.linkStatus);
    }
}
