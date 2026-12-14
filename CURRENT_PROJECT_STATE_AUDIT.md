# ResultsHub — Current Project State Audit

**Inspection date:** 2026-12-14 (updated after Results Management implementation)  
**Scope:** current working tree, supplied schema-only DDL, and available Git history. No database was contacted or modified.

## 1. Executive summary

The repository is a Java Swing desktop application using JDBC and MySQL, organized into `entity`, `service`, and `gui` packages. It currently contains 57 Java source files. Before the requested connection setup, the working tree was clean at `5f9b685` (`master`, same as `origin/master`). The most recent major commit added student administration, HoD room/student views, login/theme components, and additional service logic; a following commit deleted `db.properties`.

Results Management now has a schema-specific service, lecturer entry/edit/approval screen, and student approved-results screen. Result mutations and matching history rows run in JDBC transactions; generated totals and grades are read from MariaDB. Lecturer service methods check role, linked staff identity, and unit-period assignment; student methods scope reads to the account's StudentNo and approved status. This is implementation evidence only: no live database workflow or GUI session has been verified.

All source files compile with available `javac 25.0.5`; the DB-free mark validation checks and entity demo pass. There is no JUnit suite. The supplied `database/ResultsHub_schema.sql` provides the base schema used to align the implementation. The live database is unavailable in this environment, so SQL execution and GUI workflow remain unverified. No migration was run.

## 2. Current complete folder structure

The following is the project file inventory, excluding Git's internal object database. `.agents`, `.aws`, and `.codex` exist as empty support directories in the checkout; `.idea/workspace.xml` is local IDE state and is not in Git's tracked file list.

```text
.
├── .agents/                         (empty)
├── .aws/                            (empty)
├── .codex/                          (empty)
├── .gitignore
├── .idea/
│   ├── .gitignore
│   ├── libraries/
│   │   └── mysql_connector_j_26_10_0.xml
│   ├── misc.xml
│   ├── modules.xml
│   ├── vcs.xml
│   └── workspace.xml                (local/untracked IDE state)
├── CURRENT_PROJECT_STATE_AUDIT.md
├── database/
│   ├── ResultsHub_schema.sql        (user-confirmed schema export; not run)
│   └── schema_additions.sql         (supplied additions; not run)
├── db.properties.example            (credential placeholders only)
├── lib/
│   └── mysql-connector-j-8.4.0.jar
├── README.md
├── ResultsHub.iml
├── ResultsHub_Project_Guide.pdf
└── src/
    ├── ConnectionTest.java
    ├── CreateAccountTool.java
    ├── EntityTest.java
    ├── ResultsValidationTest.java   (DB-free validation checks)
    ├── LoginDiagnostic.java
    ├── Main.java
    ├── entity/
    │   ├── Complaint.java
    │   ├── CourseUnit.java
    │   ├── Department.java
    │   ├── Result.java
    │   ├── Room.java
    │   ├── RoomAllocation.java
    │   ├── SeatAllocation.java
    │   ├── Staff.java
    │   ├── Student.java
    │   ├── StudentRegistration.java
    │   ├── TeachingAssignment.java
    │   └── UserAccount.java
    ├── gui/
    │   ├── AdminDashboard.java
    │   ├── AllStudentsPanel.java
    │   ├── BaseDashboard.java
    │   ├── ChangePasswordDialog.java
    │   ├── CourseRegistrationPanel.java
    │   ├── DepartmentResultsPanel.java
    │   ├── DepartmentRoomsPanel.java
    │   ├── DepartmentStudentsPanel.java
    │   ├── HeaderBar.java
    │   ├── HoDDashboard.java
    │   ├── LoginForm.java
    │   ├── LoginPanel.java
    │   ├── Refreshable.java
    │   ├── RegisterStudentPanel.java
    │   ├── SeatAllocationPanel.java
    │   ├── SeatRowsPanel.java
    │   ├── StaffComplaintsPanel.java
    │   ├── StaffDashboard.java
    │   ├── StaffResultsPanel.java
    │   ├── StudentDashboard.java
    │   ├── StudentResultsPanel.java
    │   ├── TeachingAssignmentsPanel.java
    │   ├── Theme.java
    │   ├── ThemedButtonUI.java
    │   ├── ThemedTabbedPaneUI.java
    │   ├── TimetablePanel.java
    │   └── UiUtil.java
    └── service/
        ├── AuthenticationException.java
        ├── AuthenticationService.java
        ├── Choice.java
        ├── ComplaintService.java
        ├── DatabaseConnection.java
        ├── Elligibility.java
        ├── PasswordUtil.java
        ├── ResultService.java
        ├── SeatAllocationService.java
        ├── StudentService.java
        ├── TeachingAssignmentService.java
        └── TimetableService.java
```

