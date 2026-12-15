package pk.edu.cui.wah.studyhub.model;

import java.io.Serializable;

/** A record of who changed or removed something, and why. */
public class AuditEntry implements Serializable {
    public long time = System.currentTimeMillis();
    public String actorId, action, target, reason;

    public AuditEntry(String actorId, String action, String target, String reason) {
        this.actorId = actorId;
        this.action = action;
        this.target = target;
        this.reason = reason;
    }
}
