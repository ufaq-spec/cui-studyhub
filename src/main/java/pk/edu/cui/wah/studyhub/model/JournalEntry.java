package pk.edu.cui.wah.studyhub.model;

import java.io.Serializable;

/** One study session with an optional note. */
public class JournalEntry implements Serializable {
    public int id, materialId;            // materialId 0 = not about one file
    public String studentId, courseCode, courseName, note;
    public long day, seconds, createdAt;

    public JournalEntry(int id, String studentId, String courseCode, String courseName, int materialId,
                        long day, long seconds, String note) {
        this.id = id;
        this.studentId = studentId;
        this.courseCode = courseCode;
        this.courseName = courseName;
        this.materialId = materialId;
        this.day = day;
        this.seconds = seconds;
        this.note = note;
        this.createdAt = System.currentTimeMillis();
    }
}