`entity` contains data objects; `service` contains JDBC queries and business operations; `gui` contains Swing windows, dashboards, reusable panels, and theme/UI helpers. Root Java files include the entry point and manual checks. `.idea` has project configuration and a connector library reference. There are no Java subpackages, build-tool manifests (`pom.xml`/`build.gradle`), or formal test framework. The root `db.properties` is local and ignored; `db.properties.example` contains placeholders. The two SQL files were not executed.

## 3. Changes since previous structure

The earlier structure matches the repository before commit `573c4c3` (`Update ResultsHub database and project files`) except that the old comparison did not list a `db.properties` file. Comparing that state/commit with current `HEAD` shows:

- **New GUI files:** `src/gui/AllStudentsPanel.java`, `DepartmentRoomsPanel.java`, `DepartmentStudentsPanel.java`, `HeaderBar.java`, `LoginPanel.java`, `Refreshable.java`, `Theme.java`, `ThemedButtonUI.java`, `ThemedTabbedPaneUI.java`.
- **Deleted:** `db.properties` was added in `573c4c3`, then deleted in `5f9b685` (`Delete db.properties`). No source file was deleted.
- **Modified tracked files in `573c4c3`:** `ResultsHub.iml`, `src/Main.java`, `src/gui/AdminDashboard.java`, `BaseDashboard.java`, `CourseRegistrationPanel.java`, `HoDDashboard.java`, `LoginForm.java`, `RegisterStudentPanel.java`, `SeatAllocationPanel.java`, `SeatRowsPanel.java`, `StaffDashboard.java`, `StaffResultsPanel.java`, `StudentDashboard.java`, `TeachingAssignmentsPanel.java`, `UiUtil.java`, and service files `ComplaintService.java`, `Elligibility.java`, `ResultService.java`, `SeatAllocationService.java`, `StudentService.java`, `TeachingAssignmentService.java`, `TimetableService.java`.
- **No package moves/renames:** new files are in the existing `gui` package. No package was removed. `Elligibility.java` remains the misspelled filename containing class `Eligibility`.
- **Baseline status:** before this task's setup edits, `git status --short --branch` showed `## master...origin/master` with no changes. Current uncommitted files are the audit/setup work in this turn: `.gitignore`, `README.md`, `ResultsHub.iml`, `.idea/libraries/mysql_connector_j_26_10_0.xml`, `db.properties.example`, `database/schema_additions.sql`, and `lib/mysql-connector-j-8.4.0.jar`, plus this report. No pre-existing teammate changes were present at baseline. Git history attributes changes to commits, not reliably to individual team members.

Functionality added/changed by the latest major project commit includes Admin's All Students list and delete flow, HoD department room and student views, richer programme/department-bound registration, updated student eligibility/timetables, visual theme and reusable login panel, refresh-on-tab-change behavior, and complaint lecturer display. Admin still has no staff/department/course-unit/room/exam creation forms; HoD room allocation screen is a view, not an allocator.

## 4. Current application architecture

