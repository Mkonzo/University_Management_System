package entity;

import java.time.LocalDate;

/**
 * A student's complaint about a result for one course unit.
 * Status values: Pending, Under Review, Resolved.
 *
 * ENTITY LAYER RULES: this class only holds data and small calculations.
 * It never talks to the database (no SQL) and never draws Swing screens.
 * The Service classes create these objects and pass them to the GUI.
 */
public class Complaint {

    // ===== ATTRIBUTES (what the object knows) =====
    private long complaintId;   // BIGINT primary key
    private long registrationId; // registered course unit the complaint concerns
    private String studentNo;   // foreign key -> Student
    private String courseCode;   // foreign key -> CourseUnit
    private String complaintDescription;
    private String response;   // lecturer's reply (null until answered)
    private String status;   // Pending, Under Review or Resolved
    private LocalDate dateSubmitted;

    // ===== CONSTRUCTOR (builds the object from raw database values) =====
    public Complaint(long complaintId, long registrationId, String studentNo, String courseCode,
                     String complaintDescription, String response, String status, LocalDate dateSubmitted) {
        this.complaintId = complaintId;
        this.registrationId = registrationId;
        this.studentNo = studentNo;
        this.courseCode = courseCode;
        this.complaintDescription = complaintDescription;
        this.response = response;
        this.status = status;
        this.dateSubmitted = dateSubmitted;
    }

    // ===== GETTERS AND SETTERS (read and change the attributes) =====
    public long getComplaintId() { return complaintId; }
    public void setComplaintId(long complaintId) { this.complaintId = complaintId; }

    public long getRegistrationId() { return registrationId; }
    public void setRegistrationId(long registrationId) { this.registrationId = registrationId; }

    public String getStudentNo() { return studentNo; }
    public void setStudentNo(String studentNo) { this.studentNo = studentNo; }

    public String getCourseCode() { return courseCode; }
    public void setCourseCode(String courseCode) { this.courseCode = courseCode; }

    public String getComplaintDescription() { return complaintDescription; }
    public void setComplaintDescription(String complaintDescription) { this.complaintDescription = complaintDescription; }

    public String getResponse() { return response; }
    public void setResponse(String response) { this.response = response; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDate getDateSubmitted() { return dateSubmitted; }
    public void setDateSubmitted(LocalDate dateSubmitted) { this.dateSubmitted = dateSubmitted; }

    // ===== METHODS (what the object can do with its own data) =====
    public static final String PENDING = "Pending";
    public static final String UNDER_REVIEW = "Under Review";
    public static final String RESOLVED = "Resolved";

    /** Creates a brand-new complaint: status Pending, no response yet. */
    public Complaint(int complaintId, String studentNo, String courseCode,
                     String complaintDescription, LocalDate dateSubmitted) {
        this(complaintId, 0L, studentNo, courseCode, complaintDescription, null, PENDING, dateSubmitted);
    }

    /** True if the given text is one of the three allowed statuses. */
    public static boolean isValidStatus(String s) {
        return PENDING.equals(s) || UNDER_REVIEW.equals(s) || RESOLVED.equals(s);
    }

    /** Changes the status, but only to an allowed value. */
    public void updateStatus(String newStatus) {
        if (!isValidStatus(newStatus)) {
            throw new IllegalArgumentException("Invalid complaint status: " + newStatus);
        }
        this.status = newStatus;
    }

    @Override
    public String toString() {
        return "Complaint{" +
                "complaintId=" + complaintId +
                ", studentNo=" + studentNo +
                ", courseCode=" + courseCode +
                ", complaintDescription=" + complaintDescription +
                ", response=" + response +
                ", status=" + status +
                ", dateSubmitted=" + dateSubmitted +
                "}";
    }
}
