package service;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * The administrator registers students and registers them for course units.
 * Tables used: student (group's table), studentregistration (new), courseunit.
 */
public class StudentService {

    private final DatabaseConnection db;

    public StudentService(DatabaseConnection db) {
        this.db = db;
    }

    /** The programmes already in use (e.g. "Computer Science"), for the programme drop-down. */
    public List<String> listProgrammes() throws SQLException {
        List<String> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT Course FROM courseunit UNION SELECT Course FROM student ORDER BY Course");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString(1));
            }
        }
        return list;
    }

    public List<Choice> listCourseUnits() throws SQLException {
        return choices("SELECT UnitCode, CONCAT(UnitCode, ' - ', UnitName) FROM courseunit ORDER BY UnitCode");
    }

    public List<Choice> listStudents() throws SQLException {
        return choices("SELECT RegNO, CONCAT(RegNO, ' - ', FullName) FROM student ORDER BY RegNO");
    }

    /** The course units a student was registered for (not including the automatic ones). */
    public List<Choice> viewRegisteredUnits(String regNo) throws SQLException {
        String sql = "SELECT sr.courseCode, CONCAT(sr.courseCode, ' - ', cu.UnitName) FROM studentregistration sr "
                + "JOIN courseunit cu ON cu.UnitCode = sr.courseCode WHERE sr.studentNo = ? ORDER BY sr.courseCode";
        List<Choice> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, regNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Choice(rs.getString(1), rs.getString(2)));
                }
            }
        }
        return list;
    }

    /**
     * Saves a new student and registers them for the chosen course units, all or nothing.
     * The group's student table needs a SeatNO, so it is saved empty - seats are given later
     * by the Seat Allocation tab.
     */
    public void registerStudent(String regNo, String fullName, LocalDate dateOfBirth, String gender,
                                String nationality, String programme, List<String> unitCodes)
            throws SQLException {
        if (regNo == null || regNo.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter the RegNO.");
        }
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter the student's full name.");
        }
        if (dateOfBirth == null) {
            throw new IllegalArgumentException("Please enter the date of birth.");
        }
        if (programme == null || programme.trim().isEmpty()) {
            throw new IllegalArgumentException("Please choose or type the programme.");
        }
        Connection conn = db.getConnection();
        boolean oldAutoCommit = conn.getAutoCommit();
        try {
            conn.setAutoCommit(false);
            String sql = "INSERT INTO student (RegNO, FullName, DateOfBirth, Nationality, Gender, Course, SeatNO) "
                    + "VALUES (?, ?, ?, ?, ?, ?, '')";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, regNo.trim());
                ps.setString(2, fullName.trim());
                ps.setDate(3, Date.valueOf(dateOfBirth));
                if (nationality == null || nationality.trim().isEmpty()) {
                    ps.setNull(4, Types.VARCHAR);
                } else {
                    ps.setString(4, nationality.trim());
                }
                ps.setString(5, gender);
                ps.setString(6, programme.trim());
                ps.executeUpdate();
            }
            insertRegistrations(conn, regNo.trim(), unitCodes);
            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            if (e.getErrorCode() == 1062) {   // duplicate primary key
                throw new IllegalStateException("A student with RegNO " + regNo.trim() + " already exists.");
            }
            throw e;
        } finally {
            conn.setAutoCommit(oldAutoCommit);
        }
    }

    /** Registers an existing student for more course units (already registered ones are skipped). */
    public void registerUnits(String regNo, List<String> unitCodes) throws SQLException {
        insertRegistrations(db.getConnection(), regNo, unitCodes);
    }

    public void removeRegistration(String regNo, String unitCode) throws SQLException {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "DELETE FROM studentregistration WHERE studentNo = ? AND courseCode = ?")) {
            ps.setString(1, regNo);
            ps.setString(2, unitCode);
            ps.executeUpdate();
        }
    }

    // ---------- private helpers ----------

    private void insertRegistrations(Connection conn, String regNo, List<String> unitCodes) throws SQLException {
        if (unitCodes == null || unitCodes.isEmpty()) return;
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT IGNORE INTO studentregistration (studentNo, courseCode) VALUES (?, ?)")) {
            for (String code : unitCodes) {
                ps.setString(1, regNo);
                ps.setString(2, code);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private List<Choice> choices(String sql) throws SQLException {
        List<Choice> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Choice(rs.getString(1), rs.getString(2)));
            }
        }
        return list;
    }
}
