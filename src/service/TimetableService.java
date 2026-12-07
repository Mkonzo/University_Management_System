package service;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Exam timetable. Tables used: roomallocation, room, courseunit (and student/results for a student's own view).
 */
public class TimetableService {

    /** One line of the timetable. */
    public static class TimetableRow {
        public final String courseCode;
        public final String courseName;
        public final String roomName;
        public final String examiner;
        public final LocalDate date;
        public final LocalTime start;
        public final LocalTime end;

        public TimetableRow(String courseCode, String courseName, String roomName, String examiner,
                            LocalDate date, LocalTime start, LocalTime end) {
            this.courseCode = courseCode;
            this.courseName = courseName;
            this.roomName = roomName;
            this.examiner = examiner;
            this.date = date;
            this.start = start;
            this.end = end;
        }
    }

    private static final String BASE =
            "SELECT ra.CourseUnit AS code, cu.UnitName AS unitName, rm.RoomName AS roomName, "
                    + "ra.`Date` AS examDate, ra.StartTime AS startTime, ra.EndTime AS endTime, ra.Examiner AS examiner "
                    + "FROM roomallocation ra "
                    + "JOIN room rm ON rm.RoomID = ra.RoomID "
                    + "LEFT JOIN courseunit cu ON cu.UnitCode = ra.CourseUnit ";
    private static final String ORDER = " ORDER BY ra.`Date`, ra.StartTime";

    private final DatabaseConnection db;

    public TimetableService(DatabaseConnection db) {
        this.db = db;
    }

    /** The exams of the course units this student takes (see Eligibility for the rule). */
    public List<TimetableRow> viewStudentTimetable(String regNo) throws SQLException {
        String sql = BASE
                + "WHERE ra.CourseUnit IN ("
                + "SELECT cu2.UnitCode FROM courseunit cu2 WHERE cu2.Course = "
                + "(SELECT s.Course FROM student s WHERE TRIM(s.RegNO) = TRIM(?)) "
                + "UNION SELECT r.UnitCode FROM results r WHERE TRIM(r.RegNO) = TRIM(?))"
                + ORDER;
        return query(sql, regNo, regNo);
    }

    /** All exams (staff and administrators see the whole faculty timetable). */
    public List<TimetableRow> viewStaffTimetable() throws SQLException {
        return query(BASE + ORDER);
    }

    /** Exams of the course units that belong to one department (for the Head of Department). */
    public List<TimetableRow> viewDepartmentTimetable(String deptName) throws SQLException {
        return query(BASE + "WHERE cu.Department = ?" + ORDER, deptName);
    }

    private List<TimetableRow> query(String sql, String... params) throws SQLException {
        List<TimetableRow> rows = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setString(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date date = rs.getDate("examDate");
                    Time start = rs.getTime("startTime");
                    Time end = rs.getTime("endTime");
                    rows.add(new TimetableRow(
                            rs.getString("code"),
                            rs.getString("unitName"),
                            rs.getString("roomName"),
                            rs.getString("examiner"),
                            date == null ? null : date.toLocalDate(),
                            start == null ? null : start.toLocalTime(),
                            end == null ? null : end.toLocalTime()));
                }
            }
        }
        return rows;
    }
}