- **Entry:** `src/Main.java` schedules startup on Swing's event thread, sets the platform look and feel, constructs `DatabaseConnection`, and opens `LoginForm`.
- **Login:** `src/gui/LoginForm.java` delegates its UI to `LoginPanel`; the panel calls `AuthenticationService.login`. `AuthenticationService` loads a `useraccount` row, verifies the password with `PasswordUtil`, rejects inactive accounts, and returns `UserAccount`. First-login password change is shown through `ChangePasswordDialog` when `mustChangePassword` is true.
- **Supported roles:** exact role strings `Student`, `Staff`, `HoD`, and `Admin`; routing is in `LoginForm.openDashboard`.
- **Database:** `src/service/DatabaseConnection.java` reads `db.url`, `db.username`, `db.password` from root `db.properties` and lazily uses `DriverManager`. The real file is absent; `db.properties.example` provides placeholders. It retains one `Connection` per `DatabaseConnection` instance; there is no pool or explicit session/transaction object abstraction.
- **GUI/service:** dashboard and panels instantiate service classes and pass them UI inputs; services return entity or nested row objects. JDBC code is in service classes; no GUI SQL was found in normal feature screens.
- **Session:** a `UserAccount` and shared `DatabaseConnection` are passed to the selected dashboard. There is no separate session manager, token, or current-user service. Closing a dashboard uses `EXIT_ON_CLOSE`; logout disposes it and creates a new login window using the same DB object (`BaseDashboard.logout`).
- **Password changes:** `ChangePasswordDialog` calls `AuthenticationService.changePassword`, which checks the current hash, requires at least 8 characters, forbids same password, writes a PBKDF2 hash, and clears `mustChangePassword`.

## 5. Entity and service inventory

### Entity classes

| File/class | Responsibility and current use |
|---|---|
| `entity/Student.java` — `Student` | Student identity/details model; service screens currently use row DTOs and direct result sets rather than this entity. |
| `entity/Staff.java` — `Staff` | Staff and department link model; no staff CRUD screen/service. |
| `entity/Department.java` — `Department` | Department and optional HoD ID model. |
| `entity/CourseUnit.java` — `CourseUnit` | Course unit and department model. |
| `entity/Result.java` — `Result` | Immutable read model for registration ID, coursework/exam, DB-generated total/grade, status, actors and timestamps. |
| `entity/StudentRegistration.java` — `StudentRegistration` | Student/course/year/semester registration model. |
| `entity/TeachingAssignment.java` — `TeachingAssignment` | Lecturer/course/year/semester model. |
| `entity/Room.java` — `Room` | Room/capacity model. |
| `entity/RoomAllocation.java` — `RoomAllocation` | Course/room/time/assessment model, includes clash detection. |
| `entity/SeatAllocation.java` — `SeatAllocation` | Student/allocation/seat model. |
| `entity/Complaint.java` — `Complaint` | Complaint fields and status validation. |
| `entity/UserAccount.java` — `UserAccount` | Account, role, links and role-link rule checks. |

### Service/business classes

| File/class | Responsibility/current noteworthy methods |
|---|---|
| `service/DatabaseConnection.java` — `DatabaseConnection` | Loads JDBC properties and owns a lazy connection. |
| `service/AuthenticationService.java` — `AuthenticationService` | `login`, `changePassword`, `createAccount`, display name lookup. |
| `service/PasswordUtil.java` — `PasswordUtil` | PBKDF2 hash/verify plus legacy SHA-256 verification. |
| `service/AuthenticationException.java` — `AuthenticationException` | Authentication-specific checked exception. |
| `service/ResultService.java` — `ResultService` | Assigned course periods, lecturer result rows, transactional create/update/approve with history, approved self-scoped student reads, history lookup, and department-scoped read. |
| `service/StudentService.java` — `StudentService` | Department/all student lists, student registration/deletion, course registration. `deleteStudent` deletes dependent rows in a transaction. |
| `service/ComplaintService.java` — `ComplaintService` | Submit/view/respond, and find concerned lecturer. |
| `service/TimetableService.java` — `TimetableService` | Student, faculty, department timetable and room allocation view. |
| `service/SeatAllocationService.java` — `SeatAllocationService` | Room capacity, seat planning, transactional seat persistence and reads. |
| `service/TeachingAssignmentService.java` — `TeachingAssignmentService` | Department lookup and lecturer assignment add/remove/list. |
| `service/Choice.java` — `Choice` | ID/label option used in Swing combos. |
| `service/Elligibility.java` — class `Eligibility` | Package-private SQL constant for students taking a unit; misspelled filename and not referenced in current source. |

