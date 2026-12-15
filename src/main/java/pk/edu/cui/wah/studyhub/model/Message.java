package pk.edu.cui.wah.studyhub.model;

import java.io.Serializable;

/** One chat message. status: 0 = sent (one tick), 1 = delivered (two ticks), 2 = read (blue ticks). */
public class Message implements Serializable {
    public static final int SENT = 0, DELIVERED = 1, READ = 2;

    public int id, conversationId, status = SENT;
    public String senderId, text;
    public long time;

    public Message(int id, int conversationId, String senderId, String text) {
        this.id = id;
        this.conversationId = conversationId;
        this.senderId = senderId;
        this.text = text;
        this.time = System.currentTimeMillis();
    }

    public String ticks() { return status == SENT ? "\u2713" : "\u2713\u2713"; }
}
