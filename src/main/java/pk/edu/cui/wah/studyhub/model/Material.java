package pk.edu.cui.wah.studyhub.model;

import java.io.Serializable;

import java.util.ArrayList;

/**
 * A study file or folder shared by ONE teacher (the owner). It has a folder name, a version number
 * (every re-upload makes version + 1) and a history of versions.
 */
public class Material implements Serializable {
    public static final String[] TYPES = { "Slides", "Notes", "Document", "Video", "Drive folder", "Other" };

    public int id, version = 1;
    public String courseCode, ownerId, folder, title, description, type, location;
    public String linkStatus = "Not checked";
    public boolean spacedRevision;
    public ArrayList<String> history = new ArrayList<>();     // one line per version

    public Material(int id, String courseCode, String ownerId, String folder, String title, String description,
                    String type, String location, boolean spacedRevision) {
        this.id = id;
        this.courseCode = courseCode;
        this.ownerId = ownerId;
        this.folder = folder;
        this.title = title;
        this.description = description;
        this.type = type;
        this.location = location;
        this.spacedRevision = spacedRevision;
    }
}
