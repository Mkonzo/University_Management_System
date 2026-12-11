package service;

/**
 * Which students belong to a course unit?
 * A student's department is the department of their programme (table "programme").
 * A student takes a unit only if the unit belongs to THEIR OWN department AND at least one is true:
 *   (a) the student's programme is the unit's programme (student.Course = courseunit.Course), OR
 *   (b) the student already has a row for that unit in the results table, OR
 *   (c) the student was registered for the unit (studentregistration table).
 * All four ? placeholders must be filled with the same unit code.
 */
final class Eligibility {
    private Eligibility() { }

    static final String STUDENTS_FOR_UNIT =
            "SELECT s.RegNO, s.FullName FROM student s "
                    + "WHERE s.Course IN (SELECT p.programmeName FROM programme p "
                    + "JOIN department d ON d.DeptID = p.deptId "
                    + "JOIN courseunit u ON u.Department = d.DeptName WHERE u.UnitCode = ?) "
                    + "AND (s.Course = (SELECT cu.Course FROM courseunit cu WHERE cu.UnitCode = ?) "
                    + "OR TRIM(s.RegNO) IN (SELECT TRIM(r.RegNO) FROM results r WHERE r.UnitCode = ?) "
                    + "OR TRIM(s.RegNO) IN (SELECT TRIM(sr.studentNo) FROM studentregistration sr WHERE sr.courseCode = ?)) "
                    + "ORDER BY s.RegNO";
}
