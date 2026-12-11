package service;

import entity.Complaint;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Complaints about results. Tables used: complaint, teachingassignment (new). */
public class ComplaintService {

    private static final String COLUMNS =
            "SELECT c.complaintId, c.studentNo, c.courseCode, c.complaintDescription, c.response, "
                    + "c.status, c.dateSubmitted FROM complaint c ";

    private final DatabaseConnection db;

    public ComplaintService(DatabaseConnection db) {
        this.db = db;
    }

    /** Saves a new complaint with status Pending. */
    public void submitComplaint(String studentNo, String courseCode, String description)
            throws SQLException {
        if (courseCode == null || courseCode.isEmpty()) {
            throw new IllegalArgumentException("Please choose a course unit.");
        }
        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("Please describe the problem.");
        }
        String sql = "INSERT INTO complaint (studentNo, courseCode, complaintDescription, status, dateSubmitted) "
                + "VALUES (?, ?, ?, 'Pending', ?)";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, studentNo);
            ps.setString(2, courseCode);
            ps.setString(3, description.trim());
            ps.setDate(4, Date.valueOf(LocalDate.now()));
            ps.executeUpdate();
        }
    }

    /**
     * The ONE lecturer concerned with a course unit: the lecturer assigned to it
     * (if several are assigned, the one named as the exam's examiner comes first).
     * If nobody is assigned, the examiner named in the room allocation is used.
     */
    public String findConcernedLecturers(String courseCode) throws SQLException {
        String assigned = "SELECT st.FullName FROM teachingassignment ta "
                + "JOIN staff st ON st.StaffID = ta.staffId "
                + "LEFT JOIN roomallocation ra ON ra.CourseUnit = ta.courseCode AND ra.Examiner = st.FullName "
                + "WHERE ta.courseCode = ? ORDER BY (ra.Examiner IS NOT NULL) DESC, st.FullName LIMIT 1";
        try (PreparedStatement ps = db.getConnection().prepareStatement(assigned)) {
            ps.setString(1, courseCode);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString(1).trim();
                }
            }
        }
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT Examiner FROM roomallocation WHERE CourseUnit = ? LIMIT 1")) {
            ps.setString(1, courseCode);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getString(1) != null && !rs.getString(1).trim().isEmpty()) {
                    return rs.getString(1).trim();
                }
            }
        }
        return "(no lecturer assigned yet)";
    }

    /** All complaints made by one student, newest first. */
    public List<Complaint> viewComplaints(String studentNo) throws SQLException {
        return read(COLUMNS + "WHERE c.studentNo = ? ORDER BY c.dateSubmitted DESC, c.complaintId DESC", studentNo);
    }

    /** Complaints about the course units a lecturer is assigned to. */
    public List<Complaint> viewComplaintsForStaff(String staffId) throws SQLException {
        return read(COLUMNS + "WHERE c.courseCode IN "
                + "(SELECT ta.courseCode FROM teachingassignment ta WHERE ta.staffId = ?) "
                + "ORDER BY c.dateSubmitted DESC, c.complaintId DESC", staffId);
    }

    /** A lecturer writes a response and sets the status (only for their own course units). */
    public void respondToComplaint(String staffId, int complaintId, String response, String status)
            throws SQLException {
        if (!Complaint.isValidStatus(status)) {
            throw new IllegalArgumentException("Invalid status: " + status);
        }
        String sql = "UPDATE complaint SET response = ?, status = ? WHERE complaintId = ? AND courseCode IN "
                + "(SELECT ta.courseCode FROM teachingassignment ta WHERE ta.staffId = ?)";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, response == null || response.trim().isEmpty() ? null : response.trim());
            ps.setString(2, status);
            ps.setInt(3, complaintId);
            ps.setString(4, staffId);
            if (ps.executeUpdate() == 0) {
                throw new IllegalStateException("You are not assigned to the course unit of this complaint.");
            }
        }
    }

    private List<Complaint> read(String sql, String param) throws SQLException {
        List<Complaint> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date submitted = rs.getDate("dateSubmitted");
                    list.add(new Complaint(
                            rs.getInt("complaintId"),
                            rs.getString("studentNo"),
                            rs.getString("courseCode"),
                            rs.getString("complaintDescription"),
                            rs.getString("response"),
                            rs.getString("status"),
                            submitted == null ? null : submitted.toLocalDate()));
                }
            }
        }
        return list;
    }
}
