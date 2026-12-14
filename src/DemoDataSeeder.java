import entity.UserAccount;
import service.AuthenticationException;
import service.AuthenticationService;
import service.DatabaseConnection;
import service.PasswordUtil;
import service.ResultService;
import service.ResultService.CoursePeriod;
import service.ResultService.LecturerResultRow;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.net.URI;
import java.util.Arrays;
import java.util.List;

/**
 * Idempotent, development-only sample-data seeder for the University schema.
 * It inserts only the deterministic RH-DEMO-* dataset; it never deletes or
 * changes existing accounts/passwords. Run only against a local development DB.
 */
public final class DemoDataSeeder {
    private static final String DEPT = "RH-DEMO-CS";
    private static final String PROGRAMME = "RH-DEMO-BSC-CS";
    private static final String YEAR = "2026/2027";
    private static final String SEMESTER = "Semester 1";
    private static final String UNIT_ONE = "RH-DEMO-COMP101";
    private static final String UNIT_TWO = "RH-DEMO-COMP202";

    private static final StaffSeed HOD = new StaffSeed("RH-DEMO-HOD", "Dr. Amina Wanjiku Njoroge",
            "Head of Department", "1980-04-12", "Female");
    private static final StaffSeed LECTURER_ONE = new StaffSeed("RH-DEMO-LECT1", "Brian Otieno Ouma",
            "Lecturer", "1986-09-21", "Male");
    private static final StaffSeed LECTURER_TWO = new StaffSeed("RH-DEMO-LECT2", "Chebet Jepchirchir",
            "Lecturer", "1988-02-03", "Female");

    private static final StudentSeed[] STUDENTS = {
            new StudentSeed("RH-DEMO-STU01", "BSC-CS/2026/001", "Daniel Kiptoo", "2004-03-14", "Male"),
            new StudentSeed("RH-DEMO-STU02", "BSC-CS/2026/002", "Faith Atieno", "2003-11-08", "Female"),
            new StudentSeed("RH-DEMO-STU03", "BSC-CS/2026/003", "George Mwangi", "2004-06-26", "Male"),
            new StudentSeed("RH-DEMO-STU04", "BSC-CS/2026/004", "Hellen Naliaka", "2003-08-17", "Female"),
            new StudentSeed("RH-DEMO-STU05", "BSC-CS/2026/005", "Isaac Mutua", "2004-01-30", "Male"),
            new StudentSeed("RH-DEMO-STU06", "BSC-CS/2026/006", "Joyce Muthoni", "2003-05-02", "Female")
    };

    private static final AccountSeed[] ACCOUNTS = {
            new AccountSeed("demo.admin", "ResultsHub.Admin!26", "Admin", null, null),
            new AccountSeed("demo.hod", "ResultsHub.Hod!26", "HoD", null, HOD.id),
            new AccountSeed("demo.lecturer1", "ResultsHub.Lect1!26", "Staff", null, LECTURER_ONE.id),
            new AccountSeed("demo.lecturer2", "ResultsHub.Lect2!26", "Staff", null, LECTURER_TWO.id),
            new AccountSeed("demo.student1", "ResultsHub.Student1!26", "Student", STUDENTS[0].studentNo, null),
            new AccountSeed("demo.student2", "ResultsHub.Student2!26", "Student", STUDENTS[1].studentNo, null),
            new AccountSeed("demo.student3", "ResultsHub.Student3!26", "Student", STUDENTS[2].studentNo, null),
            new AccountSeed("demo.student4", "ResultsHub.Student4!26", "Student", STUDENTS[3].studentNo, null),
            new AccountSeed("demo.student5", "ResultsHub.Student5!26", "Student", STUDENTS[4].studentNo, null),
            new AccountSeed("demo.student6", "ResultsHub.Student6!26", "Student", STUDENTS[5].studentNo, null)
    };

    private int created;
    private int skipped;

    private DemoDataSeeder() { }

