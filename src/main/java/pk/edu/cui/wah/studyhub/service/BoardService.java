package pk.edu.cui.wah.studyhub.service;

import pk.edu.cui.wah.studyhub.model.*;
import pk.edu.cui.wah.studyhub.persistence.Database;
import pk.edu.cui.wah.studyhub.util.Check;
import pk.edu.cui.wah.studyhub.util.Log;

import java.util.ArrayList;

/** Student-only peer discussion boards, one per course. Same-semester classmates and seniors can answer. */
public class BoardService {
    public static final String FYP_CHANNEL = "FYP";

    private final Database db;
    private final CatalogService catalog;
    private final ContentFilter filter;

    public BoardService(Database db, CatalogService catalog, ContentFilter filter) {
        this.db = db;
        this.catalog = catalog;
        this.filter = filter;
    }

    public ArrayList<Post> questions(String channel) {
        ArrayList<Post> list = new ArrayList<>();
        for (Post p : db.posts) if (p.channel.equals(channel) && p.parentId == 0) list.add(p);
        return list;
    }

    public ArrayList<Post> answersFor(int questionId) {
        ArrayList<Post> list = new ArrayList<>();
        for (Post p : db.posts) if (p.parentId == questionId) list.add(p);
        return list;
    }

    public int rankOf(String userId) {
        User u = db.findUser(userId);
        return u instanceof Student ? ((Student) u).semester().rank : 0;
    }

    /**
     * Peer rule: only students may answer. Reply permission depends only on the course semester:
     * the student must be in that semester or a higher one.
     */
    public boolean canAnswer(User user, Post question) {
        if (!(user instanceof Student)) return false;
        if (question.authorId.equalsIgnoreCase(user.id)) return false;
        Student student = (Student) user;
        Course course = catalog.find(question.channel);
        if (course == null) return true;                 // general FYP channel has no course semester
        return student.semester().rank >= course.semester;
    }

    public String authorLabel(String id) {
        User u = db.findUser(id);
        return u == null ? id : u.name + " (" + u.badge() + ")";
    }

    public Post ask(User user, String channel, String text) { return add(user, channel, true, 0, text); }

    public Post answer(User user, Post question, String text) { return add(user, question.channel, false, question.id, text); }

    private Post add(User user, String channel, boolean isQuestion, int parentId, String text) {
        String t = text == null ? "" : text.trim();
        Check.that(channel.equals(FYP_CHANNEL) || catalog.find(channel) != null, "Unknown channel (this course is archived).");
        int min = isQuestion ? 10 : 5;
        Check.that(t.length() >= min, "Message is too short (minimum " + min + " characters).");
        Check.that(t.length() <= 500, "Message is too long (maximum 500 characters).");
        filter.requireClean(t);
        if (isQuestion) {
            Check.that(user instanceof Student, "Only students can start a discussion on the peer board.");
            if (!channel.equals(FYP_CHANNEL)) {
                boolean enrolled = false;
                for (Enrollment e : db.enrollments) {
                    if (e.studentId.equalsIgnoreCase(user.id) && e.courseCode.equalsIgnoreCase(channel) && e.enrolled) {
                        enrolled = true;
                        break;
                    }
                }
                Check.that(enrolled, "You can only ask questions in a course you are enrolled in.");
            }
        } else {
            Check.that(user instanceof Student, "Only students can reply on the peer board.");
            Post q = null;
            for (Post p : db.posts) if (p.id == parentId) q = p;
            Check.that(q != null, "The question no longer exists.");
            Check.that(!q.authorId.equalsIgnoreCase(user.id), "You cannot answer your own question.");
            Check.that(canAnswer(user, q), "Only students of the course's semester or a higher semester can answer this question.");
        }
        Post p = new Post(db.nextId(), channel, isQuestion, parentId, user.id, t);
        db.posts.add(p);
        db.save();
        Log.info("BOARD", user.id + " posted " + p.tag() + " #" + p.id + " in " + channel);
        return p;
    }

    /** Deleting a question also deletes all its answers. Only the student who wrote a post can delete it. */
    public void delete(User user, Post post) {
        Check.that(user instanceof Student && post.authorId.equalsIgnoreCase(user.id), "Only the author can delete this post.");
        for (int i = db.posts.size() - 1; i >= 0; i--) {
            Post p = db.posts.get(i);
            if (p.id == post.id || p.parentId == post.id) db.posts.remove(i);
        }
        db.save();
        Log.info("BOARD", user.id + " deleted post #" + post.id);
    }
}
