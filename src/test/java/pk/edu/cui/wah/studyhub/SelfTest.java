package pk.edu.cui.wah.studyhub;

import pk.edu.cui.wah.studyhub.domain.Semester;
import pk.edu.cui.wah.studyhub.model.*;
import pk.edu.cui.wah.studyhub.persistence.Database;
import pk.edu.cui.wah.studyhub.service.ServiceHub;
import pk.edu.cui.wah.studyhub.service.TeacherService;
import pk.edu.cui.wah.studyhub.util.StudyHubException;

import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;

/** Simple self test, no libraries needed. Run: java -cp build pk.edu.cui.wah.studyhub.SelfTest */
public class SelfTest {
    static int passed = 0, failed = 0;

    static void ok(boolean condition, String name) {
        if (condition) passed++;
        else { failed++; System.out.println("  FAIL: " + name); }
    }

    /** The action must throw a StudyHubException. */
    static void rejects(Runnable action, String name) {
        try { action.run(); failed++; System.out.println("  FAIL (no error): " + name); }
        catch (StudyHubException e) { passed++; }
    }

    public static void main(String[] args) {
        // ---- semester rules (pretend today is 5 Dec 2026)
        Semester.testDate = LocalDate.of(2026, 12, 5);
        ok(Semester.describe("SP26-BCS-014", null).rank == 2, "SP26 = semester 2");
        ok(Semester.describe("FA25-BCS-001", null).rank == 3, "FA25 = semester 3");
        ok(Semester.describe("FA26-BCS-001", null).rank == 1, "FA26 = semester 1");
        ok(!Semester.describe("FA30-BCS-001", null).isVerified(), "future batch is unverified (not semester 1)");
        ok(!Semester.describe("garbage", null).isVerified(), "invalid registration number is unverified");
        ok(Semester.describe("FA19-BCS-001", null).rank == 9, "old batch = graduate, not capped at 8");
        ok(Semester.describe("FA25-BCS-001", 5).rank == 5, "override wins");

        // ---- services on a fresh database file
        File temp = new File("build/test-data/test.dat");
        temp.delete();
        Database.file = temp.getPath();
        ServiceHub hub = new ServiceHub();
        Student hassan = (Student) hub.accounts.login("SP26-BCS-014", "Demo@1234");
        rejects(() -> hub.accounts.login("SP26-BCS-014", "wrong"), "wrong password rejected");
        rejects(() -> hub.accounts.register(false, "Future Kid", "FA40-BCS-001", "kid@gmail.com", "abcdef", "abcdef", ""), "future registration rejected");
        rejects(() -> hub.accounts.register(false, "Mail Guy", "SP26-BCS-099", "x@yahoo.com", "abcdef", "abcdef", ""), "non-Gmail rejected");

        Teacher nadir = (Teacher) hub.db.findUser("NADIR.SHAH");
        Teacher ayesha = (Teacher) hub.db.findUser("AYESHA.KHAN");
        ok(hub.catalog.instructorsFor("CSC241").size() == 2, "two OOP instructors");

        // instructor choice decides which materials a student sees
        hub.enrollments.put(hassan, "CSC241", "NADIR.SHAH", true);
        ArrayList<Material> mats = hub.materials.forStudent(hassan, "CSC241");
        ok(mats.size() == 10, "student sees only the chosen instructor's 10 materials");
        rejects(() -> hub.enrollments.put(hassan, "CSC241", "SARA.MALIK", false), "teacher who does not teach it is rejected");
        rejects(() -> hub.enrollments.put(hassan, "CSC103", "", false), "another semester's course cannot be saved");

        // progress 5 of 9
        ArrayList<Material> unit1 = new ArrayList<>();
        for (Material m : mats) if (m.folder.startsWith("Unit 1")) unit1.add(m);
        for (int i = 0; i < 5; i++) hub.progress.setDone(hassan, unit1.get(i), true);
        ok(hub.progress.courseProgress(hassan.id, unit1).percent() == 56, "5 of 9 = 56%");

        // versions
        Material first = unit1.get(0);
        hub.materials.publishNewVersion(nadir, first, "https://drive.google.com/new", "Fixed a typo");
        ok(first.version == 2 && hub.progress.isStale(hassan.id, first) && !hub.progress.isDone(hassan.id, first), "new version makes the old tick stale");
        ok(first.history.size() == 2, "version history kept");
        rejects(() -> hub.materials.publishNewVersion(ayesha, first, "https://drive.google.com/x", "not mine"), "only the owner can publish a version");

        // another teacher may remove, with a reason
        Material wrong = unit1.get(8);
        rejects(() -> hub.materials.remove(ayesha, wrong, ""), "removal by another teacher needs a reason");
        hub.materials.remove(ayesha, wrong, "Wrong slides uploaded");
        ok(hub.db.findMaterial(wrong.id) == null && hub.teachers.auditLog().size() == 1, "removed and audited");
        rejects(() -> hub.materials.remove(hassan, unit1.get(1), "x"), "student cannot remove");

        // filter and location checks
        rejects(() -> hub.materials.add(nadir, "CSC241", "F", "Netflix slides", "", "Slides", "https://drive.google.com/a", false), "material title is filtered");
        rejects(() -> hub.materials.add(nadir, "CSC241", "F", "Good title", "", "Slides", "/no/such/file.pdf", false), "missing local file rejected");
        rejects(() -> hub.materials.add(nadir, "CSC103", "F", "Good title", "", "Slides", "https://drive.google.com/b", false), "teacher must teach the course");

        // ids never reused
        Material extra = hub.materials.add(nadir, "CSC241", "Extra", "Extra material", "", "Notes", "https://drive.google.com/extra", false);
        hub.materials.remove(nadir, extra, "");
        Material extra2 = hub.materials.add(nadir, "CSC241", "Extra", "Extra material 2", "", "Notes", "https://drive.google.com/extra2", false);
        ok(extra2.id > extra.id, "a deleted id is never used again");

        // board rules
        Student zainab = (Student) hub.db.findUser("FA26-BCS-003");
        Student maryam = (Student) hub.db.findUser("FA24-BCS-007");
        Post q = hub.board.ask(hassan, "CSC241", "What is the difference between an interface and an abstract class?");
        ok(hub.board.canAnswer(maryam, q), "senior can answer");
        ok(!hub.board.canAnswer(zainab, q), "junior cannot answer");
        ok(!hub.board.canAnswer(hassan, q), "cannot answer own question");
        Student peer = (Student) hub.accounts.register(false, "Peer Student", "SP26-BCS-050", "peer@gmail.com", "abcdef", "abcdef", "");
        ok(hub.board.canAnswer(peer, q), "same-semester classmate CAN answer");
        hub.board.answer(peer, q, "An interface has no state; abstract classes can.");
        rejects(() -> hub.board.ask(hassan, "CSC241", "Anyone up for cricket tonight friends?"), "banned word rejected");
        rejects(() -> hub.board.ask(hassan, "CSC241", "Call me on 0300 1234567 for the notes"), "phone number rejected");
        rejects(() -> hub.board.ask(hassan, "CSC275", "Can I ask in a course I am not enrolled in?"), "cannot ask in a course you are not enrolled in");
        hub.board.delete(hassan, q);
        ok(hub.db.posts.isEmpty(), "deleting a question deletes its answers too");

        // semester override: only a teacher who shares a course with the student may change it
        rejects(() -> hub.teachers.overrideSemester(nadir, peer, 3, ""), "override needs a reason");
        rejects(() -> hub.teachers.overrideSemester(nadir, peer, 3, "Not in my class"), "override rejects a student outside the teacher's classes");
        hub.teachers.overrideSemester(nadir, hassan, 1, "Froze Fall 2026");
        ok(hassan.semester().rank == 1 && hassan.semester().status.equals("OVERRIDDEN"), "override applied for a shared class");
        hub.teachers.clearOverride(nadir, hassan);
        ok(hassan.semester().rank == 2, "override cleared");

        // repeat course request: the student asks, the chosen teacher approves, then it becomes a backlog course
        Student repeatKid = (Student) hub.accounts.register(false, "Repeat Kid", "FA25-BCS-099", "repeat@gmail.com", "abcdef", "abcdef", "");
        rejects(() -> hub.enrollments.put(repeatKid, "CSC241", "NADIR.SHAH", true), "a previous-semester course cannot be enrolled without approval");
        Invite rep = hub.teachers.requestRepeat(repeatKid, nadir, "CSC241");
        ok(hub.teachers.repeatFor(repeatKid, "CSC241") != null, "repeat request is pending");
        ok(hub.teachers.pendingFor(repeatKid).isEmpty(), "repeat request is not a class invitation");
        rejects(() -> hub.teachers.respondRepeat(ayesha, rep, true), "only the chosen teacher can approve a repeat");
        hub.teachers.respondRepeat(nadir, rep, true);
        ok(hub.enrollments.find(repeatKid.id, "CSC241") != null, "approved repeat enrolls the student");
        ok(hub.enrollments.currentOf(repeatKid).isEmpty(), "current list stays current-semester only");
        ok(hub.enrollments.backlogOf(repeatKid).size() == 1, "approved repeat appears in the backlog list");
        ok(hub.enrollments.accessibleOf(repeatKid).size() == 1, "screens can see current plus backlog");

        // an old row from a previous semester is history, not an automatic repeat; approval unlocks it
        Student historyKid = (Student) hub.accounts.register(false, "History Kid", "FA25-BCS-098", "history@gmail.com", "abcdef", "abcdef", "");
        hub.db.enrollments.add(new Enrollment(historyKid.id, "CSC241", "Object Oriented Programming", "NADIR.SHAH", true));
        ok(hub.enrollments.backlogOf(historyKid).isEmpty(), "old history is hidden until a repeat is approved");
        Invite histRep = hub.teachers.requestRepeat(historyKid, nadir, "CSC241");
        hub.teachers.respondRepeat(nadir, histRep, true);
        ok(hub.enrollments.backlogOf(historyKid).size() == 1, "approval unlocks the old course row as a repeat");
        rejects(() -> hub.teachers.requestRepeat(historyKid, nadir, "CSC241"), "the same repeat cannot be requested twice");

        // invitations
        rejects(() -> hub.teachers.invite(nadir, "CSC275", "BCS-5A", "FA24-BCS-007", "wrong@gmail.com"), "invite with wrong Gmail rejected");
        Invite inv = hub.teachers.invite(nadir, "CSC275", "BCS-5A", "FA24-BCS-007", maryam.gmail);
        ok(hub.teachers.pendingFor(maryam).size() == 1, "student sees the invitation");
        hub.teachers.respond(maryam, inv, true);
        ok(hub.teachers.roster("NADIR.SHAH", "CSC275").size() == 1, "accepted invitation lands in the roster");

        // an invitation belongs to the semester written in its class label, and the page keeps a history
        Student sem3Kid = (Student) hub.accounts.register(false, "Sem Three", "FA25-BCS-097", "sem3@gmail.com", "abcdef", "abcdef", "");
        ok(TeacherService.semesterOfClass("BCS-3A") == 3, "class label gives its semester");
        Invite wrongSem = hub.teachers.invite(nadir, "CSC241", "BCS-2A", sem3Kid.id, sem3Kid.gmail);
        ok(hub.teachers.pendingFor(sem3Kid).isEmpty(), "another semester's invitation is not pending");
        ok(hub.teachers.invitationsFor(sem3Kid).size() == 1, "history still lists it");
        rejects(() -> hub.teachers.respond(sem3Kid, wrongSem, true), "another semester's invitation cannot be accepted");
        hub.teachers.cancel(nadir, wrongSem);
        ok(wrongSem.status.equals("CANCELLED"), "an expired invitation can still be cancelled");
        Invite pendingRep = hub.teachers.requestRepeat(sem3Kid, nadir, "CSC241");
        rejects(() -> hub.teachers.cancel(nadir, pendingRep), "a repeat request is not cancelled as an invitation");
        ok(hub.teachers.invitationsFor(maryam).size() == 1, "answered invitation stays in the history");

        // expiry follows the course semester (the same rule enrollment uses), not the text of the class label
        hub.catalog.assign(nadir, "CSC241", "BCS-5A");
        Invite labelOnly = hub.teachers.invite(nadir, "CSC241", "BCS-5A", maryam.id, maryam.gmail);
        ok(hub.teachers.isExpired(labelOnly, maryam), "a class label cannot make another semester's course valid");

        // direct messages
        Conversation chat = hub.messaging.open(maryam, nadir.id, "CSC275");
        Message dm = hub.messaging.send(maryam, chat, "Sir, is the quiz on chapter 3 only?");
        ok(dm.status == Message.SENT, "message sent");
        hub.messaging.markDelivered(nadir.id);
        ok(dm.status == Message.DELIVERED, "message delivered");
        hub.messaging.markRead(nadir.id, chat);
        ok(dm.status == Message.READ, "message read");
        rejects(() -> hub.messaging.send(maryam, chat, "text me on +92 300 1234567"), "phone number in a message rejected");
        rejects(() -> hub.messaging.open(zainab, nadir.id, "CSC275"), "no chat without enrollment");

        // a moved student keeps the old chat as history but cannot write in it
        ok(hub.enrollments.canMessage(maryam, "CSC275"), "current-semester course can be messaged");
        ok(hub.enrollments.canMessage(repeatKid, "CSC241"), "approved repeat can be messaged");
        hub.teachers.overrideSemester(nadir, maryam, 1, "Moved for the test");
        ok(!hub.enrollments.canMessage(maryam, "CSC275"), "moved student loses the old course");
        rejects(() -> hub.messaging.send(maryam, chat, "Are you there?"), "moved student cannot post in the old chat");
        rejects(() -> hub.messaging.send(nadir, chat, "Student, are you there?"), "teacher cannot post in a moved student's old chat");
        rejects(() -> hub.messaging.open(maryam, nadir.id, "CSC275"), "moved student cannot reopen the old chat");
        hub.teachers.clearOverride(nadir, maryam);
        ok(hub.enrollments.canMessage(maryam, "CSC275"), "clearing the override restores the chat");

        // spaced revision
        Completion c = new Completion("X", 1, 1, 100);
        ok(c.nextRevisionDay() == 101, "first revision after 1 day");
        c.revisionsDone = 2;
        ok(c.nextRevisionDay() == 107, "third revision after 7 days");
        c.revisionsDone = 5;
        ok(c.nextRevisionDay() == -1, "no revision after the last one");

        // journal + archived course name
        hub.enrollments.put(hassan, "CSC241", "", false);
        hub.progress.addEntry(hassan, "CSC241", 0, 3600, "Loops and arrays");
        ok(hub.progress.weeklySeconds(hassan.id, "CSC241") == 3600, "weekly study seconds");
        ok(hub.catalog.displayName("ZZZ999", "Old Course").endsWith("(archived)"), "removed course shows as archived");

        // saving and loading the one data file
        ServiceHub again = new ServiceHub();
        ok(again.db.users.size() == hub.db.users.size() && again.db.materials.size() == hub.db.materials.size(), "data survives a restart");
        ok(again.db.findUser("FA24-BCS-007") != null, "users reload");

        System.out.println("SelfTest: " + passed + " passed, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }
}