## 6. GUI and dashboard inventory

| File/class | Current integration |
|---|---|
| `gui/LoginForm.java` / `LoginPanel.java` | Login UI and role-based routing. |
| `gui/BaseDashboard.java` / `HeaderBar.java` | Shared dashboard framing, welcome/header, change password and logout. |
| `gui/AdminDashboard.java` | All Students, Register Student, Course Registration, Seat Allocation, Exam Timetable, Lecturer Assignments. |
| `gui/AllStudentsPanel.java` | Lists students and invokes confirmation/delete functionality through `StudentService`. |
| `gui/RegisterStudentPanel.java` | Adds student and optional login/course registrations. |
| `gui/CourseRegistrationPanel.java` | Adds/removes course-unit registrations for a selected student. |
| `gui/SeatAllocationPanel.java`, `SeatRowsPanel.java` | Admin allocates/views seats; student views personal seats. |
| `gui/StaffDashboard.java` | Results and faculty exam/test timetable. No staff profile or staff management screen. |
| `gui/StaffResultsPanel.java` | Assigned unit/period filters, student search, mark entry/edit, approval confirmation, status, generated total/grade, and history dialog; uses SwingWorker. |
| `gui/StaffComplaintsPanel.java` | Present in source but not mounted in current `StaffDashboard`; complaint work is therefore not reachable through that dashboard. |
| `gui/HoDDashboard.java` | Department Timetable, Room Allocation view, Department Students. It no longer mounts `DepartmentResultsPanel` or teaching assignment management. |
| `gui/DepartmentRoomsPanel.java` | Displays room allocation data; no write/allocation action. |
| `gui/DepartmentStudentsPanel.java` | Displays department students and timetable-related view/actions. |
| `gui/StudentDashboard.java` | My Results, My Complaints, Exam Timetable, My Seat; results are shown in the integrated approved-only `StudentResultsPanel`. No profile tab. |
| `gui/StudentResultsPanel.java` | Academic-year/semester filters and approved results table with marks, total, grade, and empty state; uses SwingWorker. |
| `gui/DepartmentResultsPanel.java` | Department result reader exists but is not currently wired into a dashboard. |
| `gui/TeachingAssignmentsPanel.java` | Assignment management panel exists and is mounted for Admin (not HoD currently). |
| `gui/TimetablePanel.java` | Reusable timetable reader. |
| `gui/ChangePasswordDialog.java` | Password change form. |
| `gui/Refreshable.java` | Interface used for reloading selected dashboard panels. |
| `gui/Theme.java`, `ThemedButtonUI.java`, `ThemedTabbedPaneUI.java`, `UiUtil.java` | Colors, custom Swing rendering, common table/layout/dialog helpers. |

Staff management, lecturer profile, and student profile screens are not present. HoD room allocation refers to a view of existing allocations, not creation/editing. `StaffComplaintsPanel` exists but its removal from `StaffDashboard` means it is presently disconnected from the normal UI.

## 7. Results Management detailed audit

Expected rule: coursework 0–30, examination 0–70; database total is coursework + examination; A≥70, B≥60, C≥50, D≥40, F<40. This is reflected by the confirmed generated columns in the supplied schema.

