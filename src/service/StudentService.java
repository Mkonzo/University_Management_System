package service;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * The administrator registers students and registers them for course units.
 * Tables used: student (group's table), studentregistration (new), courseunit.
 */
public class StudentService {

    /** One student in the department list. */
    public static class StudentRow {
        public final String regNo;
        public final String name;
        public final String programme;

        public StudentRow(String regNo, String name, String programme) {
            this.regNo = regNo;
            this.name = name;
            this.programme = programme;
        }
    }

    /** One student with every detail, for the administrator's "All Students" table. */
    public static class StudentDetail {
        public final String regNo;
        public final String name;
        public final String programme;
        public final String departments;
        public final String gender;
        public final String nationality;
        public final LocalDate dateOfBirth;

        public StudentDetail(String regNo, String name, String programme, String departments,
                             String gender, String nationality, LocalDate dateOfBirth) {
            this.regNo = regNo;
            this.name = name;
            this.programme = programme;
            this.departments = departments;
            this.gender = gender;
            this.nationality = nationality;
            this.dateOfBirth = dateOfBirth;
        }
    }

    private final DatabaseConnection db;

    public StudentService(DatabaseConnection db) {
        this.db = db;
    }

    /** The students of a department: those whose programme belongs to it (see the programme table). */
    public List<StudentRow> viewDepartmentStudents(String deptName) throws SQLException {
        String sql = "SELECT s.RegNO, s.FullName, s.Course FROM student s "
                + "JOIN programme p ON p.programmeName = s.Course "
                + "JOIN department d ON d.DeptID = p.deptId "
                + "WHERE d.DeptName = ? ORDER BY s.RegNO";
        List<StudentRow> rows = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, deptName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new StudentRow(rs.getString(1), rs.getString(2), rs.getString(3)));
                }
            }
        }
        return rows;
    }

    /** Every student of every department. Each student has exactly one department (from their programme). */
    public List<StudentDetail> viewAllStudents() throws SQLException {
        String sql = "SELECT s.RegNO, s.FullName, s.Course, s.Gender, s.Nationality, s.DateOfBirth, "
                + "d.DeptName AS departments "
                + "FROM student s LEFT JOIN programme p ON p.programmeName = s.Course "
                + "LEFT JOIN department d ON d.DeptID = p.deptId ORDER BY s.RegNO";
        List<StudentDetail> rows = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Date dob = rs.getDate("DateOfBirth");
                String department = rs.getString("departments");
                rows.add(new StudentDetail(rs.getString("RegNO"), rs.getString("FullName"), rs.getString("Course"),
                        department == null ? "(no department)" : department, rs.getString("Gender"),
                        rs.getString("Nationality") == null ? "" : rs.getString("Nationality"),
                        dob == null ? null : dob.toLocalDate()));
            }
        }
        return rows;
    }

    public List<String> listDepartments() throws SQLException {
        List<String> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT DeptName FROM department ORDER BY DeptName");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString(1));
            }
        }
        return list;
    }

    /** A plain-English list of what else would be deleted with this student (empty if nothing). */
    public String describeRelatedRecords(String regNo) throws SQLException {
        String sql = "SELECT (SELECT COUNT(*) FROM useraccount WHERE studentNo = ?) AS accounts, "
                + "(SELECT COUNT(*) FROM complaint WHERE studentNo = ?) AS complaints, "
                + "(SELECT COUNT(*) FROM results WHERE TRIM(RegNO) = TRIM(?)) AS results, "
                + "(SELECT COUNT(*) FROM seatallocation WHERE studentNo = ?) AS seats, "
                + "(SELECT COUNT(*) FROM studentregistration WHERE studentNo = ?) AS registrations";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            for (int i = 1; i <= 5; i++) {
                ps.setString(i, regNo);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                List<String> parts = new ArrayList<>();
                addPart(parts, rs.getInt("accounts"), "login account", "login accounts");
                addPart(parts, rs.getInt("results"), "result", "results");
                addPart(parts, rs.getInt("complaints"), "complaint", "complaints");
                addPart(parts, rs.getInt("seats"), "exam seat", "exam seats");
                addPart(parts, rs.getInt("registrations"), "course registration", "course registrations");
                return String.join(", ", parts);
            }
        }
    }

    private static void addPart(List<String> parts, int count, String one, String many) {
        if (count > 0) {
            parts.add(count + " " + (count == 1 ? one : many));
        }
    }

    /**
     * Deletes a student AND everything that belongs to them (login, results, complaints, seats,
     * registrations), all or nothing.
     */
    public void deleteStudent(String regNo) throws SQLException {
        Connection conn = db.getConnection();
        boolean oldAutoCommit = conn.getAutoCommit();
        try {
            conn.setAutoCommit(false);
            runDelete(conn, "DELETE FROM seatallocation WHERE studentNo = ?", regNo);
            runDelete(conn, "DELETE FROM complaint WHERE studentNo = ?", regNo);
            runDelete(conn, "DELETE FROM studentregistration WHERE studentNo = ?", regNo);
            runDelete(conn, "DELETE FROM useraccount WHERE studentNo = ?", regNo);
            runDelete(conn, "DELETE FROM results WHERE TRIM(RegNO) = TRIM(?)", regNo);
            if (runDelete(conn, "DELETE FROM student WHERE RegNO = ?", regNo) == 0) {
                throw new IllegalStateException("That student no longer exists.");
            }
            conn.commit();
        } catch (SQLException | RuntimeException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(oldAutoCommit);
        }
    }

    private int runDelete(Connection conn, String sql, String regNo) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, regNo);
            return ps.executeUpdate();
        }
    }

    /** The programmes, each shown with its department, for the Register Student drop-down. */
    public List<Choice> listProgrammeChoices() throws SQLException {
        return choices("SELECT p.programmeName, CONCAT(p.programmeName, '   (', d.DeptName, ')') "
                + "FROM programme p JOIN department d ON d.DeptID = p.deptId ORDER BY d.DeptName, p.programmeName");
    }

    /** Course units of the department that a programme belongs to. */
    public List<Choice> listCourseUnitsForProgramme(String programme) throws SQLException {
        return choicesWithParam("SELECT cu.UnitCode, CONCAT(cu.UnitCode, ' - ', cu.UnitName) FROM courseunit cu "
                + "WHERE cu.Department = (SELECT d.DeptName FROM programme p JOIN department d ON d.DeptID = p.deptId "
                + "WHERE p.programmeName = ?) ORDER BY cu.UnitCode", programme);
    }

    /** Course units of the department the student belongs to (a student cannot take other departments' units). */
    public List<Choice> listCourseUnitsForStudent(String regNo) throws SQLException {
        return choicesWithParam("SELECT cu.UnitCode, CONCAT(cu.UnitCode, ' - ', cu.UnitName) FROM student s "
                + "JOIN programme p ON p.programmeName = s.Course JOIN department d ON d.DeptID = p.deptId "
                + "JOIN courseunit cu ON cu.Department = d.DeptName WHERE s.RegNO = ? ORDER BY cu.UnitCode", regNo);
    }

    public List<Choice> listCourseUnits() throws SQLException {
        return choices("SELECT UnitCode, CONCAT(UnitCode, ' - ', UnitName) FROM courseunit ORDER BY UnitCode");
    }

    public List<Choice> listStudents() throws SQLException {
        return choices("SELECT RegNO, CONCAT(RegNO, ' - ', FullName) FROM student ORDER BY RegNO");
    }

    /** The course units a student was registered for (not including the automatic ones). */
    public List<Choice> viewRegisteredUnits(String regNo) throws SQLException {
        String sql = "SELECT sr.courseCode, CONCAT(sr.courseCode, ' - ', cu.UnitName) FROM studentregistration sr "
                + "JOIN courseunit cu ON cu.UnitCode = sr.courseCode WHERE sr.studentNo = ? ORDER BY sr.courseCode";
        List<Choice> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, regNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Choice(rs.getString(1), rs.getString(2)));
                }
            }
        }
        return list;
    }

    /**
     * Saves a new student and registers them for the chosen course units, all or nothing.
     * The group's student table needs a SeatNO, so it is saved empty - seats are given later
     * by the Seat Allocation tab.
     */
    public void registerStudent(String regNo, String fullName, LocalDate dateOfBirth, String gender,
                                String nationality, String programme, List<String> unitCodes)
            throws SQLException {
        if (regNo == null || regNo.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter the RegNO.");
        }
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter the student's full name.");
        }
        if (dateOfBirth == null) {
            throw new IllegalArgumentException("Please enter the date of birth.");
        }
        if (programme == null || programme.trim().isEmpty()) {
            throw new IllegalArgumentException("Please choose the programme.");
        }
        Connection conn = db.getConnection();
        boolean oldAutoCommit = conn.getAutoCommit();
        try {
            conn.setAutoCommit(false);
            try (PreparedStatement check = conn.prepareStatement("SELECT 1 FROM programme WHERE programmeName = ?")) {
                check.setString(1, programme.trim());
                try (ResultSet rs = check.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("The programme is not linked to a department yet.");
                    }
                }
            }
            String sql = "INSERT INTO student (RegNO, FullName, DateOfBirth, Nationality, Gender, Course, SeatNO) "
                    + "VALUES (?, ?, ?, ?, ?, ?, '')";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, regNo.trim());
                ps.setString(2, fullName.trim());
                ps.setDate(3, Date.valueOf(dateOfBirth));
                if (nationality == null || nationality.trim().isEmpty()) {
                    ps.setNull(4, Types.VARCHAR);
                } else {
                    ps.setString(4, nationality.trim());
                }
                ps.setString(5, gender);
                ps.setString(6, programme.trim());
                ps.executeUpdate();
            }
            insertRegistrations(conn, regNo.trim(), unitCodes);
            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            if (e.getErrorCode() == 1062) {   // duplicate primary key
                throw new IllegalStateException("A student with RegNO " + regNo.trim() + " already exists.");
            }
            throw e;
        } catch (RuntimeException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(oldAutoCommit);
        }
    }

    /** Registers an existing student for more course units (already registered ones are skipped). */
    public void registerUnits(String regNo, List<String> unitCodes) throws SQLException {
        insertRegistrations(db.getConnection(), regNo, unitCodes);
    }

    public void removeRegistration(String regNo, String unitCode) throws SQLException {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "DELETE FROM studentregistration WHERE studentNo = ? AND courseCode = ?")) {
            ps.setString(1, regNo);
            ps.setString(2, unitCode);
            ps.executeUpdate();
        }
    }

    // ---------- private helpers ----------

    private void insertRegistrations(Connection conn, String regNo, List<String> unitCodes) throws SQLException {
        if (unitCodes == null || unitCodes.isEmpty()) return;
        String sameDepartment = "SELECT 1 FROM student s JOIN programme p ON p.programmeName = s.Course "
                + "JOIN department d ON d.DeptID = p.deptId JOIN courseunit cu ON cu.Department = d.DeptName "
                + "WHERE s.RegNO = ? AND cu.UnitCode = ?";
        try (PreparedStatement check = conn.prepareStatement(sameDepartment);
             PreparedStatement insert = conn.prepareStatement(
                     "INSERT IGNORE INTO studentregistration (studentNo, courseCode) VALUES (?, ?)")) {
            for (String code : unitCodes) {
                check.setString(1, regNo);
                check.setString(2, code);
                try (ResultSet rs = check.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Course unit " + code
                                + " belongs to a different department. A student can only take units of their own department.");
                    }
                }
                insert.setString(1, regNo);
                insert.setString(2, code);
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    private List<Choice> choicesWithParam(String sql, String param) throws SQLException {
        List<Choice> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Choice(rs.getString(1), rs.getString(2)));
                }
            }
        }
        return list;
    }

    private List<Choice> choices(String sql) throws SQLException {
        List<Choice> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Choice(rs.getString(1), rs.getString(2)));
            }
        }
        return list;
    }
}
