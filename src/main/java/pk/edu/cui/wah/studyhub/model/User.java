package pk.edu.cui.wah.studyhub.model;

import java.io.Serializable;

/**
 * Parent class of Student and Teacher. The subclasses answer the same questions
 * differently (polymorphism): can this user answer, delete, or ask?
 * The only contact detail we keep is a Gmail address.
 */
public abstract class User implements Serializable {
    public String id, name, gmail, password;

    public User(String id, String name, String gmail, String password) {
        this.id = id;
        this.name = name;
        this.gmail = gmail;
        this.password = password;
    }

    public abstract boolean isTeacher();

    /** May this user answer a question asked by someone of seniority askerRank? */
    public abstract boolean canAnswer(int askerRank);

    public abstract String badge();

    public boolean canAskQuestions() { return false; }

    public boolean canDelete(Post post) { return post.authorId.equalsIgnoreCase(id); }
}
