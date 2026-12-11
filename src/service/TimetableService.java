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

    /** One line of the HoD's room-allocation view. */
    public static class RoomUseRow {
        public final String roomName;
        public final int capacity;
        public final String courseCode;
        public final String courseName;
        public final LocalDate date;
        public final LocalTime start;
        public final LocalTime end;
        public final String examiner;

        public RoomUseRow(String roomName, int capacity, String courseCode, String courseName,
                          LocalDate date, LocalTime start, LocalTime end, String examiner) {
            this.roomName = roomName;
            this.capacity = capacity;
            this.courseCode = courseCode;
            this.courseName = courseName;
            this.date = date;
            this.start = start;
            this.end = end;
            this.examiner = examiner;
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

    /** The exams of the course units this student takes - only units of the student's own department. */
    public List<TimetableRow> viewStudentTimetable(String regNo) throws SQLException {
        String sql = BASE
                + "WHERE ra.CourseUnit IN (SELECT cu2.UnitCode FROM courseunit cu2 "
                + "WHERE cu2.Department = (SELECT d.DeptName FROM student s "
                + "JOIN programme p ON p.programmeName = s.Course "
                + "JOIN department d ON d.DeptID = p.deptId WHERE TRIM(s.RegNO) = TRIM(?)) "
                + "AND (cu2.Course = (SELECT s2.Course FROM student s2 WHERE TRIM(s2.RegNO) = TRIM(?)) "
                + "OR cu2.UnitCode IN (SELECT r.UnitCode FROM results r WHERE TRIM(r.RegNO) = TRIM(?)) "
                + "OR cu2.UnitCode IN (SELECT sr.courseCode FROM studentregistration sr WHERE TRIM(sr.studentNo) = TRIM(?))))"
                + ORDER;
        return query(sql, regNo, regNo, regNo, regNo);
    }

    /** All exams (staff and administrators see the whole faculty timetable). */
    public List<TimetableRow> viewStaffTimetable() throws SQLException {
        return query(BASE + ORDER);
    }

    /** Exams of the course units that belong to one department (for the Head of Department). */
    public List<TimetableRow> viewDepartmentTimetable(String deptName) throws SQLException {
        return query(BASE + "WHERE cu.Department = ?" + ORDER, deptName);
    }

    /** Which rooms are used by the course units of one department, and when. */
    public List<RoomUseRow> viewDepartmentRoomAllocation(String deptName) throws SQLException {
        String sql = "SELECT rm.RoomName, rm.Capacity, ra.CourseUnit, cu.UnitName, ra.`Date` AS examDate, "
                + "ra.StartTime AS startTime, ra.EndTime AS endTime, ra.Examiner "
                + "FROM roomallocation ra JOIN room rm ON rm.RoomID = ra.RoomID "
                + "JOIN courseunit cu ON cu.UnitCode = ra.CourseUnit "
                + "WHERE cu.Department = ? ORDER BY ra.`Date`, ra.StartTime";
        List<RoomUseRow> rows = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, deptName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date date = rs.getDate("examDate");
                    Time start = rs.getTime("startTime");
                    Time end = rs.getTime("endTime");
                    rows.add(new RoomUseRow(rs.getString("RoomName"), rs.getInt("Capacity"),
                            rs.getString("CourseUnit"), rs.getString("UnitName"),
                            date == null ? null : date.toLocalDate(),
                            start == null ? null : start.toLocalTime(),
                            end == null ? null : end.toLocalTime(),
                            rs.getString("Examiner")));
                }
            }
        }
        return rows;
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
