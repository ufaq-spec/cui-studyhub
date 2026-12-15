package pk.edu.cui.wah.studyhub.model;

import java.io.Serializable;

/** A message on a course board. parentId is 0 for a question, otherwise the id of the question it answers. */
public class Post implements Serializable {
    public int id, parentId;
    public String channel, authorId, text;
    public boolean question;
    public long time;

    public Post(int id, String channel, boolean question, int parentId, String authorId, String text) {
        this.id = id;
        this.channel = channel;
        this.question = question;
        this.parentId = parentId;
        this.authorId = authorId;
        this.text = text;
        this.time = System.currentTimeMillis();
    }

    public String tag() { return question ? "[QUESTION]" : "[ANSWER]"; }
}
