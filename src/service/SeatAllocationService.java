package service;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Gives every student of an exam one seat in the room(s) allocated to that exam.
 * Tables used: seatallocation (new), roomallocation, room, student, results, courseunit.
 */
public class SeatAllocationService {

    // ---------- small data holders ----------

    public static class SeatRow {
        public final String courseCode;
        public final String courseName;
        public final String studentNo;
        public final String studentName;
        public final String roomName;
        public final String seatNumber;
        public final LocalDate date;
        public final LocalTime start;

        public SeatRow(String courseCode, String courseName, String studentNo, String studentName,
                       String roomName, String seatNumber, LocalDate date, LocalTime start) {
            this.courseCode = courseCode;
            this.courseName = courseName;
            this.studentNo = studentNo;
            this.studentName = studentName;
            this.roomName = roomName;
            this.seatNumber = seatNumber;
            this.date = date;
            this.start = start;
        }
    }

    /** A room used by an exam, with its number of seats. */
    public static class RoomSlot {
        public final String roomId;
        public final int capacity;

        public RoomSlot(String roomId, int capacity) {
            this.roomId = roomId;
            this.capacity = capacity;
        }
    }

    /** One planned seat: this student sits in this room at this seat. */
    public static class Assignment {
        public final String studentNo;
        public final String roomId;
        public final String seatNumber;

        public Assignment(String studentNo, String roomId, String seatNumber) {
            this.studentNo = studentNo;
            this.roomId = roomId;
            this.seatNumber = seatNumber;
        }
    }

    // ---------- the seating rule (pure logic, no database) ----------

    /** The text in front of the seat number. Change "SEAT" to "S" if you want S001, S002 ... instead. */
    private static final String SEAT_PREFIX = "SEAT";

    /** Seat labels go SEAT001, SEAT002, SEAT003 ... (numbering starts again in each room). */
    public static String seatLabel(int index) {
        return String.format("%s%03d", SEAT_PREFIX, index + 1);
    }

    /**
     * Fills the first room completely, then the next, and so on, in the order of the student list.
     * @throws IllegalStateException if there are more students than seats
     */
    public static List<Assignment> planSeats(List<RoomSlot> rooms, List<String> students) {
        int totalSeats = 0;
        for (RoomSlot room : rooms) {
            totalSeats += room.capacity;
        }
        if (students.size() > totalSeats) {
            throw new IllegalStateException("Not enough seats: " + students.size()
                    + " students but only " + totalSeats + " seats in the allocated room(s).");
        }
        List<Assignment> plan = new ArrayList<>();
        int next = 0;
        for (RoomSlot room : rooms) {
            for (int seat = 0; seat < room.capacity && next < students.size(); seat++) {
                plan.add(new Assignment(students.get(next++), room.roomId, seatLabel(seat)));
            }
        }
        return plan;
    }

    // ---------- database work ----------

    private static final String SEATS_BASE =
            "SELECT sa.courseCode, cu.UnitName, sa.studentNo, st.FullName, rm.RoomName, sa.seatNumber, "
                    + "ra.`Date` AS examDate, ra.StartTime AS startTime "
                    + "FROM seatallocation sa "
                    + "JOIN student st ON st.RegNO = sa.studentNo "
                    + "JOIN room rm ON rm.RoomID = sa.roomId "
                    + "JOIN courseunit cu ON cu.UnitCode = sa.courseCode "
                    + "LEFT JOIN roomallocation ra ON ra.RoomID = sa.roomId AND ra.CourseUnit = sa.courseCode ";

    private final DatabaseConnection db;

    public SeatAllocationService(DatabaseConnection db) {
        this.db = db;
    }

