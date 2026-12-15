package pk.edu.cui.wah.studyhub.service;

import pk.edu.cui.wah.studyhub.model.*;
import pk.edu.cui.wah.studyhub.persistence.Database;
import pk.edu.cui.wah.studyhub.util.Log;

/** Sample teachers, students and materials, created the first time the app runs. Password for all: Demo@1234 */
class DemoData {
    private final ServiceHub hub;

    DemoData(ServiceHub hub) { this.hub = hub; }

    void create() {
        if (Database.hasSavedData()) return;      // real saved data already exists: never overwrite it
        Log.warn("SYSTEM", "First run: creating demo accounts. Password for all of them: Demo@1234");
        Teacher nadir = teacher("NADIR.SHAH", "Dr. Nadir Shah");
        Teacher ayesha = teacher("AYESHA.KHAN", "Ayesha Khan");
        Teacher usman = teacher("USMAN.TARIQ", "Usman Tariq");
        Teacher sara = teacher("SARA.MALIK", "Sara Malik");
        student("SP26-BCS-014", "Hassan Ahmed");
        student("FA24-BCS-007", "Maryam Iqbal");
        student("FA26-BCS-003", "Zainab Noor");

        hub.catalog.assign(nadir, "CSC275", "BCS-5A");  hub.catalog.assign(nadir, "CSC241", "BCS-2A");
        hub.catalog.assign(ayesha, "CSC103", "BCS-1A"); hub.catalog.assign(ayesha, "CSC241", "BCS-2B");
        hub.catalog.assign(usman, "CSC103", "BCS-1B");  hub.catalog.assign(usman, "CSC211", "BCS-3A");
        hub.catalog.assign(sara, "CSC270", "BCS-4A");   hub.catalog.assign(sara, "CSC291", "BCS-4A");

        // placeholder Drive links: replace them with real ones from the Teacher Portal
        for (int i = 1; i <= 9; i++) {
            hub.materials.add(nadir, "CSC241", "Unit 1 - Classes & Objects", "OOP Slides " + i, "Lecture slides part " + i,
                    "Slides", "https://drive.google.com/?demo=oop-slide-" + i, i == 1);
        }
        hub.materials.add(nadir, "CSC241", "Unit 2 - Inheritance", "Inheritance notes", "Handwritten notes", "Notes", "https://drive.google.com/?demo=oop-notes", false);
        hub.materials.add(nadir, "CSC275", "Week 1 - OSI Model", "Networking intro slides", "Layers and protocols", "Slides", "https://drive.google.com/?demo=cn-intro", true);
        hub.materials.add(nadir, "CSC275", "Week 1 - OSI Model", "Drive folder: Week 1", "Everything for week 1", "Drive folder", "https://drive.google.com/?demo=cn-week1", false);
        hub.materials.add(ayesha, "CSC241", "Chapter 1", "OOP basics slides", "Ayesha's section slides", "Slides", "https://drive.google.com/?demo=ayesha-oop", false);
        hub.materials.add(ayesha, "CSC103", "Chapter 1", "Programming intro", "First lecture", "Slides", "https://drive.google.com/?demo=pf-intro", false);
        hub.materials.add(usman, "CSC103", "Lab 1", "Lab manual", "Lab manual PDF", "Document", "https://drive.google.com/?demo=pf-lab", false);
    }

    /**
     * Adds the Semester 2 demo teachers/assignments only once per data file. If any of them already
     * exists, this migration has already run, so it is never repeated and later deletions are respected.
     */
    void ensureSemesterTwoTeachers() {
        if (!needsSemesterTwoTeachers()) return;
        Teacher kamran = ensureTeacher("MUHAMMAD.KAMRAN", "Dr. Muhammad Kamran (EE)");
        Teacher tauqeer = ensureTeacher("MUHAMMAD.TAUQEER", "Dr. Muhammad Tauqeer");
        Teacher tahira = ensureTeacher("TAHIRA.MOIN", "Tahira Moin");
        Teacher maheen = ensureTeacher("MAHEEN.SIDDIQUI", "Maheen Siddiqui");
        Teacher nadia = ensureTeacher("NADIA.REHMAN", "Nadia Rehman");
        Teacher hammad = ensureTeacher("MUHAMMAD.HAMMAD", "Muhammad Hammad");
        Teacher nadir = ensureTeacher("NADIR.SHAH", "Dr. Nadir Shah");

        ensureAssignment(kamran, "PHY124");
        ensureAssignment(tauqeer, "MTH104");
        ensureAssignment(tahira, "HUM120");
        ensureAssignment(maheen, "HUM102");
        ensureAssignment(nadia, "MTH092");
        ensureAssignment(hammad, "HUM161");
        ensureAssignment(nadir, "CSC241");
    }

    /** True only while none of the Semester 2 demo teachers exists yet. */
    private boolean needsSemesterTwoTeachers() {
        for (String id : new String[] { "MUHAMMAD.KAMRAN", "MUHAMMAD.TAUQEER", "TAHIRA.MOIN",
                "MAHEEN.SIDDIQUI", "NADIA.REHMAN", "MUHAMMAD.HAMMAD" }) {
            if (hub.db.findUser(id) instanceof Teacher) return false;
        }
        return true;
    }

    private Teacher ensureTeacher(String id, String name) {
        User u = hub.db.findUser(id);
        if (u instanceof Teacher) {
            Teacher t = (Teacher) u;
            if (!t.name.equals(name)) { t.name = name; hub.db.save(); }
            return t;
        }
        if (u != null) return null;                  // the id belongs to a student: never duplicate it
        return teacher(id, name);
    }

    private void ensureAssignment(Teacher t, String courseCode) {
        if (t != null && !hub.catalog.teaches(t.id, courseCode)) hub.catalog.assign(t, courseCode, "BCS-2A");
    }

    private Teacher teacher(String id, String name) {
        Teacher t = new Teacher(id, name, id.toLowerCase().replace(".", "") + ".demo@gmail.com", "Demo@1234");
        hub.db.users.add(t);
        hub.db.save();
        return t;
    }

    private void student(String id, String name) {
        hub.db.users.add(new Student(id, name, name.toLowerCase().replace(" ", "") + ".demo@gmail.com", "Demo@1234"));
        hub.db.save();
    }
}
