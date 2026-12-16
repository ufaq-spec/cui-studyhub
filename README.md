<p align="center">
  <img src="packaging/app.ico" alt="CUI Wah Study Hub logo" width="110">
</p>

<h1 align="center"> CUI Wah Study Hub </h1>

<h3 align="center"><b>An offline desktop study platform for COMSATS University Islamabad, Wah Campus — built with Java and JavaFX.</b></h3>

<p align="center">Browse the BS Computer Science catalogue, enrol with the instructor you want, follow their Drive material, tick every file you finish, time your study sessions, ask classmates and seniors, and message your teachers — all from one window on your own machine.</p>

<p align="center">
    <img src="https://img.shields.io/badge/JDK-23%2B-orange?logo=openjdk&logoColor=white">
    <img src="https://img.shields.io/badge/Language-Java%2017-blue">
    <img src="https://img.shields.io/badge/UI-JavaFX%2025-5B8DEF">
    <img src="https://img.shields.io/badge/Build-Maven-C71A36?logo=apachemaven&logoColor=white">
    <img src="https://img.shields.io/badge/Platform-Windows-0078D6?logo=windows&logoColor=white">
    <img src="https://img.shields.io/badge/Storage-One%20local%20.dat%20file-lightgrey">
    <img src="https://img.shields.io/badge/Status-Semester%20Project-success">
</p>

---

## Table of Contents

