package service;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;

/** The Head of Department assigns lecturers to course units. Tables: teachingassignment, staff, courseunit, department. */
public class TeachingAssignmentService {

    /** One lecturer-to-course-unit assignment. */
    public static class AssignmentRow {
        public final int assignmentId;
        public final String staffId;
        public final String staffName;
        public final String courseCode;
        public final String courseName;

        public AssignmentRow(int assignmentId, String staffId, String staffName,
                             String courseCode, String courseName) {
            this.assignmentId = assignmentId;
            this.staffId = staffId;
            this.staffName = staffName;
            this.courseCode = courseCode;
            this.courseName = courseName;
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

    public List<AssignmentRow> viewAssignments(String deptName) throws SQLException {
        String sql = "SELECT ta.assignmentId, st.StaffID, st.FullName, ta.courseCode, cu.UnitName "
                + "FROM teachingassignment ta "
                + "JOIN staff st ON st.StaffID = ta.staffId "
                + "JOIN courseunit cu ON cu.UnitCode = ta.courseCode "
                + "WHERE cu.Department = ? ORDER BY cu.UnitCode, st.FullName";
        List<AssignmentRow> rows = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, deptName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new AssignmentRow(rs.getInt("assignmentId"), rs.getString("StaffID"),
                            rs.getString("FullName"), rs.getString("courseCode"), rs.getString("UnitName")));
                }
            }
        }
        return rows;
    }

    public List<Choice> listDepartmentStaff(String deptName) throws SQLException {
        String sql = "SELECT st.StaffID, st.FullName FROM staff st JOIN department d ON d.DeptID = st.DeptID "
                + "WHERE d.DeptName = ? ORDER BY st.FullName";
        return choices(sql, deptName);
    }

    public List<Choice> listDepartmentUnits(String deptName) throws SQLException {
        String sql = "SELECT UnitCode, CONCAT(UnitCode, ' - ', UnitName) FROM courseunit "
                + "WHERE Department = ? ORDER BY UnitCode";
        return choices(sql, deptName);
    }

    /** Assigns a lecturer of the department to a course unit of the department. */
    public void assignLecturer(String deptName, String staffId, String courseCode) throws SQLException {
        String sql = "INSERT INTO teachingassignment (staffId, courseCode) "
                + "SELECT st.StaffID, cu.UnitCode FROM staff st "
                + "JOIN department d ON d.DeptID = st.DeptID, courseunit cu "
                + "WHERE st.StaffID = ? AND cu.UnitCode = ? AND d.DeptName = ? AND cu.Department = ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, staffId);
            ps.setString(2, courseCode);
            ps.setString(3, deptName);
            ps.setString(4, deptName);
            if (ps.executeUpdate() == 0) {
                throw new IllegalArgumentException("The lecturer and the course unit must both belong to your department.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalStateException("This lecturer is already assigned to that course unit.");
        }
    }

    /** Removes an assignment (only if the course unit belongs to the department). */
    public void removeAssignment(String deptName, int assignmentId) throws SQLException {
        String sql = "DELETE ta FROM teachingassignment ta "
                + "JOIN courseunit cu ON cu.UnitCode = ta.courseCode "
                + "WHERE ta.assignmentId = ? AND cu.Department = ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setInt(1, assignmentId);
            ps.setString(2, deptName);
            ps.executeUpdate();
        }
    }

    private List<Choice> choices(String sql, String param) throws SQLException {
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
}
