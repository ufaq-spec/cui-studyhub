package pk.edu.cui.wah.studyhub.model;

import java.io.Serializable;

/** One subject of the degree. Several teachers can teach it (see Assignment). */
public class Course implements Serializable {
    public static final String[] CATEGORIES = { "Computing Core", "Domain / Specialization / Elective",
            "Math, Science & Allied", "General Education", "Internship & Capstone" };

    public String code, name;
    public int creditHours, semester, category;      // category = index into CATEGORIES

    public Course(String code, String name, int creditHours, int semester, int category) {
        this.code = code;
        this.name = name;
        this.creditHours = creditHours;
        this.semester = semester;
        this.category = category;
    }

    public String categoryName() { return CATEGORIES[category]; }

    /**
     * Minimum self-study hours per week. Labs / 1-credit courses need at least 2 hours,
     * 4-credit courses need about 4 hours, and other courses need one hour per credit.
     */
    public double weeklySelfStudyHours() {
        if (creditHours <= 1) return 2.0;
        if (creditHours >= 4) return 4.0;
        return creditHours;
    }

    public String toString() { return code + " - " + name; }
}
