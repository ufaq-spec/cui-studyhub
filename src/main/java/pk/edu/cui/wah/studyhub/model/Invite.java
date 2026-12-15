package pk.edu.cui.wah.studyhub.model;

import java.io.Serializable;

/** A teacher invites a student (roll number AND Gmail) to a subject. */
public class Invite implements Serializable {
    public int id;
    public String teacherId, courseCode, classLabel, rollNo, gmail;
    public String status = "PENDING";      // PENDING, ACCEPTED, DECLINED or CANCELLED
    public long createdAt;

    public Invite(int id, String teacherId, String courseCode, String classLabel, String rollNo, String gmail) {
        this.id = id;
        this.teacherId = teacherId;
        this.courseCode = courseCode;
        this.classLabel = classLabel;
        this.rollNo = rollNo;
        this.gmail = gmail;
        this.createdAt = System.currentTimeMillis();
    }
}
