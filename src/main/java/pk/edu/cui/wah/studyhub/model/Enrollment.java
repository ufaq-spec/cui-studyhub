package pk.edu.cui.wah.studyhub.model;

import java.io.Serializable;

/** A saved or enrolled course of one student. courseName is a copy, so old records still read well if the course is renamed or removed. */
public class Enrollment implements Serializable {
    public String studentId, courseCode, courseName, instructorId;   // instructorId "" = not chosen yet
    public boolean enrolled;                                          // false = only saved (starred)

    public Enrollment(String studentId, String courseCode, String courseName, String instructorId, boolean enrolled) {
        this.studentId = studentId;
        this.courseCode = courseCode;
        this.courseName = courseName;
        this.instructorId = instructorId;
        this.enrolled = enrolled;
    }

    public boolean hasInstructor() { return !instructorId.isEmpty(); }
}
