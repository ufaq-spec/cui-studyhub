package pk.edu.cui.wah.studyhub.model;

import java.io.Serializable;

/** A direct-message chat between one student and one teacher about one subject. */
public class Conversation implements Serializable {
    public int id;
    public String studentId, teacherId, courseCode;

    public Conversation(int id, String studentId, String teacherId, String courseCode) {
        this.id = id;
        this.studentId = studentId;
        this.teacherId = teacherId;
        this.courseCode = courseCode;
    }

    public boolean involves(String userId) { return studentId.equalsIgnoreCase(userId) || teacherId.equalsIgnoreCase(userId); }

    public String otherParty(String userId) { return studentId.equalsIgnoreCase(userId) ? teacherId : studentId; }
}
