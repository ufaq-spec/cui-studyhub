package pk.edu.cui.wah.studyhub.model;


/** A teacher. The subject discussion board is student-only, so teachers have no board powers. */
public class Teacher extends User {
    public Teacher(String id, String name, String gmail, String password) {
        super(id, name, gmail, password);
    }

    public boolean isTeacher() { return true; }
    public boolean canAnswer(int askerRank) { return false; }
    public boolean canDelete(Post post) { return false; }
    public String badge() { return "Teacher"; }
}
