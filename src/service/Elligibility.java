package service;

/** Registration-backed eligible students for an assessment's course and academic period. */
final class Eligibility {
    private Eligibility() { }

    static final String STUDENTS_FOR_ASSESSMENT =
            "SELECT DISTINCT s.StudentNo FROM roomallocation ra "
                    + "JOIN studentregistration sr ON sr.CourseCode=ra.CourseUnit "
                    + "AND sr.AcademicYear=ra.AcademicYear AND sr.Semester=ra.Semester "
                    + "JOIN student s ON s.StudentNo=sr.StudentNo "
                    + "WHERE ra.AssessmentKey=? AND sr.RegistrationStatus IN ('REGISTERED','COMPLETED') "
                    + "AND s.StudentStatus='ACTIVE' ORDER BY s.StudentNo";
}