| Question | Finding |
|---|---|
| How stored? | `results` is keyed by `RegistrationID`; service writes Coursework, Examination, ResultStatus, EnteredBy and approval fields only. Generated Total and Grade are read back. |
| Coursework/exam and grading? | Implemented with decimal validation (0–30 and 0–70, max 2 decimals); DB generates `Total=Coursework+Examination` and A/B/C/D/F. No separate Java total/grade calculation. |
| Lecturer entry/edit/approval? | Implemented in `StaffResultsPanel`; service independently checks active Staff account, linked StaffID, assignment to course/year/semester, valid registration, result status and marks. Editing resets to DRAFT and clears approval metadata. |
| Student access? | `StudentResultsPanel` calls service methods taking authenticated `UserAccount`; SQL restricts StudentNo and `ResultStatus='APPROVED'`. UI has year/semester filters and friendly empty state. |
| HoD? | Read-only approved department result method is scoped through department HoD StaffID. It does not grant entry/approval. Existing HoD dashboard does not mount the results panel. |
| Duplicate/history/transactions? | RegistrationID primary key prevents a second result; create/update/approve and corresponding CREATED/UPDATED/APPROVED history insert run in a transaction. SQL-level behavior remains unverified without DB access. |
| GUI/database verification? | Both screens are integrated and DB calls use SwingWorker. Source inspection and compilation establish wiring; no GUI run or live SQL operation was possible. |

Related methods: `ResultService.viewAssignedCoursePeriods`, `viewLecturerResults`, `createResult`, `updateResult`, `approveResult`, `viewApprovedStudentResults`, `viewApprovedStudentPeriods`, `viewResultHistory`, `viewDepartmentResults`; GUI actions in `StaffResultsPanel` and `StudentResultsPanel`; identity validation uses `AuthenticationService`'s `UserAccount` role/link data.

## 8. Database and schema audit

Database type/name: **MariaDB/MySQL**, database `University`. Connection values are read from ignored root `db.properties`; a local file exists but contains the copied placeholder values unless the owner has replaced them. No credentials are included here. Connector/J 8.4.0 is at `lib/mysql-connector-j-8.4.0.jar` and referenced by IntelliJ project configuration.

`database/ResultsHub_schema.sql` is user-confirmed as the schema-only export for the existing database and was used to align Results/Complaint code. It was not executed. It contains a duplicate `PRIMARY KEY (RoomID)` declaration in the `room` definition, so the file itself should not be replayed as a creation script without correcting that artifact. `database/schema_additions.sql` remains separate and unrun. No live connection was available to independently compare the file to the server. The table map below was read from that supplied DDL; it is not a live-server verification:

| Table | Referenced/inferred columns and relationships |
|---|---|
| `student` | `StudentNo` primary key; also `RegistrationNo`, `FullName`, `ProgrammeID`; referenced by registrations and seat allocations. |
| `staff` | `StaffID`, `FullName`, `DeptID`; links to department and teachingassignment/useraccount. |
| `department` | `DeptID`, `DeptName`; staff and programme rows link through `DeptID`; course units link by department name. |
| `programme` | Referenced by recent SQL: `programmeName`, `deptId`; student.Course expected to match programmeName. |
| `courseunit` | `UnitCode`, `UnitName`, `HomeDeptID`; linked to teachingassignment/studentregistration and the course relationships in other modules. |
| `results` | `RegistrationID` primary and foreign key; Coursework, Examination, generated Total and Grade, DRAFT/APPROVED status, EnteredBy, ApprovedBy, ApprovedAt, timestamps. |
| `result_history` | HistoryID, RegistrationID, CREATED/UPDATED/APPROVED, previous/new marks, totals, grades/status, ChangedBy, ChangedAt, Notes. |
| `studentregistration` | RegistrationID, StudentNo, CourseCode, AcademicYear, Semester, RegistrationStatus. |
| `teachingassignment` | AssignmentID, StaffID, CourseCode, AcademicYear, Semester. |
| `room` | `RoomID`, `RoomName`, `Capacity` (inferred from seat/timetable services). |
| `roomallocation` | Uses `AllocationID`, `AssessmentKey`, `CourseUnit`, `AcademicYear`, `Semester`, `AssessmentDate`, `StartTime`, `EndTime`, `ExaminerStaffID`; timetable and seating services now use those names. |
| `seatallocation` | Uses `StudentNo`, `AllocationID`, `AssessmentKey`, `SeatNumber`; seat service now allocates per assessment key and registered academic period. |
| `complaint` | RegistrationID FK, ComplaintDescription, Response, Pending/Under Review/Resolved Status, HandledBy, timestamps. Java complaint service is aligned to registration-based ownership. |
| `useraccount` | `userId`, `username`, `passwordHash`, `role`, nullable `studentNo`/`staffId`, `mustChangePassword`, `isActive`; entity requires role-specific account links. |

