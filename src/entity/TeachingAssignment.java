package entity;

/**
 * Links a lecturer (Staff) to a course unit for a given year and semester.
 * Unique rule: staffId + courseCode + academicYear + semester.
 *
 * ENTITY LAYER RULES: this class only holds data and small calculations.
 * It never talks to the database (no SQL) and never draws Swing screens.
 * The Service classes create these objects and pass them to the GUI.
 */
public class TeachingAssignment {

    // ===== ATTRIBUTES (what the object knows) =====
    private int assignmentId;   // primary key
    private String staffId;   // foreign key -> Staff
    private String courseCode;   // foreign key -> CourseUnit
    private String academicYear;
    private String semester;

    // ===== CONSTRUCTOR (builds the object from raw database values) =====
    public TeachingAssignment(int assignmentId, String staffId, String courseCode, String academicYear, String semester) {
        this.assignmentId = assignmentId;
        this.staffId = staffId;
        this.courseCode = courseCode;
        this.academicYear = academicYear;
        this.semester = semester;
    }

    // ===== GETTERS AND SETTERS (read and change the attributes) =====
    public int getAssignmentId() { return assignmentId; }
    public void setAssignmentId(int assignmentId) { this.assignmentId = assignmentId; }

    public String getStaffId() { return staffId; }
    public void setStaffId(String staffId) { this.staffId = staffId; }

    public String getCourseCode() { return courseCode; }
    public void setCourseCode(String courseCode) { this.courseCode = courseCode; }

    public String getAcademicYear() { return academicYear; }
    public void setAcademicYear(String academicYear) { this.academicYear = academicYear; }

    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }

    @Override
    public String toString() {
        return "TeachingAssignment{" +
                "assignmentId=" + assignmentId +
                ", staffId=" + staffId +
                ", courseCode=" + courseCode +
                ", academicYear=" + academicYear +
                ", semester=" + semester +
                "}";
    }
}
