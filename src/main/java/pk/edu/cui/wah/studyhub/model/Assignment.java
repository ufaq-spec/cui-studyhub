package pk.edu.cui.wah.studyhub.model;

import java.io.Serializable;

/** "Teacher T teaches course C to class L" (for example BCS-2A). */
public class Assignment implements Serializable {
    public String teacherId, courseCode, classLabel;

    public Assignment(String teacherId, String courseCode, String classLabel) {
        this.teacherId = teacherId;
        this.courseCode = courseCode;
        this.classLabel = classLabel;
    }
}
