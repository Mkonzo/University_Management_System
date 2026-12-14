package service;

import entity.Result;
import entity.UserAccount;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Result entry, approval, history, and student reads against the University schema. */
public class ResultService {

    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final BigDecimal MAX_COURSEWORK = new BigDecimal("30.00");
    private static final BigDecimal MAX_EXAMINATION = new BigDecimal("70.00");

    public static final class CoursePeriod {
        public final String courseCode;
        public final String courseName;
        public final String academicYear;
        public final String semester;

        public CoursePeriod(String courseCode, String courseName, String academicYear, String semester) {
            this.courseCode = courseCode;
            this.courseName = courseName;
            this.academicYear = academicYear;
            this.semester = semester;
        }

        @Override public String toString() {
            return courseCode + " - " + courseName + "  |  " + academicYear + " / " + semester;
        }
    }

    public static final class LecturerResultRow {
        public final long registrationId;
        public final String studentNo;
        public final String registrationNo;
        public final String studentName;
        public final Result result; // null until a result has been entered

        public LecturerResultRow(long registrationId, String studentNo, String registrationNo,
                                 String studentName, Result result) {
            this.registrationId = registrationId;
            this.studentNo = studentNo;
            this.registrationNo = registrationNo;
            this.studentName = studentName;
            this.result = result;
        }
    }

    public static final class StudentResultRow {
        public final String courseCode;
        public final String courseName;
        public final String academicYear;
        public final String semester;
        public final Result result;

        public StudentResultRow(String courseCode, String courseName, String academicYear,
                                String semester, Result result) {
            this.courseCode = courseCode;
            this.courseName = courseName;
            this.academicYear = academicYear;
            this.semester = semester;
            this.result = result;
        }
    }

    public static final class HistoryRow {
        public final long historyId;
        public final String actionType;
        public final BigDecimal oldCoursework;
        public final BigDecimal newCoursework;
        public final BigDecimal oldExamination;
        public final BigDecimal newExamination;
        public final BigDecimal oldTotal;
        public final BigDecimal newTotal;
        public final String oldGrade;
        public final String newGrade;
        public final String oldStatus;
        public final String newStatus;
        public final String changedBy;
        public final LocalDateTime changedAt;
        public final String notes;

        public HistoryRow(long historyId, String actionType, BigDecimal oldCoursework,
                          BigDecimal newCoursework, BigDecimal oldExamination,
                          BigDecimal newExamination, BigDecimal oldTotal, BigDecimal newTotal,
                          String oldGrade, String newGrade, String oldStatus, String newStatus,
                          String changedBy, LocalDateTime changedAt, String notes) {
            this.historyId = historyId;
            this.actionType = actionType;
            this.oldCoursework = oldCoursework;
            this.newCoursework = newCoursework;
            this.oldExamination = oldExamination;
            this.newExamination = newExamination;
            this.oldTotal = oldTotal;
            this.newTotal = newTotal;
            this.oldGrade = oldGrade;
            this.newGrade = newGrade;
            this.oldStatus = oldStatus;
            this.newStatus = newStatus;
            this.changedBy = changedBy;
            this.changedAt = changedAt;
            this.notes = notes;
        }
    }

    /** Read-only department result row for the existing HoD panel. */
    public static final class DepartmentResultRow {
        public final String regNo;
        public final String studentName;
        public final String courseCode;
        public final String courseName;
        public final String grade;

        public DepartmentResultRow(String regNo, String studentName, String courseCode,
                                   String courseName, String grade) {
            this.regNo = regNo;
            this.studentName = studentName;
            this.courseCode = courseCode;
            this.courseName = courseName;
            this.grade = grade;
        }
    }

    private final DatabaseConnection db;

    public ResultService(DatabaseConnection db) {
        this.db = db;
    }

