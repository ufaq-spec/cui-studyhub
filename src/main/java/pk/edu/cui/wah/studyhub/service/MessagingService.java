package pk.edu.cui.wah.studyhub.service;

import pk.edu.cui.wah.studyhub.model.*;
import pk.edu.cui.wah.studyhub.persistence.Database;
import pk.edu.cui.wah.studyhub.util.Check;
import pk.edu.cui.wah.studyhub.util.Log;

import java.util.ArrayList;
import java.util.Collections;

/** Direct messages between a student and a teacher, with sent / delivered / read ticks. */
public class MessagingService {
    private final Database db;
    private final EnrollmentService enrollments;
    private final ContentFilter filter;

    public MessagingService(Database db, EnrollmentService enrollments, ContentFilter filter) {
        this.db = db;
        this.enrollments = enrollments;
        this.filter = filter;
    }

    /** Newest chat first. */
    public ArrayList<Conversation> conversationsOf(String userId) {
        ArrayList<Conversation> list = new ArrayList<>();
        for (Conversation c : db.conversations) if (c.involves(userId)) list.add(c);
        Collections.reverse(list);
        return list;
    }

    public ArrayList<Message> messagesOf(int conversationId) {
        ArrayList<Message> list = new ArrayList<>();
        for (Message m : db.messages) if (m.conversationId == conversationId) list.add(m);
        return list;
    }

    public Message last(int conversationId) {
        Message best = null;
        for (Message m : db.messages) if (m.conversationId == conversationId) best = m;
        return best;
    }

    public int unread(String userId, int conversationId) {
        int n = 0;
        for (Message m : messagesOf(conversationId)) {
            if (!m.senderId.equalsIgnoreCase(userId) && m.status != Message.READ) n++;
        }
        return n;
    }

    public int totalUnread(String userId) {
        int n = 0;
        for (Conversation c : conversationsOf(userId)) n += unread(userId, c.id);
        return n;
    }

    /** A chat can only exist between a student and the instructor that student chose for the subject. */
    public Conversation open(User actor, String otherId, String courseCode) {
        User other = Check.found(db.findUser(otherId), "User not found.");
        Check.that(actor.isTeacher() != other.isTeacher(), "Messages are between one student and one teacher.");
        User student = actor.isTeacher() ? other : actor;
        User teacher = actor.isTeacher() ? actor : other;
        Enrollment e = enrollments.find(student.id, courseCode);
        Check.that(e != null && e.instructorId.equalsIgnoreCase(teacher.id), "You can only message the instructor a student chose for this subject.");
        if (actor instanceof Student)
            Check.that(enrollments.canMessage((Student) actor, courseCode), "This subject is not in your current semester.");
        for (Conversation c : db.conversations) {
            if (c.studentId.equalsIgnoreCase(student.id) && c.teacherId.equalsIgnoreCase(teacher.id) && c.courseCode.equals(courseCode)) return c;
        }
        Conversation c = new Conversation(db.nextId(), student.id, teacher.id, courseCode);
        db.conversations.add(c);
        db.save();
        Log.info("DM", "New chat: " + student.id + " <-> " + teacher.id + " about " + courseCode);
        return c;
    }

    /**
     * One-click class invitation: opens a private chat with every enrolled student who chose this
     * teacher for the subject. Returns the number of students in the class.
     */
    public int connectClass(User teacher, String courseCode) {
        Check.that(teacher.isTeacher(), "Only a teacher can invite a whole class.");
        int count = 0;
        for (Enrollment e : db.enrollments) {
            if (e.courseCode.equals(courseCode) && e.enrolled && e.instructorId.equalsIgnoreCase(teacher.id)) {
                open(teacher, e.studentId, courseCode);
                count++;
            }
        }
        Log.info("DM", teacher.id + " connected the whole class of " + courseCode + " (" + count + " students)");
        return count;
    }

    public Message send(User sender, Conversation c, String text) {
        Check.that(c.involves(sender.id), "You are not part of this conversation.");
        User learner = db.findUser(c.studentId);
        Check.that(!(learner instanceof Student) || enrollments.canMessage((Student) learner, c.courseCode),
                "This subject is not active this semester, so the chat is read-only.");
        String t = Check.text("Message", text, 1, 1000);
        filter.requireClean(t);
        Message m = new Message(db.nextId(), c.id, sender.id, t);
        db.messages.add(m);
        db.save();
        Log.info("DM", "#" + c.id + " " + sender.id + " sent a message [SENT]");
        return m;
    }

    /** When a user opens the app, messages sent to them become DELIVERED. */
    public void markDelivered(String userId) {
        for (Message m : db.messages) {
            Conversation c = null;
            for (Conversation x : db.conversations) if (x.id == m.conversationId) c = x;
            if (c != null && c.involves(userId) && !m.senderId.equalsIgnoreCase(userId) && m.status == Message.SENT) m.status = Message.DELIVERED;
        }
        db.save();
    }

    public void markRead(String userId, Conversation c) {
        for (Message m : messagesOf(c.id)) {
            if (!m.senderId.equalsIgnoreCase(userId)) m.status = Message.READ;
        }
        db.save();
    }
}
