package pk.edu.cui.wah.studyhub.model;


import pk.edu.cui.wah.studyhub.domain.Semester;
import pk.edu.cui.wah.studyhub.domain.SemesterInfo;

/** A student. The id is the registration number, e.g. SP26-BCS-014. */
public class Student extends User {
    public Integer semesterOverride;      // null = work it out from the registration number
    public String overrideNote = "";

    public Student(String id, String name, String gmail, String password) {
        super(id, name, gmail, password);
    }

    public SemesterInfo semester() { return Semester.describe(id, semesterOverride); }

    public boolean isTeacher() { return false; }
    public boolean canAskQuestions() { return true; }
    public String badge() { return "Student, " + semester().label(); }

    /** Same semester or higher can help. Unverified students cannot. */
    public boolean canAnswer(int askerRank) {
        SemesterInfo info = semester();
        return info.isVerified() && info.rank >= askerRank;
    }
}
