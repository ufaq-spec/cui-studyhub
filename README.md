# CUI Wah Study Hub - Easy version (Java 17 + JavaFX)

Same program and same screens as before, written with simpler Java.

## Run in NetBeans
1. File > Open Project > choose this folder (it has `pom.xml`). Needs JDK 23+ and internet the first time (Maven downloads JavaFX 25).
2. Right-click the project > Run  (main class `pk.edu.cui.wah.studyhub.app.Launcher`).
3. Without Maven: `JAVAFX_LIB=/path/to/javafx-sdk/lib ./run.sh`  (Windows: `run.bat`).  `./run.sh test` runs the self test.
   Use a JavaFX 25 SDK so `jdk.jsobject` is available to the WebView on newer JDKs.

First run creates demo accounts, password for all: `Demo@1234`
- Students: `SP26-BCS-014` (Semester 2), `FA24-BCS-007`, `FA26-BCS-003`
- Teachers: `NADIR.SHAH`, `AYESHA.KHAN`, `USMAN.TARIQ`, `SARA.MALIK`
- New teachers type the code `CUI-WAH-TEACHER-2026` (constant in `AccountService.java`).

All data is in ONE file: `data/studyhub.dat`. Delete it to start fresh.
Open the app in one window at a time (two windows would overwrite each other's saves).

## Packages
| Package | What is inside |
|---|---|
| `model` | Plain data classes with public fields. `User` (abstract) > `Student`, `Teacher` |
| `domain` | `Semester`, `SemesterInfo`: works out a student's semester |
| `persistence` | `Database`: all lists + save/load of one file |
| `service` | The rules: accounts, courses, enrollment, materials, progress/journal, board, messages, teacher portal |
| `ui` | JavaFX screens |
| `util` | `Log`, `Check`, `Fmt`, `StudyHubException` |

## Java concepts used
Classes, objects, abstract class, inheritance, polymorphism (`canAnswer`, `canDelete`, `badge`), interfaces (`Screen`, `Navigator`),
`ArrayList` + loops, `static` constants, `String` methods, exceptions (`throw` / `try-catch`), basic generics (`Check.found`),
JavaFX lambdas for button clicks, `Serializable` for saving.

## Removed to keep it simple
Password hashing, login lock-out, constant-time compare, Base64, config file, HashMap, LinkedHashMap, HashSet, LinkedHashSet, TreeSet,
Comparator, `switch`, try-with-resources, background threads, web-link checking, streams, Optional variables, cross-window polling.
Passwords are now stored as plain text in `studyhub.dat`. That is fine for a class project, not for real use.

## Still included (the fixes you asked for)
Classmates and seniors can answer; teacher semester override + audit log; future/invalid registration numbers rejected, graduates not capped;
any teacher can remove a wrong material (reason + audit); word filter on materials; archived courses keep history;
materials have an owner, folder, versions and history; optional spaced revision; deleting a question deletes its answers (unchanged).
"Check files" now only checks local files (a web link's format is checked, it is not contacted).
