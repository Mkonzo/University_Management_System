package service;

/**
 * Which students belong to a course unit?
 * The group's database has no registration table, so a student counts as "taking" a unit when
 *   (a) the student's programme (student.Course) is the unit's programme (courseunit.Course), OR
 *   (b) the student already has a row for that unit in the results table.
 * Both ? placeholders must be filled with the same unit code.
 */
final class Eligibility {
    private Eligibility() { }

    static final String STUDENTS_FOR_UNIT =
            "SELECT s.RegNO, s.FullName FROM student s "
                    + "WHERE s.Course = (SELECT cu.Course FROM courseunit cu WHERE cu.UnitCode = ?) "
                    + "OR TRIM(s.RegNO) IN (SELECT TRIM(r.RegNO) FROM results r WHERE r.UnitCode = ?) "
                    + "ORDER BY s.RegNO";
}