`Result.registrationId` and `StudentRegistration.registrationId` now use `long`, matching `BIGINT UNSIGNED` within Java's signed-long range. Other older services may still assume legacy identifiers/columns; see integration risks.

Results and complaints operations use parameterized `PreparedStatement`s. This prevents values being concatenated into SQL, but compilation does not verify server-side column compatibility.

## 9. Team members' existing work

Current Git history shows the following code additions/modifications in commit `573c4c3`; authorship cannot be safely attributed to individual team members from filenames alone:

- **Staff Management:** no staff CRUD panel or staff CRUD service is present. Lecturer assignment management is `TeachingAssignmentsPanel` + `TeachingAssignmentService`; accounts can be created with standalone `CreateAccountTool`, not a dashboard account manager.
- **Admin Dashboard:** `AdminDashboard`, `AllStudentsPanel`, `RegisterStudentPanel`, `CourseRegistrationPanel`, `SeatAllocationPanel`, `TeachingAssignmentsPanel`, and timetable view. Student list can delete student/dependent records. No staff/department/course-unit/room/exam schedule editor.
- **Lecturer Dashboard/Profile:** `StaffDashboard` includes grade and timetable tabs. No lecturer profile screen. `StaffComplaintsPanel` source exists but is not mounted in current dashboard.
- **HoD Room Allocation:** `HoDDashboard`, `DepartmentRoomsPanel`, `TimetableService.viewDepartmentRoomAllocation`; read-only allocation overview, no insert/update/delete allocation service methods surfaced.
- **HoD Students:** `DepartmentStudentsPanel` and `StudentService.viewDepartmentStudents`; wired to dashboard.
- **Student Dashboard/Profile:** `StudentDashboard` includes results, complaints, timetable, seat; no profile screen. Student registration is an Admin operation through `RegisterStudentPanel`.
- **Complaint Management:** `StudentDashboard` submits/reads complaints; `ComplaintService` routes concerned lecturer display and supports staff responses. `StaffComplaintsPanel` is presently disconnected from dashboard, so staff response UI is unreachable in normal navigation.
- **Registration:** `StudentService` and registration panels support programme-based registration and course-unit choices; registration SQL assumes tables/columns not verified here.

This task leaves implementation and setup files uncommitted; the schema file was already staged by the user and remains untouched. Git status should be reviewed before committing; no baseline developer edits were present when implementation began.

## 10. Compilation and testing results

- Environment reports OpenJDK/Javac **25.0.5**. IntelliJ project metadata (`.idea/misc.xml`) names `openjdk-27`; that JDK was not the compiler used here and its availability is unverified.
- `javac -cp lib/mysql-connector-j-8.4.0.jar -d /tmp/resultshub-final-classes $(rg --files src -g '*.java')`: **passed** with `javac 25.0.5`.
- `ResultsValidationTest`: **passed** DB-free mark range/precision checks. `EntityTest`: **passed** model demo. Connector/J driver class load: **passed**.
- No JUnit/test framework exists; these are standalone main-based checks.
- DB integration and GUI workflows were not run. The local MariaDB/MySQL socket was unavailable (connection error 2002); no destructive tests or schema operations were executed.
- `ConnectionTest` and `LoginDiagnostic` issue read-only SQL in their current source. `CreateAccountTool.java` is not a test and inserts accounts; do not run it against a shared/production database unless that write is intended. The application also has destructive student deletion (`StudentService.deleteStudent`), guarded by a GUI confirmation and transaction.
- No runtime SQL tests were run; no test is reported as failed. Passing compile/model demo does not validate MySQL, Swing navigation, or business data behavior.
- Connector/J 8.4.0 is now present locally and referenced by IntelliJ configuration. A real `db.properties` and reachable MySQL server are still needed to run the app.