- [1. Overview](#1-overview)
- [2. Key Features](#2-key-features)
- [3. Screens at a Glance](#3-screens-at-a-glance)
- [4. Tech Stack](#4-tech-stack)
- [5. Getting Started](#5-getting-started)
  - [5.1 Prerequisites](#51-prerequisites)
  - [5.2 Downloads](#52-downloads)
  - [5.3 Clone and run](#53-clone-and-run)
  - [5.4 First launch: demo accounts](#54-first-launch-demo-accounts)
  - [5.5 Build a Windows installer](#55-build-a-windows-installer)
  - [5.6 Run without Maven](#56-run-without-maven)
- [6. How to Use CUI Wah Study Hub](#6-how-to-use-cui-wah-study-hub)
  - [6.1 Student guide](#61-student-guide)
  - [6.2 Teacher guide](#62-teacher-guide)
  - [6.3 Keyboard and UI behaviour](#63-keyboard-and-ui-behaviour)
- [7. Study Rules and Targets](#7-study-rules-and-targets)
- [8. Journal, Timers, and Spaced Revision](#8-journal-timers-and-spaced-revision)
- [9. Teacher Portal in Detail](#9-teacher-portal-in-detail)
- [10. Architecture](#10-architecture)
  - [10.1 Seven packages](#101-seven-packages)
  - [10.2 Dependency rules](#102-dependency-rules)
  - [10.3 What happens when you tick a file](#103-what-happens-when-you-tick-a-file)
  - [10.4 What happens when you start studying](#104-what-happens-when-you-start-studying)
  - [10.5 Class overview](#105-class-overview)
- [11. The Course Catalogue](#11-the-course-catalogue)
- [12. Data Storage and File Format](#12-data-storage-and-file-format)
- [13. Project Structure](#13-project-structure)
- [14. Object-Oriented and Data-Structure Concepts Demonstrated](#14-object-oriented-and-data-structure-concepts-demonstrated)
- [15. Security and Privacy Notes](#15-security-and-privacy-notes)
- [16. Known Limitations and Honest Caveats](#16-known-limitations-and-honest-caveats)
- [17. Troubleshooting](#17-troubleshooting)
- [18. Customising the App](#18-customising-the-app)
- [19. Live Links](#19-live-links)
- [20. Team](#20-team)
- [21. License](#21-license)

---

## 1. Overview

CUI Wah Study Hub is a single-window desktop application for students and teachers of the BS Computer Science programme at COMSATS University Islamabad, Wah Campus. A student signs in with a registration number, picks the instructor they want for each subject, follows that instructor's Drive slides and notes, ticks off every file they finish, runs a countdown while studying, keeps a study journal, asks questions on a peer board, and messages teachers directly.

A teacher signs in with a teacher ID, claims the subjects and classes they teach, sees the students who chose them, invites students by roll number and Gmail, approves repeat-course requests, publishes and versions Drive material, corrects a student's semester when the registration number cannot know about a freeze or a transfer, and reviews an audit log of sensitive changes.

Everything runs locally:

- **No server and no database.** All data lives in one Java-serialized file, `data/studyhub.dat`.
- **No cloud account.** The only contact detail stored is a Gmail address.
- **Offline by default.** The app works without the internet; only the optional AI Assistant tab (Duck.ai) and opening web links need a connection.
- **No build magic.** Plain Java classes, one CSS file, and JavaFX controls. There are no third-party libraries beyond JavaFX itself.

The project is organised into **56 Java source files across seven packages** — `app`, `ui`, `service`, `persistence`, `model`, `domain`, and `util` — with a one-way dependency flow so each class has one clear job. The main source is roughly **4,934 physical lines**. Two extra files under `src/test/java` hold the self-test and the UI smoke test.

---

## 2. Key Features

### For students

- **Full degree catalogue**: 55 courses across eight semesters, with search and filters for category and semester.
- **Save or enrol**: star a subject to keep it for later, or enrol immediately. Saved courses can be upgraded to enrolled, never downgraded.
- **Choose your instructor**: when several teachers teach a subject, the student picks whose Drive material to follow. The choice also decides which teacher appears in Messages and on the class roster.
- **Repeat a failed course properly**: earlier-semester courses are not silently re-enrolled. The student sends a repeat request to the teacher, and only that teacher's approval unlocks the course as a backlog subject.
- **Instructor-specific Drive material**: folders, slides, notes, documents, videos and Drive links, with a version number, a version history, a link-check status, and an optional spaced-revision flag.
- **Tick-off progress**: every file has a checkbox. Progress is shown per folder, per course and per instructor. A new material version makes older ticks stale, so the student is asked to review the file again.
- **Start Study Now**: opens the material inside the app in a WebView and pins a live countdown timer below it. The session is saved automatically when the timer ends, the viewer is closed, the student navigates away, logs out, or closes the window.
- **Study journal**: weekly targets based on credit hours, a countdown timer, manual time logging, notes, week-by-week history, and delete-your-own-entry.
- **Spaced revision**: teachers can switch revision reminders on for important files. Revisions fall due after 1, 3, 7, 14 and 30 days.
- **Peer Q&A board**: one channel per enrolled course plus a shared FYP channel. Same-semester classmates and seniors can answer; juniors cannot; nobody can answer their own question.
- **Senior Help**: a toggle that reveals lower-semester channels where a senior can help juniors.
- **Direct messages**: private student–teacher chats tied to one subject, with sent / delivered / read ticks, unread counts, and a read-only state when the subject is no longer active for the student.
- **Class invitations**: teachers invite by roll number **and** Gmail. Accepting enrols the student, adds them to the teacher's class list, and selects that teacher as the instructor.
- **AI Assistant**: Duck.ai inside a WebView, kept alive while the student moves between pages.
- **Dark, branded UI**: charcoal theme with amber-gold accents, animated page changes, toast messages, progress animations, and a branded login screen using the campus photo and logo from `assets/`.

### For teachers

- **My Subjects & Classes**: claim a subject and a class label (for example `BCS-2A`), see the enrolled roll numbers, and remove a subject you no longer teach.
- **Class roster**: the students who chose this teacher for a subject, with name, Gmail, semester and enrolled/saved status.
- **Invite a student**: both the roll number and the Gmail address must match an existing account. Invitations expire automatically when the student's semester no longer matches the course.
- **Repeat requests**: a separate queue for repeat-course requests, with approve and reject actions. Approval enrols the student as a backlog repeat.
- **Drive material manager**: add material with folder, title, description, type, link or local file path, and optional spaced revision. Publish new versions, toggle revision reminders, inspect history, check a local file, copy a link, or remove material.
- **Moderation with an audit trail**: the owner can delete their own material freely. Any other teacher may remove a wrong material, but must give a reason, which is written to the audit log.
- **Semester override**: correct a student's semester from 1 to 8, or 9 for a graduate, with a written reason. A teacher can correct students in their own classes; unverified students are visible to every teacher so somebody can fix them.
- **Audit log**: every semester override, override clear, and moderated material removal is recorded with teacher, action, target, reason and timestamp.
- **Messages**: choose a course, then a student, and open their private chat. "Invite Entire Class" opens a chat with every enrolled student who chose this teacher for that subject.

### Engineering highlights

- **One data file**: the whole object graph is saved with Java serialization, so there is no hand-written file format.
- **Restart-safe IDs**: `Database.nextId()` only moves forward, so a deleted ID is never reused.
- **Corruption protection**: if the data file cannot be read, the app renames it to a timestamped backup and starts fresh. If even the backup rename fails, it refuses to overwrite the file.
- **Role-based shell**: the same `MainShell` builds a student navigation bar or a teacher navigation bar, and the screens are created once and swapped in and out.
- **Automatic semester detection**: a registration number like `SP26-BCS-014` is parsed into a batch and a semester, with a teacher override for real-life freezes and transfers.
- **Content filter**: blocks off-topic words and phone numbers on the board, in messages, in material text and in journal notes.
- **Gmail-only contact**: no phone numbers are collected, and a 10-digit run of digits is rejected in free text.
- **Installer kit**: `jpackage` with WiX produces a per-user Windows installer with a bundled runtime, icon and shortcut.

---

## 3. Screens at a Glance

CUI Wah Study Hub has **11 screens** plus the shell frame. Screens are created once when the shell is built and swapped by `MainShell`, so state (including the Duck.ai chat) survives navigation.

| Screen | Who sees it | Purpose |
|---|---|---|
| **Login / Create account** | Everyone | Student or teacher login, account creation, semester preview from the registration number |
| **Course Catalogue** | Students | Search and filter all 55 courses, inspect instructors, save, enrol, request a repeat |
| **My Courses** | Students | Saved and enrolled subjects, instructor, file progress, quick actions |
| **Teacher Drive Material** | Students | The chosen instructor's folders and files, tick-off progress, revision reminders, Start Study Now |
| **Study Journal** | Students | Weekly targets, countdown timer, manual logging, notes, revision list, history |
| **Study Viewer** | Students | The material inside a WebView with a pinned countdown bar (opened from Drive or Journal) |
| **Q&A Board** | Students | Course channels plus FYP, questions and answers, Senior Help |
| **Messages** | Students and teachers | Private student–teacher chats with ticks and unread counts |
| **Invitations** | Students | Pending class invitations and the full invitation history |
| **AI Assistant** | Students | Duck.ai in a persistent WebView |
| **Teacher Portal** | Teachers | Subjects, roster, invitations, repeat requests, material management, semester override, audit log |

> **Add your own screenshots here.** `UiSmokeTest` already writes PNGs for the main screens. Run it, then create a `docs/screenshots/` folder and reference images like:
>
> `![Course Catalogue](docs/screenshots/catalogue.png)`

---

## 4. Tech Stack

| Area | Technology |
|---|---|
| Language level | Java 17 (`maven.compiler.release` in `pom.xml`) |
| Runtime | JDK 23 or newer, because JavaFX 25 requires it |
| UI toolkit | JavaFX 25 (Controls, Web, Swing bridge) |
| Build tool | Maven with `javafx-maven-plugin` (`mvn javafx:run`) |
| Packaging | `jpackage` + WiX, producing `dist\CUIWahStudyHub-Setup.exe` |
| Storage | Java serialization into one local file, `data/studyhub.dat` |
| Styling | One stylesheet, `src/main/resources/css/cui-theme.css` |
| Fonts | Segoe UI, with system fallbacks |
| Time handling | `java.time` (`LocalDate`, `LocalTime`, `Instant`) |
| AI tab | Duck.ai loaded in a JavaFX `WebView` |
| Tests | Plain Java `main` methods, no JUnit dependency |
| Third-party libraries | Only JavaFX (`javafx-controls`, `javafx-web`, `javafx-swing`) |

The project is deliberately **dependency-light**. There is no Spring, no database driver, no JSON library, and no test framework.

---

## 5. Getting Started

### 5.1 Prerequisites

| Requirement | Why | Verify with |
|---|---|---|
| **JDK 23+** (a full JDK, not a JRE) | Build and run the app; JavaFX 25 needs JDK 23+ | `java -version` |
| **Apache Maven 3.9+** | Build and run during development | `mvn -version` |
| **Internet on the first Maven build** | Maven downloads JavaFX from Maven Central once, then caches it | — |
| **JavaFX 25 SDK** (only for the non-Maven scripts) | `run.bat` / `run.sh` compile against a local SDK | `JAVAFX_LIB` points to its `lib` folder |
| **WiX Toolset** (only for the installer) | `jpackage` needs WiX to build an `.exe` on Windows | `check-env.ps1` |
| **A display** (only for the UI smoke test) | `UiSmokeTest` opens a real JavaFX stage to take snapshots | — |

The compiler target is Java 17, but the JavaFX 25 dependency requires a JDK 23+ runtime. If Maven reports a JavaFX module error, check the JDK version first.

### 5.2 Downloads

Build the installer yourself with the script below, or use a release build if one is published:

- [GitHub Releases](https://github.com/ufaq-spec/cui-studyhub/releases)
- The locally built installer is written to `dist\CUIWahStudyHub-Setup.exe`.

### 5.3 Clone and run

```bash
git clone https://github.com/ufaq-spec/cui-studyhub.git
cd cui-studyhub
mvn javafx:run
```

On the first run the app creates:

```
data/studyhub.dat          all users, courses choices, materials, progress, messages, audit
assets/logo.png            login and top-bar logo
assets/background.jpg      login page campus photo
```

The demo accounts and demo materials are seeded only when no data file exists. A saved data file always wins, so real student records are never overwritten by the demo seed.

> **Open only one window at a time.** Saves rewrite the whole data file and there is no file lock. Two running copies can overwrite each other's changes.

### 5.4 First launch: demo accounts

The first run creates sample accounts. The password for every demo account is:

```
Demo@1234
```

**Students**

| Registration number | Name | Notes |
|---|---|---|
| `SP26-BCS-014` | Hassan Ahmed | Spring 2026 batch, used throughout the self-test |
| `FA24-BCS-007` | Maryam Iqbal | Fall 2024 batch, senior in the demo data |
| `FA26-BCS-003` | Zainab Noor | Fall 2026 batch, junior in the demo data |

**Teachers**

| Teacher ID | Name |
|---|---|
| `NADIR.SHAH` | Dr. Nadir Shah |
| `AYESHA.KHAN` | Ayesha Khan |
| `USMAN.TARIQ` | Usman Tariq |
| `SARA.MALIK` | Sara Malik |
| `MUHAMMAD.KAMRAN` | Dr. Muhammad Kamran (EE) |
| `MUHAMMAD.TAUQEER` | Dr. Muhammad Tauqeer |
| `TAHIRA.MOIN` | Tahira Moin |
| `MAHEEN.SIDDIQUI` | Maheen Siddiqui |
| `NADIA.REHMAN` | Nadia Rehman |
| `MUHAMMAD.HAMMAD` | Muhammad Hammad |

The last six are added once by a migration so the Semester 2 demo courses have teachers. The demo also creates 15 OOP, networking and programming-fundamentals materials, most of them under Dr. Nadir Shah.

**Creating a new account**

| Role | Rules |
|---|---|
| Student | Registration number must look like `SP26-BCS-014`; future batches are rejected; a Gmail address is required; password at least 6 characters |
| Teacher | Teacher ID 3–20 characters with no spaces; Gmail required; password at least 6 characters; verification code below |

The teacher verification code is a constant in `AccountService.java`:

```
CUI-WAH-TEACHER-2026
```

> The login form's prompt mentions "8+ characters, letter + digit", but the current code enforces only **6 characters**. See [Known Limitations](#16-known-limitations-and-honest-caveats).

**Reset to first-run state**

1. Close the app completely.
2. Delete `data/studyhub.dat` (and any `studyhub.dat.backup-*` files if you want a clean reset).
3. Start the app again.

Do **not** leave an empty `studyhub.dat` in place. An unreadable or empty file is treated as corruption, not as a fresh database.

### 5.5 Build a Windows installer

Check the environment first:

```powershell
powershell -ExecutionPolicy Bypass -File .\check-env.ps1
```

Then build:

```powershell
powershell -ExecutionPolicy Bypass -File .\build-installer.ps1
```

The script reads `installer.config.psd1`, runs `mvn clean package`, copies the runtime dependencies, and calls `jpackage`. Output:

```
dist\CUIWahStudyHub-Setup.exe
```

The installer is **per-user** and does not need administrator rights. It creates a Start-menu entry, a shortcut, and a bundled runtime. App metadata lives in `installer.config.psd1`:

| Setting | Value |
|---|---|
| App name | `CUI Wah Study Hub` |
| Main class | `pk.edu.cui.wah.studyhub.app.Launcher` |
| Icon | `packaging\app.ico` |
| Upgrade UUID | Fixed, so later versions upgrade instead of installing twice |
| Minimum JDK | 23 |
| Extra folders | `assets`, `seed` (missing folders are skipped) |

The build script converts the project path to its Windows 8.3 short path before calling `jpackage`, because this repository's folder name contains spaces.

### 5.6 Run without Maven

If you have a JavaFX 25 SDK and do not want Maven:

**Windows**

```bat
set JAVAFX_LIB=C:\javafx-sdk-25\lib
run.bat
```

**Linux / macOS**

```bash
export JAVAFX_LIB=/path/to/javafx-sdk-25/lib
./run.sh
```

Run the self-test instead of the app:

```bash
./run.sh test
```

`run.bat` and `run.sh` compile every file under `src/main/java` into `build/`, copy the resources, and start `pk.edu.cui.wah.studyhub.app.Launcher`. The shell script's `test` mode additionally compiles and runs `SelfTest`.

**Tests**

| Test | How to run | What it covers |
|---|---|---|
| `SelfTest` | `./run.sh test` or compile and run `pk.edu.cui.wah.studyhub.SelfTest` | Semester rules, login, registration, instructor choice, progress, versions, moderation, filter, board rules, overrides, repeats, invitations, messages, revision dates, journal, save/load |
| `UiSmokeTest` | Compile and run with JavaFX on the module path, passing an output folder | Builds every screen for a student and a teacher, drives a few actions, writes PNG snapshots |

There is no JUnit runner. Both tests are ordinary `main` methods that print a pass/fail summary and call `System.exit`.

---

## 6. How to Use CUI Wah Study Hub

### 6.1 Student guide

1. **Log in** with your registration number and password, or create an account with your name, registration number, Gmail and password.
2. **Open Course Catalogue**. Search by code or subject, filter by category and semester, and select a row to see its details.
3. **Save (★) or Enrol**:
   - **Save** keeps the subject in My Courses for later.
   - **Enrol** adds it as an active course and asks you to choose an instructor if more than one teacher teaches it.
4. **Choose your instructor** in the dialog. That teacher's Drive material, class roster and chat are the ones you will see for this subject.
5. **Open My Courses** to see every saved and enrolled subject, its instructor, and your file progress. Use the buttons to open Drive material, change instructor, message the instructor, enrol a saved course, or remove it.
6. **Open Teacher Drive Material**. Pick a course, then tick each file when you finish it. Folder and course progress bars update immediately.
7. **Press Start Study Now** on a file. Choose 15, 25, 30, 45, 60, 90 or 120 minutes. The file opens inside the app, the countdown runs below it, and the session is saved automatically when you stop or leave.
8. **Open Study Journal** to see weekly targets, log time manually, write a note, check revision reminders, and review your week-by-week history.
9. **Open Q&A Board** to ask a question in an enrolled course or the FYP channel. Answer classmates' questions if you are in the same semester or a higher one. Use **Show Senior Help** to find junior channels you can help in.
10. **Open Messages** to chat with your instructor. Press `Enter` to send and `Shift+Enter` for a new line. Ticks show sent, delivered and read.
11. **Open Invitations** to accept or decline a class invitation from a teacher.
12. **Open AI Assistant** if you want to ask Duck.ai a study question. The chat stays alive while you visit other pages.

**Good to know**

- A saved course can become enrolled, but an enrolled course cannot go back to merely saved.
- Removing a course does not delete your journal entries or completed-file ticks; they remain as history.
- An earlier-semester course needs a repeat request and teacher approval before it appears in your backlog.
- If a teacher publishes a new version of a file you already finished, the file is marked **stale** until you review it again.
- A study session shorter than one minute is not saved.

### 6.2 Teacher guide

**Claim a subject**

1. Open **Teacher Portal → My Subjects & Classes**.
2. Choose a course, type a class label such as `BCS-2A`, and press **Add subject**.
3. The table shows the course, class, semester and the roll numbers of students who chose you.

**Invite a student**

1. Open **Students & Invites** and choose one of your subjects.
2. Choose the class, then type the student's roll number and Gmail address.
3. Press **Send invitation**. Both values must match an existing student account.
4. The student accepts or declines in **Invitations**. Accepting enrols them in the course with you as instructor.
5. Pending invitations can be cancelled. Invitations that no longer match the student's semester are shown as expired and cannot be accepted.

**Approve a repeat**

1. A student sends a repeat request from the Course Catalogue.
2. The request appears in **Repeat course requests** on the Students & Invites tab.
3. Select it and press **Approve repeat** or **Reject repeat**. Approval enrols the student as a backlog repeat.

**Publish material**

1. Open **Drive Materials** and choose one of your subjects.
2. Fill in folder, title, optional description, type, and a Google Drive `https://` link or the full path of a file that exists on this computer.
3. Tick **Spaced-revision reminders** if the file should come back for revision later.
4. Press **Add material**. It is created as version 1 with a history line.
5. Select a material to **Open**, **Check link**, **Publish new version**, **Toggle revision**, view **History**, or **Remove**.

**Correct a semester**

1. Open **Semester Override**. Students in your classes are listed, plus every unverified student.
2. Select a student and press **Set semester...**.
3. Choose 1–8, or 9 for a graduate, and write a reason.
4. Press **Clear override** to return to the calculated semester.

**Review the audit log**

Open the **Audit Log** tab. Each row shows when, which teacher, what action, the target, and the reason. The current actions are material removal by a non-owner, semester override, and override cleared.

**Message a class**

Open **Messages**, choose a course, then a student. Or press **Invite Entire Class** on the Students & Invites tab to open a private chat with every enrolled student who chose you for that subject.

### 6.3 Keyboard and UI behaviour

| Shortcut / behaviour | Where | Action |
|---|---|---|
| `Enter` | Login ID field | Move focus to the password field |
| `Enter` | Login password field | Attempt login |
| `Enter` | Message composer | Send the message |
| `Shift` + `Enter` | Message composer | Insert a new line instead of sending |
| `Tab` | Everywhere | Normal JavaFX focus traversal |
| `Esc` | Dialogs | Close the dialog |
| Click a navigation button | Shell | Switch page; the page refreshes from the services |
| **Refresh** | Top bar | Re-read the catalogue names and refresh the current page |
| **Logout** | Top bar | Save any running study session, stop timers, return to login |

There are no global application-wide keyboard shortcuts. Navigation, dialogs and tables use standard JavaFX behaviour.

---

## 7. Study Rules and Targets

### Weekly targets

`Course.weeklySelfStudyHours()` converts credit hours into a recommended weekly self-study target:

| Credit hours | Weekly target | Suggested daily study (6 days) |
|---:|---:|---:|
| 1 (labs, Quran, etc.) | 2.0 hours | 20 minutes |
| 2 | 2.0 hours | 20 minutes |
| 3 | 3.0 hours | 30 minutes |
| 4 or more | 4.0 hours | 40 minutes |

`CatalogService.dailyMinutes()` divides the weekly target by six, so the journal shows a realistic per-day number. The Study Journal compares this week's logged seconds (since Monday) with the target and draws a progress bar per current-semester course.

### Saved versus enrolled

| State | Meaning | What it unlocks |
|---|---|---|
| **Saved (★)** | The student is interested and keeps the course in My Courses | Can choose an instructor later; journal entries cannot be added yet |
| **Enrolled** | The student is actively taking the course | Drive material, ticks, journal, Q&A channel, messaging, invitations |
| **Backlog / Repeat** | An earlier-semester course approved by a teacher | Appears separately under My Courses; can be studied and messaged |

### Semester rules

- The semester is calculated from the registration number: `SP26` means Spring 2026, `FA25` means Fall 2025.
- A future batch or an invalid registration number is **unverified** and cannot save, enrol, or request a repeat until a teacher fixes it.
- A student whose calculated semester is above 8 is a **graduate** (rank 9). Graduates can log in but cannot save, enrol, or request repeats.
- A teacher can override the calculated semester (1–8, or 9 for graduate) with a reason. This is how freezes, repeated terms and transfers are handled.
- A student can save or enrol only in a course whose semester matches their own course semester. An approved repeat is the only way to access an earlier-semester course.
- Unverified students are shown to every teacher in the Semester Override tab, because only a teacher can repair them.

### Repeats

- A repeat is only for an **earlier** semester course.
- The student chooses the teacher and sends a request.
- The chosen teacher must approve it. No other teacher can approve or reject it.
- On approval the student is enrolled with that teacher and the course appears in the **Backlog / Repeat Courses** section.
- Old enrolment rows from previous semesters remain hidden as history until a repeat is approved.

### Invitations

- A class invitation needs both the roll number and the Gmail address to match the student account.
- An invitation belongs to the semester of its course (falling back to the class label only when the course is archived).
- If the student's semester changes, a pending invitation stops being valid and shows as expired in the history.
- Accepting an invitation enrols the student, selects the inviting teacher as instructor, and adds the student to that teacher's roster.
- Repeat requests reuse the `Invite` class but are marked by an empty class label; they appear in the repeat queue, not the invitation queue.

---

## 8. Journal, Timers, and Spaced Revision

### Countdown timer

- Presets: **15, 25, 30, 45, 60, 90, 120 minutes**; default 30.
- The timer uses a real end timestamp, so it stays accurate even if the UI is busy.
- The study session is saved when the timer reaches `00:00:00`, when the student presses **Stop & save**, when the viewer is closed, when the student navigates away, logs out, or closes the window.
- Sessions shorter than **60 seconds** are discarded.
- A completed timer plays a short system beep and shows a completion dialog.
- The viewer opens the material immediately:
  - `http://` and `https://` links load in the WebView.
  - Local HTML, text and image files load in the WebView.
  - PDF, PowerPoint, Word and other unsupported file types open in the computer's default program while the timer keeps running.

### Manual logging

- Open **Study Journal**, choose a course, optionally choose a file, and enter minutes (1–720).
- Add a note up to 300 characters.
- Manual entries and timer sessions both create a `JournalEntry`.
- A material-linked session also ticks the material as complete for its current version.

### Journal history

- Entries are shown newest first, grouped by week.
- The screen shows the latest 40 entries.
- Each entry shows course, date, duration, linked file (or "removed file"), and note.
- A student can delete only their own entries.

### Spaced revision

When a teacher enables spaced revision on a material, a completed file gets revision reminders after these gaps:

| Revision | Days after completion |
|---:|---:|
| 1 | 1 |
| 2 | 3 |
| 3 | 7 |
| 4 | 14 |
| 5 | 30 |

`Completion.nextRevisionDay()` returns `day + REVISION_DAYS[revisionsDone]`, or `-1` when all five revisions are done. A reminder is due when the date is today or earlier, the material still has spaced revision enabled, and the completion is for the current material version. Pressing **Mark revised** increments `revisionsDone`.

### Progress and versions

- A tick belongs to a specific material version.
- Publishing a new version increments the material version, clears the link status, and adds a history line.
- An old tick becomes **stale**: the file shows a red "updated since you finished - review again" chip and is no longer counted as done.
- Deleting a material also deletes every completion record for it.
- Folder progress and course progress are recalculated from the current material list.

---

## 9. Teacher Portal in Detail

### My Subjects & Classes

Each `Assignment` is a triple: teacher ID, course code, class label. A teacher can teach the same course to several classes, and several teachers can teach the same course to different classes. The portal lists every assignment with its semester and enrolled roll numbers.

### Students & Invites

- **Roster**: every `Enrollment` for the selected course whose instructor is this teacher, including saved (not yet enrolled) students.
- **Message selected student**: opens the shared Messages screen with the right course and student selected.
- **Invite Entire Class**: calls `MessagingService.connectClass`, which opens a private conversation with every enrolled student who chose this teacher for the course. It returns the number of students connected.
- **Invite a student**: validates the roll number format, the Gmail format, and whether the student already chose this teacher.
- **Repeat requests**: a separate table with approve/reject. Approval checks that the student still exists, the Gmail still matches, the course still exists, the teacher still teaches it, and the repeat is still valid.
- **Sent invitations**: every class invitation ever sent, with status, expiry and timestamp. Pending invitations can be cancelled.

### Drive Materials

- Materials are owned by the teacher who created them (`ownerId`).
- A student sees only the materials of the instructor they chose for that course.
- A teacher can add material only to a course they teach.
- Duplicate links for the same owner and course are rejected.
- The location must be an `http(s)` link or a local file that exists at the time of adding.
- Content filter rules apply to folder, title, description and version notes.
- The owner can publish a new version and toggle spaced revision. Other teachers cannot.
- Any teacher can remove material, but a non-owner must provide a 5–200 character reason, which is written to the audit log.
- `Check files` only checks local paths. A web link is marked "Web link" and is not contacted.

### Semester Override

- A teacher can change the semester of a student in one of their classes.
- Any teacher can fix an unverified student, because otherwise the student would be stuck.
- The override is stored on the `Student` object (`semesterOverride`) with a note.
- Clearing the override returns the student to the calculated semester.
- Every change is written to the audit log.

### Audit Log

| Action | When it is written |
|---|---|
| `REMOVE_MATERIAL` | A teacher removes material owned by someone else |
| `SEMESTER_OVERRIDE` | A teacher sets a student's semester |
| `SEMESTER_OVERRIDE_CLEARED` | A teacher removes an override |

The log stores timestamp, actor ID, action, target and reason, and is shown newest first.

---

## 10. Architecture

### 10.1 Seven packages

```
┌──────────────────────────────────────────────────────────────┐
│  app          Launcher, StudyHubApp                          │  starts JavaFX
├──────────────────────────────────────────────────────────────┤
│  ui           MainShell, LoginView, 11 screens, AppContext,  │  what you see
│               Navigator, Screen, UI, Motion, LinkOpener,     │
│               InstructorPicker, LogoView                     │
├──────────────────────────────────────────────────────────────┤
│  service      ServiceHub, AccountService, CatalogService,    │  rules and work
│               EnrollmentService, MaterialService,            │
│               ProgressService, BoardService,                 │
│               MessagingService, TeacherService,              │
│               CourseCatalog, ContentFilter, DemoData         │
├──────────────────────────────────────────────────────────────┤
│  persistence  Database                                       │  load / save
├──────────────────────────────────────────────────────────────┤
│  model        User, Student, Teacher, Course, Assignment,    │  data shapes
│               Enrollment, Material, Completion, JournalEntry,│
│               Post, Invite, Conversation, Message, AuditEntry│
├──────────────────────────────────────────────────────────────┤
│  domain       Semester, SemesterInfo                         │  semester rules
├──────────────────────────────────────────────────────────────┤
│  util         Check, Fmt, Log, Chime, StudyHubException      │  helpers
└──────────────────────────────────────────────────────────────┘
```

### 10.2 Dependency rules

- **`app`** creates `ServiceHub`, builds the `Scene`, and swaps between `LoginView` and `MainShell`.
- **`ui`** reads and calls services through `AppContext`; it never loads or saves the data file itself.
- **`MainShell`** owns every screen, enforces which navigation items a role sees, and calls `refresh()` when a page is shown.
- **`service`** contains the business rules. Only `Database.save()` and `Database.load()` touch the disk.
- **`persistence`** holds the object graph and the file operations.
- **`model`** and **`domain`** hold data and small rules; they never import UI classes.
- **`util`** is independent and can be used by every layer.

A view never reads `studyhub.dat`, and a model class never creates a JavaFX control.

### 10.3 What happens when you tick a file

```
click a file checkbox
  -> DriveView.fileRow(...)
      -> ProgressService.setDone(student, material, done)
          -> find the student's Enrollment
          -> require that the enrolment's instructor owns the material
          -> remove the old Completion (if any)
          -> add a new Completion for the current material version
          -> Database.save()
      -> DriveView.build()
          -> recalculate folder and course progress bars
```

### 10.4 What happens when you start studying

```
Start Study Now
  -> DriveView.startStudy(material)
      -> ask for minutes (default 30)
      -> Navigator.goStudy(courseCode, materialId, minutes)
          -> MainShell selects the hidden StudyViewer screen
          -> StudyViewer.open(...)
              -> load the Drive link / local file in the WebView
              -> start the countdown from a real end timestamp
  -> timer ends, Stop & save, close, navigation, logout or window close
      -> StudyViewer.finish(...)
          -> require at least 60 seconds
          -> ProgressService.completeStudySession(...)
              -> add a JournalEntry
              -> setDone(student, material, true)
              -> Database.save()
```

Every feature follows the same shape: a view collects input, a service applies the rules and changes state, `Database` saves, and the view rebuilds itself from the services.

### 10.5 Class overview

**Entry points and wiring**

| Class | Package | Responsibility |
|---|---|---|
| `Launcher` | app | Plain `main` class that calls `Application.launch(StudyHubApp.class, args)` |
| `StudyHubApp` | app | JavaFX entry point: opens the data file, builds the scene, applies the theme, sizes the window, swaps login and shell |
| `ServiceHub` | service | Creates the database and all services once; seeds demo data only on a truly fresh start |
| `Database` | persistence | Holds every list, loads and saves `data/studyhub.dat`, allocates IDs, finds users and materials |

**Services**

| Class | Responsibility |
|---|---|
| `AccountService` | Login, registration, Gmail cleaning, teacher code, duplicate checks |
| `CatalogService` | Course lookup, instructor lookup, assignments, archived names, weekly targets |
| `EnrollmentService` | Save/enrol, instructor choice, semester gates, repeat rules, backlog, course removal |
| `MaterialService` | Add material, publish versions, toggle revision, check links, moderate removal |
| `ProgressService` | Ticks, stale versions, folder/course progress, spaced revision, journal entries, weekly seconds |
| `BoardService` | Questions, answers, channel rules, senior/junior answer rules, cascade delete |
| `MessagingService` | Conversations, messages, sent/delivered/read ticks, unread counts, class connect |
| `TeacherService` | Roster, invitations, repeat requests, semester override, audit log |
| `CourseCatalog` | The hard-coded 55-course BS CS catalogue |
| `ContentFilter` | Banned words and phone-number detection |
| `DemoData` | First-run demo students, teachers, assignments and materials |

**Model and domain**

| Class | Responsibility |
|---|---|
| `User` (abstract) | Shared ID, name, Gmail, password; abstract role questions |
| `Student` | Semester calculation and override fields |
| `Teacher` | Teacher role; no peer-board powers |
| `Course` | Code, name, credit hours, semester, category, weekly target |
| `Assignment` | Teacher teaches a course to a class label |
| `Enrollment` | A student's saved/enrolled course and chosen instructor |
| `Material` | A teacher-owned file/folder with version, history and revision flag |
| `Completion` | A student's tick for one material version and revision count |
| `JournalEntry` | One study session with course, optional material, seconds and note |
| `Post` | A question or answer on a board channel |
| `Invite` | A class invitation or repeat request with status |
| `Conversation` | One student–teacher chat about one course |
| `Message` | One chat message with sent/delivered/read status |
| `AuditEntry` | Who changed or removed something, and why |
| `Semester` | Parses registration numbers and calculates the current semester |
| `SemesterInfo` | Status (`CALCULATED`, `OVERRIDDEN`, `GRADUATED`, `UNVERIFIED`) and rank |

**UI**

| Class | Responsibility |
|---|---|
| `MainShell` | Branded top bar, role-based navigation, screen switching, toasts, badges, shutdown |
| `LoginView` | Login and create-account tabs with live semester preview |
| `CatalogView` | Course table, filters, details, save/enrol/repeat/remove |
| `MyCoursesView` | Saved and enrolled courses with progress and quick actions |
| `DriveView` | Instructor material, folders, tick boxes, revision reminders, Start Study Now |
| `JournalView` | Weekly planner, countdown, manual logging, history |
| `StudyViewer` | WebView material viewer with pinned timer |
| `BoardView` | Course/FYP channels, questions, answers, Senior Help |
| `MessagesView` | Conversation list, chat bubbles, ticks, teacher roster picker |
| `InvitationsView` | Pending invitations and history |
| `AiAssistantView` | Persistent Duck.ai WebView |
| `TeacherPortalView` | Five-tab teacher workspace |
| `AppContext` | Services, logged-in user, `HostServices`, navigator |
| `Screen` | `view()`, `refresh()`, `onHide()` contract |
| `Navigator` | Shell actions: toast, refresh, drive, messages, journal, study, close study |
| `UI` | Reusable labels, buttons, cards, tables, dialogs, avatars, clipboard |
| `Motion` | Fade, slide, pop, progress and shake animations |
| `LinkOpener` | Opens web links in the browser and local files in the default program |
| `InstructorPicker` | "Which instructor?" dialog, skipped for zero or one teacher |
| `LogoView` | Resource logo or a drawn "CUI WAH" fallback |

---

## 11. The Course Catalogue

`CourseCatalog` contains **55 courses** across eight semesters and five categories:

| Category | Courses | Examples |
|---|---:|---|
| Computing Core | 12 | Programming Fundamentals, OOP, Data Structures, Operating Systems, Computer Networks |
| Domain / Specialisation / Elective | 21 | Web Technologies, AI, Information Security, Blockchain, Game Development |
| Math, Science & Allied | 9 | Calculus, Discrete Structures, Linear Algebra, Probability and Statistics |
| General Education | 10 | English, Islamic Studies, Pakistan Studies, Expository Writing |
| Internship & Capstone | 3 | Field Experience, FYP I, FYP II |

Credit hours range from 1 to 4. The catalogue is a plain `ArrayList<Course>` built in the `CourseCatalog` constructor.

> Many elective, math, general-education and capstone codes are marked with `// *` in `CourseCatalog.java` as **provisional**, because they were not present in the original scheme of studies. Replace them with the official codes before using the app for real advising.

---

## 12. Data Storage and File Format

Everything is stored in **one binary file**:

```
data/studyhub.dat
```

`Database` implements `Serializable`, and every model class it contains is `Serializable` as well. Saving writes the whole object graph with `ObjectOutputStream`; loading reads it back with `ObjectInputStream`. There is no CSV, JSON, SQL, or hand-written parser.

| Field in `Database` | Holds |
|---|---|
| `users` | Every `Student` and `Teacher` |
| `assignments` | Teacher → course → class links |
| `enrollments` | Saved, enrolled and backlog courses per student |
| `materials` | Drive files and folders with versions and history |
| `completions` | Which student finished which material version |
| `journal` | Every study session and note |
| `posts` | Board questions and answers |
| `invites` | Class invitations and repeat requests |
| `conversations` | Student–teacher chat headers |
| `messages` | Chat messages and tick status |
| `audit` | Moderation and semester-override records |
| `lastId` | Monotonic ID counter (private) |

### Load behaviour

1. If `data/studyhub.dat` does not exist, a fresh empty `Database` is returned.
2. If it exists and reads correctly, it is used as-is.
3. If it exists but cannot be read:
   - The streams are closed first (Windows will not rename an open file).
   - The file is renamed to `studyhub.dat.backup-<milliseconds>`.
   - A fresh database is returned and the app continues.
4. If the backup rename also fails, the app throws `StudyHubException` and refuses to overwrite the file, protecting the student's real records.

### Save behaviour

`Database.save()` creates the parent folder if needed and rewrites the entire file. It is **not atomic** and there is **no file lock**. A crash in the middle of a write can leave a truncated file; the next load will then back it up and start fresh. Back up `data/studyhub.dat` before experimenting.

### IDs

`Database.nextId()` increments a single counter. Deleted IDs are never reused, which keeps references in journal entries, messages and board posts unambiguous.

### First-run versus saved data

- `Database.hasSavedData()` is true when the file exists.
- Demo data is created only when the file does not exist **and** the user list is empty.
- The Semester 2 teacher migration runs once and only adds missing teachers; it never overwrites existing users.
- `CatalogService.reconcile()` refreshes saved course names and marks removed courses as `(archived)` without deleting history.

### Packaged build

The path is relative (`data/studyhub.dat`). In development it sits in the project root. In the packaged app it is resolved relative to the installed app's working folder. The installer is per-user, so each Windows user gets their own installation data.

---

## 13. Project Structure

```
CUIWahStudyHub - With Images and Theme/
├── pom.xml                        Maven build, Java 17 target, JavaFX 25
├── README.md                      this file
├── run.bat / run.sh               build and run without Maven
├── build-installer.ps1            Maven package + jpackage .exe
├── check-env.ps1                  checks JDK, Maven, WiX, Maven Central
├── installer.config.psd1          installer metadata
├── StudyHub_Learning_Notes.html   printable learning notes
├── assets/
│   ├── logo.png                   login and top-bar logo
│   └── background.jpg             login campus photo
├── data/
│   └── studyhub.dat               the single saved data file (created at runtime)
├── dist/
│   └── CUIWahStudyHub-Setup.exe   built installer
├── packaging/
│   └── app.ico                    installer icon
└── src/
    ├── main/
    │   ├── java/pk/edu/cui/wah/studyhub/
    │   │   ├── app/                       2 files
    │   │   │   ├── Launcher.java
    │   │   │   └── StudyHubApp.java
    │   │   ├── domain/                    2 files
    │   │   │   ├── Semester.java
    │   │   │   └── SemesterInfo.java
    │   │   ├── model/                    14 files
    │   │   │   ├── Assignment.java
    │   │   │   ├── AuditEntry.java
    │   │   │   ├── Completion.java
    │   │   │   ├── Conversation.java
    │   │   │   ├── Course.java
    │   │   │   ├── Enrollment.java
    │   │   │   ├── Invite.java
    │   │   │   ├── JournalEntry.java
    │   │   │   ├── Material.java
    │   │   │   ├── Message.java
    │   │   │   ├── Post.java
    │   │   │   ├── Student.java
    │   │   │   ├── Teacher.java
    │   │   │   └── User.java
    │   │   ├── persistence/               1 file
    │   │   │   └── Database.java
    │   │   ├── service/                  12 files
    │   │   │   ├── AccountService.java
    │   │   │   ├── BoardService.java
    │   │   │   ├── CatalogService.java
    │   │   │   ├── ContentFilter.java
    │   │   │   ├── CourseCatalog.java
    │   │   │   ├── DemoData.java
    │   │   │   ├── EnrollmentService.java
    │   │   │   ├── MaterialService.java
    │   │   │   ├── MessagingService.java
    │   │   │   ├── ProgressService.java
    │   │   │   ├── ServiceHub.java
    │   │   │   └── TeacherService.java
    │   │   ├── ui/                       20 files
    │   │   │   ├── AiAssistantView.java
    │   │   │   ├── AppContext.java
    │   │   │   ├── BoardView.java
    │   │   │   ├── CatalogView.java
    │   │   │   ├── DriveView.java
    │   │   │   ├── InstructorPicker.java
    │   │   │   ├── InvitationsView.java
    │   │   │   ├── JournalView.java
    │   │   │   ├── LinkOpener.java
    │   │   │   ├── LoginView.java
    │   │   │   ├── LogoView.java
    │   │   │   ├── MainShell.java
    │   │   │   ├── MessagesView.java
    │   │   │   ├── Motion.java
    │   │   │   ├── MyCoursesView.java
    │   │   │   ├── Navigator.java
    │   │   │   ├── Screen.java
    │   │   │   ├── StudyViewer.java
    │   │   │   ├── TeacherPortalView.java
    │   │   │   └── UI.java
    │   │   └── util/                      5 files
    │   │       ├── Check.java
    │   │       ├── Chime.java
    │   │       ├── Fmt.java
    │   │       ├── Log.java
    │   │       └── StudyHubException.java
    │   └── resources/
    │       ├── css/cui-theme.css          the single dark theme
    │       └── images/cui_wah_logo.png    logo resource
    └── test/java/pk/edu/cui/wah/studyhub/
        ├── SelfTest.java                  rules and persistence test
        └── UiSmokeTest.java               builds screens and saves PNGs
```

**Size:** 56 main Java files, 2 test files, **4,934 physical lines** of main code, 7 packages.

---

## 14. Object-Oriented and Data-Structure Concepts Demonstrated

This project is deliberately written in a plain, course-friendly style. The concepts below are visible in the source, not hidden behind a framework.

| Concept | Where it appears |
|---|---|
| **Abstract class** | `User` with abstract `isTeacher()`, `canAnswer(int)`, `badge()` |
| **Inheritance** | `Student` and `Teacher` extend `User` |
| **Polymorphism** | `User` references behave differently for students and teachers (`canAskQuestions`, `canAnswer`, `canDelete`, `badge`) |
| **Interfaces** | `Screen` (`view`, `refresh`, `onHide`) and `Navigator` (`toast`, `refreshAll`, `goDrive`, `goMessages`, plus default study methods) |
| **Default methods** | `Navigator.goJournal`, `goStudy`, `closeStudy`; `Screen.onHide` |
| **Composition** | `Database` owns every `ArrayList`; `Material` owns its history list; `ProgressService.Progress` and `Reminder` are nested value objects |
| **Aggregation by ID** | `Enrollment` stores `studentId`, `courseCode`, `instructorId`; `Assignment` stores teacher/course IDs; `Material` stores `ownerId` |
| **Encapsulation** | Models use public fields in the simple course-project style; service methods enforce the rules. This is readable, but weaker than private fields plus getters |
| **Generics** | `Check.found(T value, String message)` returns the same type or throws |
| **Custom exception** | `StudyHubException`; `UI.attempt` turns it into a friendly dialog instead of a crash |
| **Serialization** | Every model and `Database` implement `Serializable`; `ObjectOutputStream` saves the whole graph |
| **Collections** | `ArrayList` for every store; linear search; `Collections.reverse`; `List.sort`; `FilteredList` for the catalogue |
| **Static constants** | `AccountService.TEACHER_CODE`, `Course.CATEGORIES`, `Material.TYPES`, `Message.SENT/DELIVERED/READ`, `Completion.REVISION_DAYS`, `BoardService.FYP_CHANNEL` |
| **Enum-like state** | Status strings (`PENDING`, `ACCEPTED`, `DECLINED`, `CANCELLED`), semester status strings, and int message states instead of real enums |
| **Inner classes** | `ProgressService.Progress` ("5 of 9 done") and `ProgressService.Reminder` |
| **Method overloading** | `EnrollmentService.put(...)` and `semesterProblem(...)`; multiple `Check` helpers |
| **Lambdas and listeners** | JavaFX button actions, combo-box listeners, text-property listeners, WebEngine load-state listener |
| **Observer-style UI** | JavaFX properties and listeners drive progress bars, tables and the chat |
| **Date and time** | `LocalDate`, `LocalTime`, `Instant`, `DateTimeFormatter`, epoch days for revision maths |
| **File I/O** | `FileInputStream` / `FileOutputStream`, `ObjectInputStream` / `ObjectOutputStream` |
| **Defensive behaviour** | Close streams before renaming; keep a backup instead of overwriting unreadable data; refuse to save over an unprotected file |
| **WebView integration** | Material viewer and persistent Duck.ai assistant |
| **Thread-free timers** | JavaFX `Timeline` with a real end timestamp, so no background thread is needed |
| **Deliberately avoided** | Streams, `Optional`, `HashMap`, `HashSet`, `TreeSet`, `Comparator`, `switch` expressions, try-with-resources, background threads, and a database |

---

## 15. Security and Privacy Notes

- **Passwords are stored in plain text** inside `data/studyhub.dat`. This is acceptable only for a local classroom project. A real deployment must hash passwords with a salted, slow algorithm (bcrypt, scrypt or Argon2).
- **No password reset, email verification, lockout or rate limiting.** Anyone who can read the data file can read every password.
- **The teacher verification code is hard-coded** in `AccountService.java`. Anyone with the source can register as a teacher. This is a classroom convenience, not a security boundary.
- **Only Gmail addresses are stored as contact details.** Free text is checked for runs of 10 or more digits and rejected as a phone number.
- **The content filter is a word list plus a digit heuristic.** It keeps the platform academic in normal use, but it can be bypassed and should not be treated as moderation AI.
- **No encryption.** The data file is protected only by the operating system's file permissions.
- **Local file access:** a teacher can point a material at any file that exists on the computer. The app will open it in its default program. Only add material you trust.
- **External links:** web links open in the system browser; the AI Assistant loads Duck.ai inside a WebView. Anything typed into Duck.ai leaves the machine and is governed by Duck.ai's own privacy policy.
- **No telemetry.** The app itself does not send analytics or usage data anywhere.
- **Audit coverage is partial.** Material removals by non-owners and semester overrides are audited; ordinary edits, messages and board posts are not.
- **One window only.** Two instances can overwrite each other's saves because there is no lock.
- **Reports?** This build has no report export, so there is no filename-sanitising path to worry about.

---

## 16. Known Limitations and Honest Caveats

Everything below is documented behaviour, not a hidden bug:

1. **Plain-text passwords.** See Security Notes. This is the biggest caveat in the project.
2. **Single-window design.** Two running copies share one `data/studyhub.dat` and can overwrite each other.
3. **Saves are not atomic.** A crash mid-write can truncate the file. The next start backs it up and begins fresh.
4. **The teacher code is in the source.** There is no real teacher identity check beyond knowing the constant.
5. **No administrator role.** Teachers moderate material and semesters; there is no separate super-admin.
6. **The registration prompt is stricter than the code.** The UI says "8+ characters, letter + digit", but `AccountService` enforces only 6 characters and does not require a letter or digit.
7. **Semester detection is a guess.** It cannot know about a freeze, a repeated term or a transfer. A teacher must correct it, and unverified students are blocked until then.
8. **Course codes are partly provisional.** Codes marked `// *` in `CourseCatalog.java` should be replaced with the official scheme of studies.
9. **Local file material only works on the same computer.** A path such as `C:\Users\...\slides.pdf` is meaningless on another machine. Prefer a Drive link for shared material.
10. **The WebView cannot render PDF, PowerPoint or Word.** The viewer opens those in the default desktop program while the timer continues.
11. **Google Drive may refuse to load inside the WebView.** Use **Open externally** if the embedded view stays blank or asks for a browser.
12. **`Check files` does not contact web links.** It marks them "Web link"; only local paths are checked for existence.
13. **The AI Assistant needs the internet.** It loads `https://duck.ai`; if the network is unavailable, the tab cannot help.
14. **No JUnit suite.** `SelfTest` and `UiSmokeTest` are plain `main` programs. `UiSmokeTest` needs a graphical display.
15. **No password reset, account deletion or email verification.**
16. **Message ticks are not push notifications.** Delivered/read states update when a user opens or refreshes the conversations.
17. **Invitations are in-app only.** The app never sends an email; the student must log in to see the invitation.
18. **The peer board is student-only by design.** Teachers use private messages instead.
19. **The audit log is selective.** Only material moderation and semester overrides are recorded.
20. **The course catalogue is hard-coded.** Adding a course means editing `CourseCatalog.java` and rebuilding.
21. **The installer in `dist/` may be stale** relative to the current source. Rebuild it with `build-installer.ps1` before distributing.
22. **Windows-first packaging.** `build-installer.ps1`, WiX, and the `.exe` output target Windows. `run.sh` is provided for Linux/macOS development, but the packaged installer is Windows-only.

---

## 17. Troubleshooting

| Problem | Likely cause and fix |
|---|---|
| **"The data folder could not be opened"** | The app cannot create or read `data/studyhub.dat`. Check folder permissions and the working directory, then restart. |
| **App starts with no users or surprising data** | The old file could not be read and was backed up as `studyhub.dat.backup-<millis>`. Inspect the backup; if it is valid, restore it. |
| **"Saved data could not be read, and could not be backed up"** | Windows refused the rename, often because another process holds the file. Close other app instances, check antivirus, and restore from a backup manually. |
| **Cannot log in** | Check the exact ID and password. Demo password is `Demo@1234`. IDs are case-insensitive, but passwords are case-sensitive. |
| **Cannot register a student** | The registration number must look like `SP26-BCS-014`, the batch must already have started, the Gmail must be valid and unused, and the password must be at least 6 characters. |
| **Cannot register a teacher** | The teacher ID must be 3–20 characters with no spaces, the Gmail must be valid, and the verification code must be `CUI-WAH-TEACHER-2026`. |
| **Cannot save or enrol a course** | The course semester must match your own. Unverified and graduated students are blocked. Use the Repeat button for an earlier-semester course. |
| **No Drive material for a course** | Choose an instructor in My Courses. A saved course with no instructor shows no material. |
| **A file says "File not found"** | It points to a local path that is missing on this computer. Ask the teacher to publish a Drive link. |
| **A file says "updated since you finished"** | The teacher published a new version. Review the file and tick it again. |
| **The timer did not save** | Sessions under 60 seconds are discarded. Leaving the page, logging out or closing the window should save the session; check the Study Journal. |
| **The chat is read-only** | The subject is not in the student's current semester (or no longer in an approved backlog). The old chat is kept as history. |
| **An invitation disappeared** | The student's semester no longer matches the course. It moves to the invitation history as expired. |
| **The WebView is blank** | The site blocks embedding or there is no internet. Use **Open externally**, or ask for a direct file link. |
| **The AI Assistant will not load** | Check the internet connection, then press **Close / Reset Chat**. |
| **`mvn javafx:run` fails** | Use JDK 23+, let Maven download JavaFX on the first build, and run `mvn clean javafx:run`. |
| **The installer build fails** | Run `check-env.ps1`. It checks JDK, Maven, WiX and Maven Central and prints the exact fix. |
| **`jpackage` fails on the folder path** | The build script already converts the path to its 8.3 short form. If it still fails, move the project to a path without spaces. |
| **The window is too large or too small** | The app opens at 85% of the usable desktop and has a minimum size. Resize the window or change the values in `StudyHubApp`. |
| **Text looks plain** | The theme uses Segoe UI and falls back to the system sans-serif. This is cosmetic; the app still works. |
| **I need a fresh start** | Close the app, delete `data/studyhub.dat` and any backups, then start again. |

---

## 18. Customising the App

| Goal | Where to look |
|---|---|
| Add, remove or rename a course | `service/CourseCatalog.java` |
| Change credit-hour study targets | `model/Course.java` → `weeklySelfStudyHours()` |
| Change the teacher verification code | `service/AccountService.java` → `TEACHER_CODE` |
| Change registration or Gmail rules | `service/AccountService.java`, `domain/Semester.java` |
| Change demo users and materials | `service/DemoData.java` |
| Change the revision schedule | `model/Completion.java` → `REVISION_DAYS` |
| Change banned words or phone detection | `service/ContentFilter.java` |
| Change board answer rules | `service/BoardService.java` → `canAnswer` |
| Change message status or ticks | `model/Message.java` |
| Change the data file path | `persistence/Database.java` → `FILE` / `file` |
| Change the window size or title | `app/StudyHubApp.java` |
| Change navigation or add a screen | `ui/MainShell.java` and implement `ui/Screen.java` |
| Change the theme colours or fonts | `src/main/resources/css/cui-theme.css` |
| Change the AI assistant URL | `ui/AiAssistantView.java` → `URL` |
| Change which files the viewer can display | `ui/StudyViewer.java` → `canShowInWebView` |
| Change the installer name, icon or modules | `installer.config.psd1` |
| Change material types | `model/Material.java` → `TYPES` |
| Change course categories | `model/Course.java` → `CATEGORIES` |

---

## 19. Live Links

- [GitHub Repository](https://github.com/ufaq-spec/cui-studyhub)
- [GitHub Releases](https://github.com/ufaq-spec/cui-studyhub/releases)
- [Learning Notes](StudyHub_Learning_Notes.html) — open locally in a browser

No hosted documentation site is configured yet. If GitHub Pages is enabled later, add the link here.

---

## 20. Team

This project was designed and built by our group:

| Name | Role |
|---|---|
| [**Ufaq Akram**](https://github.com/ufaq-spec) | Developer and maintainer |
| [**Syed Mojiz Abbas Kazmi**](https://github.com/beepmojiz) | Developer |
| [**Ubaid Ullah**](https://github.com/ub4a1d-sh) | Developer |

Roll numbers can be added here before submission.

---

## 21. License

No `LICENSE` file is included in this repository yet. Until the team adds one, treat the code as a course project and ask the author before redistributing it.

---

<p align="center"><b>CUI Wah Study Hub</b>: choose your instructor, follow the material, finish every file.</p>