    /** The exams the administrator can allocate seats for (every course unit that has a room). */
    public List<Choice> listExams() throws SQLException {
        String sql = "SELECT ra.CourseUnit, cu.UnitName, MIN(ra.`Date`) AS firstDate "
                + "FROM roomallocation ra LEFT JOIN courseunit cu ON cu.UnitCode = ra.CourseUnit "
                + "GROUP BY ra.CourseUnit, cu.UnitName ORDER BY firstDate, ra.CourseUnit";
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
        List<Choice> exams = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Date date = rs.getDate("firstDate");
                String name = rs.getString("UnitName") == null ? "" : " - " + rs.getString("UnitName");
                String when = date == null ? "" : "  (" + date.toLocalDate().format(fmt) + ")";
                exams.add(new Choice(rs.getString("CourseUnit"), rs.getString("CourseUnit") + name + when));
            }
        }
        return exams;
    }

    /** Total seats in the room(s) allocated to this exam. */
    public int checkRoomCapacity(String courseCode) throws SQLException {
        int total = 0;
        for (RoomSlot room : loadRooms(db.getConnection(), courseCode)) {
            total += room.capacity;
        }
        return total;
    }

    /** How many students sit this exam. */
    public int countStudents(String courseCode) throws SQLException {
        return loadStudents(db.getConnection(), courseCode).size();
    }

    /** Works out the seating and saves it (replacing any earlier seating of this exam). */
    public List<SeatRow> allocateSeats(String courseCode) throws SQLException {
        Connection conn = db.getConnection();
        List<RoomSlot> rooms = loadRooms(conn, courseCode);
        if (rooms.isEmpty()) {
            throw new IllegalStateException("No room has been allocated to this exam yet.");
        }
        List<String> students = loadStudents(conn, courseCode);
        if (students.isEmpty()) {
            throw new IllegalStateException("No students were found for this course unit.");
        }
        List<Assignment> plan = planSeats(rooms, students);

        boolean oldAutoCommit = conn.getAutoCommit();
        try {
            conn.setAutoCommit(false);
            try (PreparedStatement delete = conn.prepareStatement(
                    "DELETE FROM seatallocation WHERE courseCode = ?")) {
                delete.setString(1, courseCode);
                delete.executeUpdate();
            }
            try (PreparedStatement insert = conn.prepareStatement(
                    "INSERT INTO seatallocation (studentNo, courseCode, roomId, seatNumber) VALUES (?, ?, ?, ?)")) {
                for (Assignment a : plan) {
                    insert.setString(1, a.studentNo);
                    insert.setString(2, courseCode);
                    insert.setString(3, a.roomId);
                    insert.setString(4, a.seatNumber);
                    insert.addBatch();
                }
                insert.executeBatch();
            }
            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(oldAutoCommit);
        }
        return viewAllocation(courseCode);
    }

    /** The saved seating of one exam (for the administrator). */
    public List<SeatRow> viewAllocation(String courseCode) throws SQLException {
        String sql = SEATS_BASE + "WHERE sa.courseCode = ? "
                + "ORDER BY rm.RoomName, LENGTH(sa.seatNumber), sa.seatNumber";
        return readSeats(sql, courseCode);
    }

    /** The seats of one student (for the student's dashboard). */
    public List<SeatRow> viewSeatAllocation(String studentNo) throws SQLException {
        return readSeats(SEATS_BASE + "WHERE sa.studentNo = ? ORDER BY ra.`Date`, sa.courseCode", studentNo);
    }

    // ---------- private helpers ----------

    private List<SeatRow> readSeats(String sql, String param) throws SQLException {
        List<SeatRow> rows = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date date = rs.getDate("examDate");
                    Time start = rs.getTime("startTime");
                    rows.add(new SeatRow(
                            rs.getString("courseCode"),
                            rs.getString("UnitName"),
                            rs.getString("studentNo"),
                            rs.getString("FullName"),
                            rs.getString("RoomName"),
                            rs.getString("seatNumber"),
                            date == null ? null : date.toLocalDate(),
                            start == null ? null : start.toLocalTime()));
                }
            }
        }
        return rows;
    }

    private List<RoomSlot> loadRooms(Connection conn, String courseCode) throws SQLException {
        String sql = "SELECT ra.RoomID, rm.Capacity FROM roomallocation ra "
                + "JOIN room rm ON rm.RoomID = ra.RoomID WHERE ra.CourseUnit = ? ORDER BY ra.RoomID";
        List<RoomSlot> rooms = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, courseCode);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rooms.add(new RoomSlot(rs.getString("RoomID"), rs.getInt("Capacity")));
                }
            }
        }
        return rooms;
    }

    private List<String> loadStudents(Connection conn, String courseCode) throws SQLException {
        List<String> students = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(Eligibility.STUDENTS_FOR_UNIT)) {
            for (int i = 1; i <= 4; i++) {
                ps.setString(i, courseCode);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    students.add(rs.getString("RegNO"));
                }
            }
        }
        return students;
    }
}