## 11. Integration risks

1. **No live DB verification:** SQL compatibility and actual transaction behavior have not been exercised against the user's server.
2. **Supplied DDL artifact:** `database/ResultsHub_schema.sql` has a duplicate Room primary-key declaration; do not replay it. It is preserved as supplied.
3. **GUI schema alignment was just updated:** Student, course registration, teaching assignment, timetable, and seat allocation services now use live column names. Runtime smoke tests cover reads; insert statements were parsed with EXPLAIN, not committed as feature data.
4. **HoD result review is read-only and not mounted in `HoDDashboard`;** the module does not grant HoD entry/approval rights.
5. **Local DB setup:** root `db.properties` must contain valid local connection values and a reachable University DB before database-backed features can run.
6. **No build/dependency management:** no Maven/Gradle config and no automated test framework; compiler environment differs from configured IDE JDK.
7. **Potential issue in transactional deletion:** `StudentService.deleteStudent` removes related results, complaints, seats, registrations, accounts, then student; verify intended historical-data retention before using.

## 12. Recommended implementation order for Results Management

### Required changes

1. Fill local `db.properties`, start/connect to the existing University database, and verify schema metadata without writes.
2. Run read-only result queries, then exercise create/update/approve/history on an isolated DB copy or disposable registration; verify rollback and duplicate handling.
3. Launch lecturer and student dashboards and test filters, search, feedback, and navigation.
4. Perform a GUI walkthrough of registration, teaching assignments, timetable and seating using representative room allocation records.

### Existing functionality reused

- `DatabaseConnection` and `PreparedStatement` patterns.
- `AuthenticationService`/`UserAccount` role data and login routing.
- `DatabaseConnection`, prepared statement patterns, dashboard navigation, `UiUtil` styling and table helpers.
- `DepartmentResultsPanel` and department-scoped read query remain read-only; no HoD approval permission is added.

### Database changes that may be necessary

The supplied schema already contains the required results and history tables. No migration was necessary or performed. Do not rerun the schema file against the existing database.

### Tests needed

- Already run: DB-free mark validation test for null, boundaries, out-of-range values, and decimal precision.
- Still needed: isolated DB tests for lecturer assignment, student isolation, duplicate insert, approval transitions, history integrity, and rollback.
- Still needed: GUI walkthrough of lecturer entry/approval and student results display.

## 13. Files likely to require modification

Implemented/changed in this turn:

- `src/entity/Result.java`, `src/entity/StudentRegistration.java`, `src/entity/Complaint.java`
- `src/service/ResultService.java`, `src/service/ComplaintService.java`
- `src/gui/StaffResultsPanel.java`, `src/gui/StudentResultsPanel.java`, `src/gui/StudentDashboard.java`, `src/gui/StaffDashboard.java`
- `src/gui/StaffComplaintsPanel.java`, `src/gui/DepartmentResultsPanel.java` (API alignment)
- `src/EntityTest.java`, `src/ResultsValidationTest.java`

## 14. Files that should remain untouched

No unrelated login/theme, student deletion, seating, or timetable code was changed. Complaint code was adjusted because its existing API/schema used the same registration-based complaint table and the Student Dashboard uses complaints; seat allocation and timetable code remain outside scope.

## 15. Outstanding questions requiring clarification

1. Is `database/ResultsHub_schema.sql`'s duplicated Room primary key a transcription error? It was left untouched and must not be replayed.
2. Can the user provide a safe database connection/runtime window or disposable DB for integration testing? No data or schema changes will be made to the existing DB without an approved plan.
3. Is the IntelliJ JDK 27 setting intentional? The available compiler used here was JDK 25.
