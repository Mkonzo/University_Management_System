package service;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;

/**
 * Decides which lecturer teaches which course unit ("the papers they teach").
 * Used by the ADMINISTRATOR (deptName = null means all departments).
 * Tables: teachingassignment, staff, courseunit, department.
 */
public class TeachingAssignmentService {

    /** One lecturer-to-course-unit assignment. */
    public static class AssignmentRow {
        public final long assignmentId;
        public final String staffId;
        public final String staffName;
        public final String courseCode;
        public final String courseName;
        public final String academicYear;
        public final String semester;

        public AssignmentRow(long assignmentId, String staffId, String staffName,
                             String courseCode, String courseName, String academicYear, String semester) {
            this.assignmentId = assignmentId;
            this.staffId = staffId;
            this.staffName = staffName;
            this.courseCode = courseCode;
            this.courseName = courseName;
            this.academicYear = academicYear;
            this.semester = semester;
        }
    }

    private final DatabaseConnection db;

    public TeachingAssignmentService(DatabaseConnection db) {
        this.db = db;
    }

    /** The name of the department a staff member belongs to (null if none). */
    public String getDepartmentName(String staffId) throws SQLException {
        String sql = "SELECT d.DeptName FROM staff st JOIN department d ON d.DeptID = st.DeptID WHERE st.StaffID = ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, staffId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    /** deptName == null shows the assignments of every department. */
    public List<AssignmentRow> viewAssignments(String deptName) throws SQLException {
        String sql = "SELECT ta.AssignmentID, st.StaffID, st.FullName, ta.CourseCode, cu.UnitName, ta.AcademicYear, ta.Semester "
                + "FROM teachingassignment ta "
                + "JOIN staff st ON st.StaffID = ta.staffId "
                + "JOIN courseunit cu ON cu.UnitCode = ta.courseCode "
                + "WHERE (? IS NULL OR cu.HomeDeptID=(SELECT DeptID FROM department WHERE DeptName=?)) "
                + "ORDER BY cu.UnitCode, ta.AcademicYear DESC, ta.Semester, st.FullName";
        List<AssignmentRow> rows = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, deptName);
            ps.setString(2, deptName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new AssignmentRow(rs.getLong("AssignmentID"), rs.getString("StaffID"),
                            rs.getString("FullName"), rs.getString("CourseCode"), rs.getString("UnitName"),
                            rs.getString("AcademicYear"), rs.getString("Semester")));
                }
            }
        }
        return rows;
    }

    public List<Choice> listDepartmentStaff(String deptName) throws SQLException {
        String sql = "SELECT st.StaffID, st.FullName FROM staff st LEFT JOIN department d ON d.DeptID = st.DeptID "
                + "WHERE (? IS NULL OR d.DeptName = ?) ORDER BY st.FullName";
        return choices(sql, deptName);
    }

    public List<Choice> listDepartmentUnits(String deptName) throws SQLException {
        String sql = "SELECT cu.UnitCode, CONCAT(cu.UnitCode, ' - ', cu.UnitName) FROM courseunit cu "
                + "WHERE (? IS NULL OR cu.HomeDeptID=(SELECT DeptID FROM department WHERE DeptName=?)) ORDER BY cu.UnitCode";
        return choices(sql, deptName);
    }

    /** Assigns a lecturer to a course unit (when deptName is given, both must belong to that department). */
    public void assignLecturer(String deptName, String staffId, String courseCode,
                               String academicYear, String semester) throws SQLException {
        String sql = "INSERT INTO teachingassignment (StaffID,CourseCode,AcademicYear,Semester) "
                + "SELECT st.StaffID,cu.UnitCode,?,? FROM staff st JOIN courseunit cu ON cu.UnitCode=? "
                + "WHERE st.StaffID=? AND (? IS NULL OR (st.DeptID=cu.HomeDeptID AND st.DeptID="
                + "(SELECT DeptID FROM department WHERE DeptName=?)))";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, academicYear);
            ps.setString(2, semester);
            ps.setString(3, courseCode);
            ps.setString(4, staffId);
            ps.setString(5, deptName);
            ps.setString(6, deptName);
            if (ps.executeUpdate() == 0) {
                throw new IllegalArgumentException("The lecturer and the course unit must both belong to the department.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalStateException("This lecturer is already assigned to that course unit.");
        }
    }

    /** Removes an assignment. */
    public void removeAssignment(String deptName, long assignmentId) throws SQLException {
        String sql = "DELETE ta FROM teachingassignment ta "
                + "JOIN courseunit cu ON cu.UnitCode = ta.courseCode "
                + "WHERE ta.AssignmentID = ? AND (? IS NULL OR cu.HomeDeptID=(SELECT DeptID FROM department WHERE DeptName=?))";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setLong(1, assignmentId);
            ps.setString(2, deptName);
            ps.setString(3, deptName);
            ps.executeUpdate();
        }
    }

    private List<Choice> choices(String sql, String param) throws SQLException {
        List<Choice> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, param);
            ps.setString(2, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Choice(rs.getString(1), rs.getString(2)));
                }
            }
        }
        return list;
    }
}