    public static void main(String[] args) {
        DatabaseConnection db = null;
        try {
            db = new DatabaseConnection();
            Connection connection = db.getConnection();
            verifyTarget(connection);
            boolean oldAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            DemoDataSeeder seeder = new DemoDataSeeder();
            seeder.currentDb = db;
            try {
                seeder.seed(connection);
                seeder.verifyAuthentication(db);
                seeder.verifyResultAccess(db);
                connection.commit();
                System.out.printf("Seed complete for database University. Created %d records; skipped %d existing demo records.%n",
                        seeder.created, seeder.skipped);
                System.out.println("All 10 demo accounts authenticated; linked roles and result access checks passed.");
                System.out.println("No results were created; six students are registered for both assigned units.");
            } catch (Exception e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(oldAutoCommit);
            }
        } catch (Exception e) {
            System.err.println("Demo seed failed; the transaction was rolled back. " + e.getMessage());
            System.exit(1);
        } finally {
            if (db != null) db.disconnect();
        }
    }

    private void seed(Connection c) throws SQLException {
        ensureDepartment(c);
        ensureStaff(c, HOD);
        ensureStaff(c, LECTURER_ONE);
        ensureStaff(c, LECTURER_TWO);
        ensureDepartmentHead(c);
        ensureProgramme(c);
        ensureCourse(c, UNIT_ONE, "Programming Fundamentals");
        ensureCourse(c, UNIT_TWO, "Database Systems");
        ensureProgrammeUnit(c, UNIT_ONE);
        ensureProgrammeUnit(c, UNIT_TWO);
        for (StudentSeed student : STUDENTS) ensureStudent(c, student);
        ensureAssignment(c, LECTURER_ONE.id, UNIT_ONE);
        ensureAssignment(c, LECTURER_TWO.id, UNIT_TWO);
        for (StudentSeed student : STUDENTS) {
            ensureRegistration(c, student, UNIT_ONE);
            ensureRegistration(c, student, UNIT_TWO);
        }
        for (AccountSeed account : ACCOUNTS) ensureAccount(c, account);
    }

    private void ensureDepartment(Connection c) throws SQLException {
        String existing = scalarString(c, "SELECT DeptName FROM department WHERE DeptID = ?", DEPT);
        if (existing == null) {
            execute(c, "INSERT INTO department (DeptID, DeptName, HoDStaffID) VALUES (?, ?, NULL)",
                    DEPT, "Computer Science (Demo)");
            created++;
        } else if (!"Computer Science (Demo)".equals(existing)) {
            throw conflict("department", DEPT);
        } else skipped++;
    }

    private void ensureStaff(Connection c, StaffSeed staff) throws SQLException {
        String existing = scalarString(c, "SELECT FullName FROM staff WHERE StaffID = ?", staff.id);
        if (existing == null) {
            execute(c, "INSERT INTO staff (StaffID, FullName, StaffRank, DateOfBirth, Gender, DeptID) "
                    + "VALUES (?, ?, ?, ?, ?, ?)", staff.id, staff.name, staff.rank,
                    Date.valueOf(staff.dateOfBirth), staff.gender, DEPT);
            created++;
        } else if (!staff.name.equals(existing)
                || !DEPT.equals(scalarString(c, "SELECT DeptID FROM staff WHERE StaffID = ?", staff.id))) {
            throw conflict("staff", staff.id);
        } else skipped++;
    }

    private void ensureDepartmentHead(Connection c) throws SQLException {
        String current = scalarString(c, "SELECT HoDStaffID FROM department WHERE DeptID = ?", DEPT);
        if (current == null) {
            execute(c, "UPDATE department SET HoDStaffID = ? WHERE DeptID = ? AND HoDStaffID IS NULL", HOD.id, DEPT);
            created++;
        } else if (!HOD.id.equals(current)) {
            throw conflict("department HoD link", DEPT);
        } else skipped++;
    }

