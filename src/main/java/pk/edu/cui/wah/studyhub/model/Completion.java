package pk.edu.cui.wah.studyhub.model;

import java.io.Serializable;

/** "Student S finished version V of material M on day D", plus how many spaced revisions are done. */
public class Completion implements Serializable {
    public static final int[] REVISION_DAYS = { 1, 3, 7, 14, 30 };    // days after finishing

    public String studentId;
    public int materialId, version, revisionsDone;
    public long day;

    public Completion(String studentId, int materialId, int version, long day) {
        this.studentId = studentId;
        this.materialId = materialId;
        this.version = version;
        this.day = day;
    }

    /** Day number when the next revision is due, or -1 if all revisions are done. */
    public long nextRevisionDay() {
        return revisionsDone >= REVISION_DAYS.length ? -1 : day + REVISION_DAYS[revisionsDone];
    }
}