    /** Validates and normalizes one DECIMAL(5,2) mark value. */
    public static BigDecimal validateMark(BigDecimal mark, boolean coursework) {
        if (mark == null) {
            throw new IllegalArgumentException("Both marks are required.");
        }
        BigDecimal max = coursework ? MAX_COURSEWORK : MAX_EXAMINATION;
        String label = coursework ? "Coursework" : "Examination";
        if (mark.compareTo(ZERO) < 0 || mark.compareTo(max) > 0) {
            throw new IllegalArgumentException(label + " must be between 0 and " + max.toPlainString() + ".");
        }
        try {
            return mark.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(label + " can have at most two decimal places.", e);
        }
    }

    /** Course units and periods currently assigned to this authenticated lecturer. */
    public List<CoursePeriod> viewAssignedCoursePeriods(UserAccount lecturer) throws SQLException {
        String staffId = requireLecturer(lecturer);
        String sql = "SELECT ta.CourseCode, cu.UnitName, ta.AcademicYear, ta.Semester "
                + "FROM teachingassignment ta JOIN courseunit cu ON cu.UnitCode = ta.CourseCode "
                + "WHERE ta.StaffID = ? ORDER BY ta.AcademicYear DESC, ta.Semester, ta.CourseCode";
        List<CoursePeriod> rows = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, staffId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new CoursePeriod(rs.getString("CourseCode"), rs.getString("UnitName"),
                            rs.getString("AcademicYear"), rs.getString("Semester")));
                }
            }
        }
        return rows;
    }

    /** Registered students for one assigned course unit and period, with any saved result. */
    public List<LecturerResultRow> viewLecturerResults(UserAccount lecturer, CoursePeriod period,
                                                       String search) throws SQLException {
        String staffId = requireLecturer(lecturer);
        requirePeriod(period);
        assertAssignment(db.getConnection(), staffId, period);
        String sql = "SELECT sr.RegistrationID, r.RegistrationID AS ResultRegistrationID, "
                + "s.StudentNo, s.RegistrationNo, s.FullName, "
                + "r.Coursework, r.Examination, r.Total, r.Grade, r.ResultStatus, r.EnteredBy, "
                + "r.ApprovedBy, r.ApprovedAt, r.CreatedAt, r.UpdatedAt "
                + "FROM studentregistration sr JOIN student s ON s.StudentNo = sr.StudentNo "
                + "LEFT JOIN results r ON r.RegistrationID = sr.RegistrationID "
                + "WHERE sr.CourseCode = ? AND sr.AcademicYear = ? AND sr.Semester = ? "
                + "AND sr.RegistrationStatus IN ('REGISTERED', 'COMPLETED') "
                + "AND EXISTS (SELECT 1 FROM teachingassignment ta WHERE ta.StaffID = ? "
                + "AND ta.CourseCode = sr.CourseCode AND ta.AcademicYear = sr.AcademicYear "
                + "AND ta.Semester = sr.Semester) "
                + "AND (? IS NULL OR s.StudentNo LIKE CONCAT('%', ?, '%') "
                + "OR s.RegistrationNo LIKE CONCAT('%', ?, '%') OR s.FullName LIKE CONCAT('%', ?, '%')) "
                + "ORDER BY s.FullName, s.StudentNo";
        List<LecturerResultRow> rows = new ArrayList<>();
        String query = normalizeSearch(search);
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, period.courseCode);
            ps.setString(2, period.academicYear);
            ps.setString(3, period.semester);
            ps.setString(4, staffId);
            ps.setString(5, query);
            ps.setString(6, query);
            ps.setString(7, query);
            ps.setString(8, query);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Result result = rs.getObject("ResultRegistrationID") == null ? null : resultFrom(rs);
                    rows.add(new LecturerResultRow(rs.getLong("RegistrationID"),
                            rs.getString("StudentNo"), rs.getString("RegistrationNo"),
                            rs.getString("FullName"), result));
                }
            }
        }
        return rows;
    }

    /** Inserts one DRAFT result and its CREATED history row atomically. */
    public Result createResult(UserAccount lecturer, long registrationId,
                               BigDecimal coursework, BigDecimal examination) throws SQLException {
        String staffId = requireLecturer(lecturer);
        BigDecimal cw = validateMark(coursework, true);
        BigDecimal exam = validateMark(examination, false);
        return inTransaction(conn -> {
            lockAuthorizedRegistration(conn, staffId, registrationId);
            try (PreparedStatement check = conn.prepareStatement(
                    "SELECT RegistrationID FROM results WHERE RegistrationID = ? FOR UPDATE")) {
                check.setLong(1, registrationId);
                try (ResultSet rs = check.executeQuery()) {
                    if (rs.next()) {
                        throw new IllegalStateException("A result already exists for this registration. Use Update.");
                    }
                }
            }
            try (PreparedStatement insert = conn.prepareStatement(
                    "INSERT INTO results (RegistrationID, Coursework, Examination, EnteredBy, ResultStatus) "
                            + "VALUES (?, ?, ?, ?, 'DRAFT')")) {
                insert.setLong(1, registrationId);
                insert.setBigDecimal(2, cw);
                insert.setBigDecimal(3, exam);
                insert.setString(4, staffId);
                insert.executeUpdate();
            } catch (SQLIntegrityConstraintViolationException e) {
                throw new IllegalStateException("A result already exists for this registration.", e);
            }
            Result saved = selectResult(conn, registrationId, false);
            insertHistory(conn, registrationId, "CREATED", null, saved, staffId, "Result entered");
            return saved;
        });
    }

    /** Updates marks and returns any APPROVED result to DRAFT; result and history commit together. */
    public Result updateResult(UserAccount lecturer, long registrationId,
                               BigDecimal coursework, BigDecimal examination) throws SQLException {
        String staffId = requireLecturer(lecturer);
        BigDecimal cw = validateMark(coursework, true);
        BigDecimal exam = validateMark(examination, false);
        return inTransaction(conn -> {
            lockAuthorizedRegistration(conn, staffId, registrationId);
            Result old = selectResult(conn, registrationId, true);
            if (old == null) {
                throw new IllegalStateException("There is no result to update for this registration.");
            }
            try (PreparedStatement update = conn.prepareStatement(
                    "UPDATE results SET Coursework = ?, Examination = ?, ResultStatus = 'DRAFT', "
                            + "EnteredBy = ?, ApprovedBy = NULL, ApprovedAt = NULL WHERE RegistrationID = ?")) {
                update.setBigDecimal(1, cw);
                update.setBigDecimal(2, exam);
                update.setString(3, staffId);
                update.setLong(4, registrationId);
                if (update.executeUpdate() != 1) {
                    throw new SQLException("The result could not be updated.");
                }
            }
            Result saved = selectResult(conn, registrationId, false);
            insertHistory(conn, registrationId, "UPDATED", old, saved, staffId,
                    old.isApproved() ? "Approved result edited; approval cleared" : "Draft result edited");
            return saved;
        });
    }

    /** Approves a DRAFT result for a registration in the lecturer's assigned period. */
    public Result approveResult(UserAccount lecturer, long registrationId) throws SQLException {
        String staffId = requireLecturer(lecturer);
        return inTransaction(conn -> {
            lockAuthorizedRegistration(conn, staffId, registrationId);
            Result old = selectResult(conn, registrationId, true);
            if (old == null) {
                throw new IllegalStateException("The result no longer exists.");
            }
            if (old.isApproved()) {
                throw new IllegalStateException("This result is already approved.");
            }
            validateMark(old.getCoursework(), true);
            validateMark(old.getExamination(), false);
            try (PreparedStatement update = conn.prepareStatement(
                    "UPDATE results SET ResultStatus = 'APPROVED', ApprovedBy = ?, "
                            + "ApprovedAt = CURRENT_TIMESTAMP WHERE RegistrationID = ? AND ResultStatus = 'DRAFT'")) {
                update.setString(1, staffId);
                update.setLong(2, registrationId);
                if (update.executeUpdate() != 1) {
                    throw new IllegalStateException("The result status changed. Refresh and try again.");
                }
            }
            Result approved = selectResult(conn, registrationId, false);
            insertHistory(conn, registrationId, "APPROVED", old, approved, staffId, "Result approved");
            return approved;
        });
    }

    /** Student results are always scoped to the authenticated account and APPROVED status. */
    public List<StudentResultRow> viewApprovedStudentResults(UserAccount student,
                                                              String academicYear,
                                                              String semester) throws SQLException {
        String studentNo = requireStudent(student);
        String sql = "SELECT cu.UnitCode, cu.UnitName, sr.AcademicYear, sr.Semester, "
                + "r.RegistrationID, r.Coursework, r.Examination, r.Total, r.Grade, r.ResultStatus, "
                + "r.EnteredBy, r.ApprovedBy, r.ApprovedAt, r.CreatedAt, r.UpdatedAt "
                + "FROM results r JOIN studentregistration sr ON sr.RegistrationID = r.RegistrationID "
                + "JOIN courseunit cu ON cu.UnitCode = sr.CourseCode "
                + "WHERE sr.StudentNo = ? "
                + "AND r.ResultStatus = 'APPROVED' "
                + "AND (? IS NULL OR sr.AcademicYear = ?) AND (? IS NULL OR sr.Semester = ?) "
                + "ORDER BY sr.AcademicYear DESC, sr.Semester, cu.UnitCode";
        List<StudentResultRow> rows = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, studentNo);
            setOptionalPair(ps, 2, academicYear);
            setOptionalPair(ps, 4, semester);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new StudentResultRow(rs.getString("UnitCode"), rs.getString("UnitName"),
                            rs.getString("AcademicYear"), rs.getString("Semester"), resultFrom(rs)));
                }
            }
        }
        return rows;
    }

    /** Available approved periods for the authenticated student, for filter controls. */
    public List<CoursePeriod> viewApprovedStudentPeriods(UserAccount student) throws SQLException {
        String studentNo = requireStudent(student);
        String sql = "SELECT DISTINCT sr.AcademicYear, sr.Semester FROM results r "
                + "JOIN studentregistration sr ON sr.RegistrationID = r.RegistrationID "
                + "WHERE sr.StudentNo = ? "
                + "AND r.ResultStatus = 'APPROVED' ORDER BY sr.AcademicYear DESC, sr.Semester";
        List<CoursePeriod> periods = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, studentNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    periods.add(new CoursePeriod("", "", rs.getString("AcademicYear"), rs.getString("Semester")));
                }
            }
        }
        return periods;
    }

    /** Result history is visible only to the lecturer assigned to that registration's period. */
    public List<HistoryRow> viewResultHistory(UserAccount lecturer, long registrationId) throws SQLException {
        String staffId = requireLecturer(lecturer);
        Connection conn = db.getConnection();
        String sql = "SELECT HistoryID, ActionType, OldCoursework, NewCoursework, OldExamination, "
                + "NewExamination, OldTotal, NewTotal, OldGrade, NewGrade, OldStatus, NewStatus, "
                + "ChangedBy, ChangedAt, Notes FROM result_history h WHERE h.RegistrationID = ? "
                + "AND EXISTS (SELECT 1 FROM studentregistration sr "
                + "JOIN teachingassignment ta ON ta.CourseCode = sr.CourseCode "
                + "AND ta.AcademicYear = sr.AcademicYear AND ta.Semester = sr.Semester "
                + "WHERE sr.RegistrationID = h.RegistrationID AND ta.StaffID = ?) "
                + "ORDER BY ChangedAt, HistoryID";
        List<HistoryRow> rows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, registrationId);
            ps.setString(2, staffId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new HistoryRow(rs.getLong("HistoryID"), rs.getString("ActionType"),
                            rs.getBigDecimal("OldCoursework"), rs.getBigDecimal("NewCoursework"),
                            rs.getBigDecimal("OldExamination"), rs.getBigDecimal("NewExamination"),
                            rs.getBigDecimal("OldTotal"), rs.getBigDecimal("NewTotal"),
                            rs.getString("OldGrade"), rs.getString("NewGrade"),
                            rs.getString("OldStatus"), rs.getString("NewStatus"),
                            rs.getString("ChangedBy"), localDateTime(rs.getTimestamp("ChangedAt")),
                            rs.getString("Notes")));
                }
            }
        }
        return rows;
    }

    /** Read-only, department-scoped HOD view; HoD accounts cannot enter or approve results. */
    public List<DepartmentResultRow> viewDepartmentResults(UserAccount hod) throws SQLException {
        String staffId = requireHoD(hod);
        String sql = "SELECT s.RegistrationNo, s.FullName, cu.UnitCode, cu.UnitName, r.Grade "
                + "FROM results r JOIN studentregistration sr ON sr.RegistrationID = r.RegistrationID "
                + "JOIN student s ON s.StudentNo = sr.StudentNo "
                + "JOIN courseunit cu ON cu.UnitCode = sr.CourseCode "
                + "JOIN department d ON d.DeptID = cu.HomeDeptID "
                + "WHERE d.HoDStaffID = ? AND r.ResultStatus = 'APPROVED' "
                + "ORDER BY cu.UnitCode, s.RegistrationNo";
        List<DepartmentResultRow> rows = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, staffId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new DepartmentResultRow(rs.getString("RegistrationNo"),
                            rs.getString("FullName"), rs.getString("UnitCode"),
                            rs.getString("UnitName"), rs.getString("Grade")));
                }
            }
        }
        return rows;
    }

    private static String requireLecturer(UserAccount account) {
        if (account == null || !account.isActive() || !account.isStaff() || !account.hasValidLinks()) {
            throw new SecurityException("An active Staff account is required for lecturer result actions.");
        }
        return account.getStaffId();
    }

    private static String requireStudent(UserAccount account) {
        if (account == null || !account.isActive() || !account.isStudent() || !account.hasValidLinks()) {
            throw new SecurityException("An active Student account is required to view student results.");
        }
        return account.getStudentNo();
    }

    private static String requireHoD(UserAccount account) {
        if (account == null || !account.isActive() || !account.isHoD() || !account.hasValidLinks()) {
            throw new SecurityException("An active HoD account is required for department results.");
        }
        return account.getStaffId();
    }

    private static void requirePeriod(CoursePeriod period) {
        if (period == null || isBlank(period.courseCode) || isBlank(period.academicYear) || isBlank(period.semester)) {
            throw new IllegalArgumentException("Choose a course unit, academic year and semester.");
        }
    }

    private static void assertAssignment(Connection conn, String staffId, CoursePeriod period) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT 1 FROM teachingassignment WHERE StaffID = ? AND CourseCode = ? "
                        + "AND AcademicYear = ? AND Semester = ?")) {
            ps.setString(1, staffId);
            ps.setString(2, period.courseCode);
            ps.setString(3, period.academicYear);
            ps.setString(4, period.semester);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SecurityException("You are not assigned to that course unit and period.");
                }
            }
        }
    }

    private static void lockAuthorizedRegistration(Connection conn, String staffId, long registrationId)
            throws SQLException {
        String sql = "SELECT sr.RegistrationID FROM studentregistration sr JOIN teachingassignment ta "
                + "ON ta.CourseCode = sr.CourseCode AND ta.AcademicYear = sr.AcademicYear "
                + "AND ta.Semester = sr.Semester WHERE sr.RegistrationID = ? AND ta.StaffID = ? "
                + "AND sr.RegistrationStatus IN ('REGISTERED', 'COMPLETED') FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, registrationId);
            ps.setString(2, staffId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SecurityException("You are not assigned to this registered course unit and period.");
                }
            }
        }
    }

    private static Result selectResult(Connection conn, long registrationId, boolean lock) throws SQLException {
        String sql = "SELECT RegistrationID, Coursework, Examination, Total, Grade, ResultStatus, "
                + "EnteredBy, ApprovedBy, ApprovedAt, CreatedAt, UpdatedAt FROM results "
                + "WHERE RegistrationID = ?" + (lock ? " FOR UPDATE" : "");
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, registrationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? resultFrom(rs) : null;
            }
        }
    }

    private static Result resultFrom(ResultSet rs) throws SQLException {
        long registrationId = rs.getLong("RegistrationID");
        if (rs.wasNull()) {
            // viewLecturerResults LEFT JOINs results so students without an
            // entered result remain selectable. A missing joined row is not a
            // partially populated Result entity.
            return null;
        }
        return new Result(registrationId, rs.getBigDecimal("Coursework"),
                rs.getBigDecimal("Examination"), rs.getBigDecimal("Total"), rs.getString("Grade"),
                rs.getString("ResultStatus"), rs.getString("EnteredBy"), rs.getString("ApprovedBy"),
                localDateTime(rs.getTimestamp("ApprovedAt")), localDateTime(rs.getTimestamp("CreatedAt")),
                localDateTime(rs.getTimestamp("UpdatedAt")));
    }

    private static void insertHistory(Connection conn, long registrationId, String action,
                                      Result old, Result current, String actor, String notes) throws SQLException {
        String sql = "INSERT INTO result_history (RegistrationID, ActionType, OldCoursework, NewCoursework, "
                + "OldExamination, NewExamination, OldTotal, NewTotal, OldGrade, NewGrade, OldStatus, "
                + "NewStatus, ChangedBy, Notes) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, registrationId);
            ps.setString(2, action);
            setNullableDecimal(ps, 3, old == null ? null : old.getCoursework());
            ps.setBigDecimal(4, current.getCoursework());
            setNullableDecimal(ps, 5, old == null ? null : old.getExamination());
            ps.setBigDecimal(6, current.getExamination());
            setNullableDecimal(ps, 7, old == null ? null : old.getTotal());
            ps.setBigDecimal(8, current.getTotal());
            setNullableString(ps, 9, old == null ? null : old.getGrade(), Types.CHAR);
            ps.setString(10, current.getGrade());
            setNullableString(ps, 11, old == null ? null : old.getResultStatus(), Types.VARCHAR);
            ps.setString(12, current.getResultStatus());
            ps.setString(13, actor);
            ps.setString(14, notes);
            ps.executeUpdate();
        }
    }

    private static void setNullableDecimal(PreparedStatement ps, int index, BigDecimal value) throws SQLException {
        if (value == null) ps.setNull(index, Types.DECIMAL);
        else ps.setBigDecimal(index, value);
    }

    private static void setNullableString(PreparedStatement ps, int index, String value, int type)
            throws SQLException {
        if (value == null) ps.setNull(index, type);
        else ps.setString(index, value);
    }

    private static void setOptionalPair(PreparedStatement ps, int index, String value) throws SQLException {
        if (isBlank(value)) {
            ps.setNull(index, Types.VARCHAR);
            ps.setNull(index + 1, Types.VARCHAR);
        } else {
            ps.setString(index, value);
            ps.setString(index + 1, value);
        }
    }

    private static String normalizeSearch(String search) {
        return isBlank(search) ? null : search.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static LocalDateTime localDateTime(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }

    private interface Transaction<T> {
        T run(Connection connection) throws SQLException;
    }

    private <T> T inTransaction(Transaction<T> work) throws SQLException {
        Connection conn = db.getConnection();
        boolean oldAutoCommit = conn.getAutoCommit();
        try {
            conn.setAutoCommit(false);
            T result = work.run(conn);
            conn.commit();
            return result;
        } catch (SQLException | RuntimeException e) {
            try {
                conn.rollback();
            } catch (SQLException rollbackError) {
                e.addSuppressed(rollbackError);
            }
            throw e;
        } finally {
            conn.setAutoCommit(oldAutoCommit);
        }
    }
}