    private void ensureProgramme(Connection c) throws SQLException {
        String existing = scalarString(c, "SELECT ProgrammeName FROM programme WHERE ProgrammeID = ?", PROGRAMME);
        if (existing == null) {
            execute(c, "INSERT INTO programme (ProgrammeID, ProgrammeCode, ProgrammeName, DeptID) VALUES (?, ?, ?, ?)",
                    PROGRAMME, "RH-BSC-CS", "BSc Computer Science (Demo)", DEPT);
            created++;
        } else if (!"BSc Computer Science (Demo)".equals(existing)
                || !DEPT.equals(scalarString(c, "SELECT DeptID FROM programme WHERE ProgrammeID = ?", PROGRAMME))) {
            throw conflict("programme", PROGRAMME);
        } else skipped++;
    }

    private void ensureCourse(Connection c, String code, String name) throws SQLException {
        String existing = scalarString(c, "SELECT UnitName FROM courseunit WHERE UnitCode = ?", code);
        if (existing == null) {
            execute(c, "INSERT INTO courseunit (UnitCode, UnitName, CreditUnits, HomeDeptID) VALUES (?, ?, 3, ?)",
                    code, name, DEPT);
            created++;
        } else if (!name.equals(existing)
                || !DEPT.equals(scalarString(c, "SELECT HomeDeptID FROM courseunit WHERE UnitCode = ?", code))) {
            throw conflict("courseunit", code);
        } else skipped++;
    }

    private void ensureProgrammeUnit(Connection c, String unit) throws SQLException {
        ensureRelation(c, "SELECT 1 FROM programme_courseunit WHERE ProgrammeID = ? AND UnitCode = ?",
                "INSERT INTO programme_courseunit (ProgrammeID, UnitCode) VALUES (?, ?)", PROGRAMME, unit);
    }

    private void ensureStudent(Connection c, StudentSeed student) throws SQLException {
        String existing = scalarString(c, "SELECT FullName FROM student WHERE StudentNo = ?", student.studentNo);
        if (existing == null) {
            execute(c, "INSERT INTO student (StudentNo, RegistrationNo, FullName, DateOfBirth, Nationality, "
                    + "Gender, ProgrammeID, AdmissionDate, StudentStatus) VALUES (?, ?, ?, ?, 'Kenyan', ?, ?, ?, 'ACTIVE')",
                    student.studentNo, student.registrationNo, student.name, Date.valueOf(student.dateOfBirth),
                    student.gender, PROGRAMME, Date.valueOf("2026-09-01"));
            created++;
        } else if (!student.name.equals(existing)
                || !student.registrationNo.equals(scalarString(c,
                "SELECT RegistrationNo FROM student WHERE StudentNo = ?", student.studentNo))
                || !PROGRAMME.equals(scalarString(c, "SELECT ProgrammeID FROM student WHERE StudentNo = ?", student.studentNo))) {
            throw conflict("student", student.studentNo);
        } else skipped++;
    }

    private void ensureAssignment(Connection c, String staff, String unit) throws SQLException {
        ensureRelation(c, "SELECT 1 FROM teachingassignment WHERE StaffID = ? AND CourseCode = ? "
                        + "AND AcademicYear = ? AND Semester = ?",
                "INSERT INTO teachingassignment (StaffID, CourseCode, AcademicYear, Semester) VALUES (?, ?, ?, ?)",
                staff, unit, YEAR, SEMESTER);
    }

    private void ensureRegistration(Connection c, StudentSeed student, String unit) throws SQLException {
        ensureRelation(c, "SELECT 1 FROM studentregistration WHERE StudentNo = ? AND ProgrammeID = ? AND CourseCode = ? "
                        + "AND AcademicYear = ? AND Semester = ?",
                "INSERT INTO studentregistration (StudentNo, ProgrammeID, CourseCode, AcademicYear, Semester, "
                        + "RegistrationStatus) VALUES (?, ?, ?, ?, ?, 'REGISTERED')",
                student.studentNo, PROGRAMME, unit, YEAR, SEMESTER);
    }

