package pk.edu.cui.wah.studyhub.persistence;

import pk.edu.cui.wah.studyhub.model.*;
import pk.edu.cui.wah.studyhub.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.ArrayList;

/**
 * All the data of the app in plain lists. The whole object is saved to ONE file (data/studyhub.dat)
 * using Java serialization, so there is no file-format code to write.
 */
public class Database implements Serializable {
    public ArrayList<User> users = new ArrayList<>();
    public ArrayList<Assignment> assignments = new ArrayList<>();
    public ArrayList<Enrollment> enrollments = new ArrayList<>();
    public ArrayList<Material> materials = new ArrayList<>();
    public ArrayList<Completion> completions = new ArrayList<>();
    public ArrayList<JournalEntry> journal = new ArrayList<>();
    public ArrayList<Post> posts = new ArrayList<>();
    public ArrayList<Invite> invites = new ArrayList<>();
    public ArrayList<Conversation> conversations = new ArrayList<>();
    public ArrayList<Message> messages = new ArrayList<>();
    public ArrayList<AuditEntry> audit = new ArrayList<>();
    private int lastId = 0;                        // ids only go up, so an old id is never used twice

    private static final String FILE = "data/studyhub.dat";
    public static String file = FILE;              // tests can change this

    public int nextId() { return ++lastId; }

    /** True when a saved data file already exists, so demo data must not be created again. */
    public static boolean hasSavedData() { return new File(file).exists(); }

    public static Database load() {
        File f = new File(file);
        if (!f.exists()) return new Database();
        FileInputStream fin = null;
        ObjectInputStream in = null;
        try {
            fin = new FileInputStream(f);
            in = new ObjectInputStream(fin);
            Database db = (Database) in.readObject();
            in.close();
            Log.info("STORAGE", "Loaded " + db.users.size() + " users from " + f.getAbsolutePath());
            return db;
        } catch (Exception e) {
            // Close the file first; Windows will not rename a file that is still open.
            try { if (in != null) in.close(); } catch (Exception ignored) { }
            try { if (fin != null) fin.close(); } catch (Exception ignored) { }
            // Keep a copy of unreadable data instead of silently overwriting a student's real records.
            File backup = new File(file + ".backup-" + System.currentTimeMillis());
            if (f.renameTo(backup)) {
                Log.warn("STORAGE", "Could not read " + file + " (" + e + "). Moved it to " + backup.getName() + ".");
                return new Database();
            }
            Log.warn("STORAGE", "Could not read or back up " + file + " (" + e + "). The file will not be overwritten.");
            throw new pk.edu.cui.wah.studyhub.util.StudyHubException(
                    "Saved data could not be read, and could not be backed up. To protect it, the app will not overwrite the file.");
        }
    }

    public void save() {
        try {
            File f = new File(file);
            if (f.getParentFile() != null) f.getParentFile().mkdirs();
            ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(f));
            out.writeObject(this);
            out.close();
        } catch (Exception e) {
            throw new pk.edu.cui.wah.studyhub.util.StudyHubException("Could not save your data: " + e.getMessage());
        }
    }

    public User findUser(String id) {
        if (id == null) return null;
        for (User u : users) if (u.id.equalsIgnoreCase(id.trim())) return u;
        return null;
    }

    public Material findMaterial(int id) {
        for (Material m : materials) if (m.id == id) return m;
        return null;
    }
}
