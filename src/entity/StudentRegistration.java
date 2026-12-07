package entity;

/**
 * Records that a student registered for a course unit in a year and semester.
 * Unique rule: studentNo + courseCode + academicYear + semester.
 *
 * ENTITY LAYER RULES: this class only holds data and small calculations.
 * It never talks to the database (no SQL) and never draws Swing screens.
 * The Service classes create these objects and pass them to the GUI.
 */
public class StudentRegistration {

    // ===== ATTRIBUTES (what the object knows) =====
    private int registrationId;   // primary key
    private String studentNo;   // foreign key -> Student
    private String courseCode;   // foreign key -> CourseUnit
    private String academicYear;
    private String semester;

    // ===== CONSTRUCTOR (builds the object from raw database values) =====
    public StudentRegistration(int registrationId, String studentNo, String courseCode, String academicYear, String semester) {
        this.registrationId = registrationId;
        this.studentNo = studentNo;
        this.courseCode = courseCode;
        this.academicYear = academicYear;
        this.semester = semester;
    }

    // ===== GETTERS AND SETTERS (read and change the attributes) =====
    public int getRegistrationId() { return registrationId; }
    public void setRegistrationId(int registrationId) { this.registrationId = registrationId; }

    public String getStudentNo() { return studentNo; }
    public void setStudentNo(String studentNo) { this.studentNo = studentNo; }

    public String getCourseCode() { return courseCode; }
    public void setCourseCode(String courseCode) { this.courseCode = courseCode; }

    public String getAcademicYear() { return academicYear; }
    public void setAcademicYear(String academicYear) { this.academicYear = academicYear; }

    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }

    @Override
    public String toString() {
        return "StudentRegistration{" +
                "registrationId=" + registrationId +
                ", studentNo=" + studentNo +
                ", courseCode=" + courseCode +
                ", academicYear=" + academicYear +
                ", semester=" + semester +
                "}";
    }
}
