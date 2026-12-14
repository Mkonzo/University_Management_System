package service;

import entity.Complaint;
import entity.UserAccount;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/** Complaint operations using the registration-based University schema. */
public class ComplaintService {

    private final DatabaseConnection db;

    public ComplaintService(DatabaseConnection db) {
        this.db = db;
    }

    /** A student may complain only about an approved result in their own registration. */
    public void submitComplaint(UserAccount student, long registrationId, String description)
            throws SQLException {
        String studentNo = requireStudent(student);
        if (registrationId <= 0) throw new IllegalArgumentException("Choose a registered course result.");
        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("Please describe the problem.");
        }
        String sql = "INSERT INTO complaint (RegistrationID, ComplaintDescription) "
                + "SELECT sr.RegistrationID, ? FROM studentregistration sr "
                + "JOIN results r ON r.RegistrationID = sr.RegistrationID "
                + "WHERE sr.RegistrationID = ? AND sr.StudentNo = ? "
                + "AND sr.RegistrationStatus IN ('REGISTERED', 'COMPLETED') "
                + "AND r.ResultStatus = 'APPROVED'";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, description.trim());
            ps.setLong(2, registrationId);
            ps.setString(3, studentNo);
            if (ps.executeUpdate() != 1) {
                throw new SecurityException("That approved result does not belong to your student account.");
            }
        }
    }

    /** Returns the lecturer assigned to the student's registration period, if any. */
    public String findConcernedLecturers(UserAccount student, long registrationId) throws SQLException {
        String studentNo = requireStudent(student);
        String sql = "SELECT st.FullName FROM studentregistration sr "
                + "JOIN teachingassignment ta ON ta.CourseCode = sr.CourseCode "
                + "AND ta.AcademicYear = sr.AcademicYear AND ta.Semester = sr.Semester "
                + "JOIN staff st ON st.StaffID = ta.StaffID "
                + "WHERE sr.RegistrationID = ? AND sr.StudentNo = ? ORDER BY st.FullName LIMIT 1";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setLong(1, registrationId);
            ps.setString(2, studentNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("FullName") : "(no lecturer assigned yet)";
            }
        }
    }

    /** Complaints belonging to the authenticated student, newest first. */
    public List<Complaint> viewComplaints(UserAccount student) throws SQLException {
        String studentNo = requireStudent(student);
        String sql = columns() + "JOIN studentregistration sr ON sr.RegistrationID = c.RegistrationID "
                + "WHERE sr.StudentNo = ? ORDER BY c.DateSubmitted DESC, c.ComplaintID DESC";
        return read(sql, studentNo);
    }

    /** Complaints for registrations in periods assigned to the authenticated lecturer. */
    public List<Complaint> viewComplaintsForStaff(UserAccount lecturer) throws SQLException {
        String staffId = requireLecturer(lecturer);
        String sql = columns() + "JOIN studentregistration sr ON sr.RegistrationID = c.RegistrationID "
                + "JOIN teachingassignment ta ON ta.CourseCode = sr.CourseCode "
                + "AND ta.AcademicYear = sr.AcademicYear AND ta.Semester = sr.Semester "
                + "WHERE ta.StaffID = ? ORDER BY c.DateSubmitted DESC, c.ComplaintID DESC";
        return read(sql, staffId);
    }

    /** Responds only if the lecturer is assigned to the registration's exact academic period. */
    public void respondToComplaint(UserAccount lecturer, long complaintId, String response, String status)
            throws SQLException {
        String staffId = requireLecturer(lecturer);
        if (!Complaint.isValidStatus(status)) {
            throw new IllegalArgumentException("Invalid complaint status: " + status);
        }
        String sql = "UPDATE complaint c JOIN studentregistration sr ON sr.RegistrationID = c.RegistrationID "
                + "JOIN teachingassignment ta ON ta.CourseCode = sr.CourseCode "
                + "AND ta.AcademicYear = sr.AcademicYear AND ta.Semester = sr.Semester "
                + "SET c.Response = ?, c.Status = ?, c.HandledBy = ?, c.RespondedAt = CURRENT_TIMESTAMP "
                + "WHERE c.ComplaintID = ? AND ta.StaffID = ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            String cleanResponse = response == null || response.trim().isEmpty() ? null : response.trim();
            ps.setString(1, cleanResponse);
            ps.setString(2, status);
            ps.setString(3, staffId);
            ps.setLong(4, complaintId);
            ps.setString(5, staffId);
            if (ps.executeUpdate() == 0) {
                throw new SecurityException("You are not assigned to the course unit and period of this complaint.");
            }
        }
    }

    private static String columns() {
        return "SELECT c.ComplaintID, c.RegistrationID, sr.StudentNo, sr.CourseCode, "
                + "c.ComplaintDescription, c.Response, c.Status, c.DateSubmitted FROM complaint c ";
    }

    private List<Complaint> read(String sql, String identity) throws SQLException {
        List<Complaint> rows = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, identity);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp submitted = rs.getTimestamp("DateSubmitted");
                    rows.add(new Complaint(rs.getLong("ComplaintID"), rs.getLong("RegistrationID"),
                            rs.getString("StudentNo"), rs.getString("CourseCode"),
                            rs.getString("ComplaintDescription"), rs.getString("Response"),
                            rs.getString("Status"), submitted == null ? null : submitted.toLocalDateTime().toLocalDate()));
                }
            }
        }
        return rows;
    }

    private static String requireStudent(UserAccount account) {
        if (account == null || !account.isActive() || !account.isStudent() || !account.hasValidLinks()) {
            throw new SecurityException("An active Student account is required for this complaint action.");
        }
        return account.getStudentNo();
    }

    private static String requireLecturer(UserAccount account) {
        if (account == null || !account.isActive() || !account.isStaff() || !account.hasValidLinks()) {
            throw new SecurityException("An active Staff account is required for this complaint action.");
        }
        return account.getStaffId();
    }
}
