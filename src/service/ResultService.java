package service;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Results for students, lecturers and the Head of Department.
 * Tables used: results, courseunit, student, teachingassignment and studentregistration (new).
 * NOTE: the group's results table stores the final Grade only (no coursework/exam marks).
 * NOTE: some RegNO values in results have spaces in front, so queries use TRIM().
 */
public class ResultService {

    /** The grades a lecturer may choose from. */
    public static final List<String> GRADES = List.of("A", "B", "C", "D", "E");

    /** One line of a student's own results. */
    public static class ResultRow {
        public final String courseCode;
        public final String courseName;
        public final String grade;

        public ResultRow(String courseCode, String courseName, String grade) {
            this.courseCode = courseCode;
            this.courseName = courseName;
            this.grade = grade;
        }
    }

    /** One student in a lecturer's course unit (grade is null until it is entered). */
    public static class CourseResultRow {
        public final String regNo;
        public final String studentName;
        public final String grade;

        public CourseResultRow(String regNo, String studentName, String grade) {
            this.regNo = regNo;
            this.studentName = studentName;
            this.grade = grade;
        }
    }

    /** One line of the department results (read-only, for the Head of Department). */
    public static class DepartmentResultRow {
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

    /** All results for one student (the value stored in the student's RegNO column). */
    public List<ResultRow> viewResults(String regNo) throws SQLException {
        String sql = "SELECT r.UnitCode, cu.UnitName, r.Grade "
                + "FROM results r "
                + "JOIN courseunit cu ON cu.UnitCode = r.UnitCode "
                + "WHERE TRIM(r.RegNO) = TRIM(?) "
                + "ORDER BY r.UnitCode";
        List<ResultRow> rows = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, regNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new ResultRow(
                            rs.getString("UnitCode"),
                            rs.getString("UnitName"),
                            rs.getString("Grade")));
                }
            }
        }
        return rows;
    }

    /** The course units a lecturer is assigned to teach. */
    public List<Choice> viewAssignedUnits(String staffId) throws SQLException {
        String sql = "SELECT cu.UnitCode, cu.UnitName FROM teachingassignment ta "
                + "JOIN courseunit cu ON cu.UnitCode = ta.courseCode "
                + "WHERE ta.staffId = ? ORDER BY cu.UnitCode";
        List<Choice> units = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, staffId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    units.add(new Choice(rs.getString("UnitCode"),
                            rs.getString("UnitCode") + " - " + rs.getString("UnitName")));
                }
            }
        }
        return units;
    }

    /** Every student of a course unit with the grade entered so far (null if none). */
    public List<CourseResultRow> viewCourseResults(String unitCode) throws SQLException {
        String sql = "SELECT s.RegNO, s.FullName, "
                + "(SELECT r.Grade FROM results r WHERE TRIM(r.RegNO) = TRIM(s.RegNO) AND r.UnitCode = ? LIMIT 1) AS grade "
                + "FROM student s "
                + "WHERE s.Course IN (SELECT p.programmeName FROM programme p "
                + "JOIN department d ON d.DeptID = p.deptId "
                + "JOIN courseunit u ON u.Department = d.DeptName WHERE u.UnitCode = ?) "
                + "AND (s.Course = (SELECT cu.Course FROM courseunit cu WHERE cu.UnitCode = ?) "
                + "OR TRIM(s.RegNO) IN (SELECT TRIM(r2.RegNO) FROM results r2 WHERE r2.UnitCode = ?) "
                + "OR TRIM(s.RegNO) IN (SELECT TRIM(sr.studentNo) FROM studentregistration sr WHERE sr.courseCode = ?)) "
                + "ORDER BY s.RegNO";
        List<CourseResultRow> rows = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            for (int i = 1; i <= 5; i++) {
                ps.setString(i, unitCode);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new CourseResultRow(
                            rs.getString("RegNO"), rs.getString("FullName"), rs.getString("grade")));
                }
            }
        }
        return rows;
    }

    /**
     * Enters or edits one grade. Only a lecturer assigned to the course unit may do this.
     * There is deliberately no delete method (design plan FR-16).
     */
    public void saveGrade(String staffId, String regNo, String unitCode, String grade) throws SQLException {
        if (!GRADES.contains(grade)) {
            throw new IllegalArgumentException("Grade must be one of " + GRADES + ".");
        }
        try (PreparedStatement check = db.getConnection().prepareStatement(
                "SELECT 1 FROM teachingassignment WHERE staffId = ? AND courseCode = ?")) {
            check.setString(1, staffId);
            check.setString(2, unitCode);
            try (ResultSet rs = check.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("You are not assigned to this course unit.");
                }
            }
        }
        int updated;
        try (PreparedStatement update = db.getConnection().prepareStatement(
                "UPDATE results SET Grade = ? WHERE TRIM(RegNO) = TRIM(?) AND UnitCode = ?")) {
            update.setString(1, grade);
            update.setString(2, regNo);
            update.setString(3, unitCode);
            updated = update.executeUpdate();
        }
        if (updated == 0) {   // no grade yet: add a new row
            String insertSql = "INSERT INTO results (RegNO, Course, Department, Grade, UnitCode) "
                    + "SELECT s.RegNO, s.Course, cu.Department, ?, cu.UnitCode "
                    + "FROM student s, courseunit cu WHERE s.RegNO = ? AND cu.UnitCode = ?";
            try (PreparedStatement insert = db.getConnection().prepareStatement(insertSql)) {
                insert.setString(1, grade);
                insert.setString(2, regNo);
                insert.setString(3, unitCode);
                if (insert.executeUpdate() == 0) {
                    throw new IllegalArgumentException("Student or course unit not found.");
                }
            }
        }
    }

    /** All results of the course units that belong to a department (read-only view). */
    public List<DepartmentResultRow> viewDepartmentResults(String deptName) throws SQLException {
        String sql = "SELECT TRIM(r.RegNO) AS regNo, s.FullName, r.UnitCode, cu.UnitName, r.Grade "
                + "FROM results r JOIN courseunit cu ON cu.UnitCode = r.UnitCode "
                + "LEFT JOIN student s ON TRIM(s.RegNO) = TRIM(r.RegNO) "
                + "WHERE cu.Department = ? ORDER BY r.UnitCode, regNo";
        List<DepartmentResultRow> rows = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, deptName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new DepartmentResultRow(
                            rs.getString("regNo"), rs.getString("FullName"),
                            rs.getString("UnitCode"), rs.getString("UnitName"), rs.getString("Grade")));
                }
            }
        }
        return rows;
    }
}