    private void ensureAccount(Connection c, AccountSeed account) throws SQLException {
        String sql = "SELECT Username, Role, StudentNo, StaffID FROM useraccount "
                + "WHERE Username = ? OR (? IS NOT NULL AND StudentNo = ?) OR (? IS NOT NULL AND StaffID = ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, account.username);
            ps.setString(2, account.studentNo); ps.setString(3, account.studentNo);
            ps.setString(4, account.staffId); ps.setString(5, account.staffId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    boolean exact = account.username.equals(rs.getString("Username"))
                            && account.role.equals(rs.getString("Role"))
                            && equal(account.studentNo, rs.getString("StudentNo"))
                            && equal(account.staffId, rs.getString("StaffID"));
                    if (!exact || rs.next()) throw conflict("useraccount", account.username);
                    skipped++;
                    return; // Never reset or replace an existing password.
                }
            }
        }
        char[] password = account.password.toCharArray();
        try {
            execute(c, "INSERT INTO useraccount (Username, PasswordHash, Role, StudentNo, StaffID, "
                            + "MustChangePassword, IsActive) VALUES (?, ?, ?, ?, ?, FALSE, TRUE)",
                    account.username, PasswordUtil.hash(password), account.role, account.studentNo, account.staffId);
            created++;
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private void verifyAuthentication(DatabaseConnection db) throws SQLException, AuthenticationException {
        AuthenticationService authentication = new AuthenticationService(db);
        for (AccountSeed expected : ACCOUNTS) {
            char[] password = expected.password.toCharArray();
            try {
                UserAccount actual = authentication.login(expected.username, password);
                if (!expected.role.equals(actual.getRole()) || !actual.isActive()
                        || !equal(expected.studentNo, actual.getStudentNo())
                        || !equal(expected.staffId, actual.getStaffId()) || !actual.hasValidLinks()) {
                    throw new IllegalStateException("Authentication returned an unexpected role/link for "
                            + expected.username);
                }
                verifyLinkedRecord(db.getConnection(), actual);
                String expectedName = expected.studentNo != null ? studentName(expected.studentNo)
                        : expected.staffId != null ? staffName(expected.staffId) : "Administrator";
                if (!expectedName.equals(authentication.getDisplayName(actual))) {
                    throw new IllegalStateException("Dashboard display-name lookup failed for " + expected.username);
                }
            } finally {
                Arrays.fill(password, '\0');
            }
        }
    }

    private void verifyLinkedRecord(Connection c, UserAccount account) throws SQLException {
        if (account.isStudent()) {
            if (scalarString(c, "SELECT StudentNo FROM student WHERE StudentNo = ?", account.getStudentNo()) == null) {
                throw new IllegalStateException("Student account has no student record: " + account.getUsername());
            }
        } else if (account.isStaff() || account.isHoD()) {
            if (scalarString(c, "SELECT StaffID FROM staff WHERE StaffID = ?", account.getStaffId()) == null) {
                throw new IllegalStateException("Staff account has no staff record: " + account.getUsername());
            }
        }
    }

    private static String studentName(String studentNo) {
        for (StudentSeed student : STUDENTS) if (student.studentNo.equals(studentNo)) return student.name;
        throw new IllegalStateException("Unknown demo student link " + studentNo);
    }

    private static String staffName(String staffId) {
        for (StaffSeed staff : List.of(HOD, LECTURER_ONE, LECTURER_TWO)) if (staff.id.equals(staffId)) return staff.name;
        throw new IllegalStateException("Unknown demo staff link " + staffId);
    }

    private void verifyResultAccess(DatabaseConnection db) throws SQLException {
        ResultService service = new ResultService(db);
        UserAccount lecturerOne = login(ACCOUNTS[2]);
        UserAccount lecturerTwo = login(ACCOUNTS[3]);
        List<CoursePeriod> oneUnits = service.viewAssignedCoursePeriods(lecturerOne);
        List<CoursePeriod> twoUnits = service.viewAssignedCoursePeriods(lecturerTwo);
        if (oneUnits.size() != 1 || !UNIT_ONE.equals(oneUnits.get(0).courseCode)
                || twoUnits.size() != 1 || !UNIT_TWO.equals(twoUnits.get(0).courseCode)) {
            throw new IllegalStateException("Demo lecturers do not have distinct assigned units.");
        }
        List<LecturerResultRow> roster = service.viewLecturerResults(lecturerOne, oneUnits.get(0), "");
        if (roster.size() != STUDENTS.length) {
            throw new IllegalStateException("Expected six students in lecturer one's registered roster.");
        }
        try {
            service.viewLecturerResults(lecturerOne, twoUnits.get(0), "");
            throw new IllegalStateException("Cross-lecturer assignment restriction did not reject access.");
        } catch (SecurityException expected) {
            // Expected: lecturer one is not assigned to lecturer two's unit.
        }
        try {
            service.viewAssignedCoursePeriods(login(ACCOUNTS[0]));
            throw new IllegalStateException("Admin was incorrectly granted lecturer result access.");
        } catch (SecurityException expected) {
            // Admin has no lecturer result-entry permission.
        }
        if (!service.viewApprovedStudentResults(login(ACCOUNTS[4]), null, null).isEmpty()) {
            throw new IllegalStateException("Unexpected approved result exists in the empty demo dataset.");
        }
    }

    private UserAccount login(AccountSeed account) throws SQLException {
        try {
            char[] password = account.password.toCharArray();
            try { return new AuthenticationService(currentDb).login(account.username, password); }
            finally { Arrays.fill(password, '\0'); }
        } catch (AuthenticationException e) {
            throw new IllegalStateException("Demo login verification failed for " + account.username, e);
        }
    }

    // The seeder uses the same single connection throughout its transaction.
    private DatabaseConnection currentDb;

    private void ensureRelation(Connection c, String selectSql, String insertSql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(selectSql)) {
            bind(ps, args);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) { skipped++; return; }
            }
        }
        execute(c, insertSql, args);
        created++;
    }

    private static void execute(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, args);
            ps.executeUpdate();
        }
    }

    private static void bind(PreparedStatement ps, Object... args) throws SQLException {
        for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
    }

    private static String scalarString(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, args);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getString(1) : null; }
        }
    }

    private static void verifyTarget(Connection c) throws SQLException {
        String database = c.getCatalog();
        String product = c.getMetaData().getDatabaseProductName();
        if (!"University".equalsIgnoreCase(database)
                || !(product.toLowerCase().contains("mariadb") || product.toLowerCase().contains("mysql"))) {
            throw new IllegalStateException("Refusing to seed unexpected database/server: " + database + " / " + product);
        }
        String jdbcUrl = c.getMetaData().getURL();
        String host = URI.create(jdbcUrl.substring("jdbc:".length())).getHost();
        if (host == null || !(host.equalsIgnoreCase("localhost") || host.equals("127.0.0.1")
                || host.equals("::1") || host.equals("0:0:0:0:0:0:0:1"))) {
            throw new IllegalStateException("Refusing to seed a non-local database host: " + host);
        }
        // Refuse non-empty demo identifiers when they do not match this utility's marked records.
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM useraccount WHERE Username LIKE 'demo.%'" );
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            if (rs.getInt(1) > ACCOUNTS.length) throw new IllegalStateException("Unexpected demo account count.");
        }
    }

    private static IllegalStateException conflict(String table, String id) {
        return new IllegalStateException("Existing " + table + " record conflicts with demo ID " + id
                + "; no existing record was changed.");
    }

    private static boolean equal(String a, String b) { return a == null ? b == null : a.equals(b); }

    private static final class StaffSeed {
        final String id, name, rank, dateOfBirth, gender;
        StaffSeed(String id, String name, String rank, String dateOfBirth, String gender) {
            this.id = id; this.name = name; this.rank = rank; this.dateOfBirth = dateOfBirth; this.gender = gender;
        }
    }

    private static final class StudentSeed {
        final String studentNo, registrationNo, name, dateOfBirth, gender;
        StudentSeed(String studentNo, String registrationNo, String name, String dateOfBirth, String gender) {
            this.studentNo = studentNo; this.registrationNo = registrationNo; this.name = name;
            this.dateOfBirth = dateOfBirth; this.gender = gender;
        }
    }

    private static final class AccountSeed {
        final String username, password, role, studentNo, staffId;
        AccountSeed(String username, String password, String role, String studentNo, String staffId) {
            this.username = username; this.password = password; this.role = role;
            this.studentNo = studentNo; this.staffId = staffId;
        }
    }
}
