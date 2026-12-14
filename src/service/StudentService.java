package service;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

/** Student, programme, and course-registration operations for the University schema. */
public class StudentService {
    public static class StudentRow {
        public final String studentNo, regNo, name, programme;
        public StudentRow(String studentNo, String regNo, String name, String programme) {
            this.studentNo = studentNo; this.regNo = regNo; this.name = name; this.programme = programme;
        }
    }

    public static class StudentDetail {
        public final String studentNo, regNo, name, programme, departments, gender, nationality;
        public final LocalDate dateOfBirth;
        public StudentDetail(String studentNo, String regNo, String name, String programme, String departments,
                             String gender, String nationality, LocalDate dateOfBirth) {
            this.studentNo = studentNo; this.regNo = regNo; this.name = name; this.programme = programme;
            this.departments = departments; this.gender = gender; this.nationality = nationality;
            this.dateOfBirth = dateOfBirth;
        }
    }

    private final DatabaseConnection db;
    public StudentService(DatabaseConnection db) { this.db = db; }

    public List<StudentRow> viewDepartmentStudents(String deptName) throws SQLException {
        String sql = "SELECT s.StudentNo, s.RegistrationNo, s.FullName, p.ProgrammeName "
                + "FROM student s JOIN programme p ON p.ProgrammeID=s.ProgrammeID "
                + "JOIN department d ON d.DeptID=p.DeptID WHERE d.DeptName=? "
                + "ORDER BY s.RegistrationNo";
        List<StudentRow> rows = new ArrayList<>();
        try (PreparedStatement ps=db.getConnection().prepareStatement(sql)) {
            ps.setString(1,deptName); try(ResultSet rs=ps.executeQuery()) {
                while(rs.next()) rows.add(new StudentRow(rs.getString("StudentNo"),rs.getString("RegistrationNo"),
                        rs.getString("FullName"),rs.getString("ProgrammeName")));
            }
        }
        return rows;
    }

    public List<StudentDetail> viewAllStudents() throws SQLException {
        String sql="SELECT s.StudentNo,s.RegistrationNo,s.FullName,p.ProgrammeName,d.DeptName,s.Gender,"
                + "s.Nationality,s.DateOfBirth FROM student s JOIN programme p ON p.ProgrammeID=s.ProgrammeID "
                + "JOIN department d ON d.DeptID=p.DeptID ORDER BY s.RegistrationNo";
        List<StudentDetail> rows=new ArrayList<>();
        try(PreparedStatement ps=db.getConnection().prepareStatement(sql);ResultSet rs=ps.executeQuery()) {
            while(rs.next()) { Date dob=rs.getDate("DateOfBirth");
                rows.add(new StudentDetail(rs.getString("StudentNo"),rs.getString("RegistrationNo"),
                        rs.getString("FullName"),rs.getString("ProgrammeName"),rs.getString("DeptName"),
                        rs.getString("Gender"),rs.getString("Nationality"),dob==null?null:dob.toLocalDate()));
            }
        }
        return rows;
    }

    public List<String> listDepartments() throws SQLException {
        List<String> rows=new ArrayList<>();
        try(PreparedStatement ps=db.getConnection().prepareStatement("SELECT DeptName FROM department ORDER BY DeptName");
            ResultSet rs=ps.executeQuery()) { while(rs.next()) rows.add(rs.getString(1)); }
        return rows;
    }

    /** Counts dependent rows without deleting any result/history/account records. */
    public String describeRelatedRecords(String studentNo) throws SQLException {
        String sql="SELECT (SELECT COUNT(*) FROM useraccount ua WHERE ua.StudentNo=s.StudentNo) accounts,"
                + "(SELECT COUNT(*) FROM studentregistration sr WHERE sr.StudentNo=s.StudentNo) registrations,"
                + "(SELECT COUNT(*) FROM results r JOIN studentregistration sr ON sr.RegistrationID=r.RegistrationID "
                + "WHERE sr.StudentNo=s.StudentNo) results,"
                + "(SELECT COUNT(*) FROM complaint c JOIN studentregistration sr ON sr.RegistrationID=c.RegistrationID "
                + "WHERE sr.StudentNo=s.StudentNo) complaints,"
                + "(SELECT COUNT(*) FROM seatallocation sa WHERE sa.StudentNo=s.StudentNo) seats "
                + "FROM student s WHERE s.StudentNo=?";
        try(PreparedStatement ps=db.getConnection().prepareStatement(sql)) { ps.setString(1,studentNo);
            try(ResultSet rs=ps.executeQuery()) { if(!rs.next()) return "";
                return "login accounts: "+rs.getInt("accounts")+", registrations: "+rs.getInt("registrations")
                        +", results: "+rs.getInt("results")+", complaints: "+rs.getInt("complaints")
                        +", seats: "+rs.getInt("seats");
            }
        }
    }

    /** Retires a student while preserving registrations, results, history, and account rows. */
    public void deleteStudent(String studentNo) throws SQLException {
        Connection c=db.getConnection(); boolean auto=c.getAutoCommit();
        try { c.setAutoCommit(false);
            try(PreparedStatement p=c.prepareStatement("UPDATE student SET StudentStatus='WITHDRAWN' WHERE StudentNo=?")) {
                p.setString(1,studentNo); if(p.executeUpdate()==0) throw new IllegalStateException("That student no longer exists.");
            }
            try(PreparedStatement p=c.prepareStatement("UPDATE useraccount SET IsActive=FALSE WHERE StudentNo=?")) { p.setString(1,studentNo); p.executeUpdate(); }
            try(PreparedStatement p=c.prepareStatement("UPDATE studentregistration SET RegistrationStatus='DROPPED' "
                    +"WHERE StudentNo=? AND RegistrationStatus='REGISTERED'")) { p.setString(1,studentNo); p.executeUpdate(); }
            c.commit();
        } catch(SQLException|RuntimeException e) { c.rollback(); throw e; }
        finally { c.setAutoCommit(auto); }
    }

    public List<Choice> listProgrammeChoices() throws SQLException {
        return choices("SELECT p.ProgrammeID,CONCAT(p.ProgrammeName,'   (',d.DeptName,')') "
                +"FROM programme p JOIN department d ON d.DeptID=p.DeptID ORDER BY d.DeptName,p.ProgrammeName");
    }
    public List<Choice> listCourseUnitsForProgramme(String programmeId) throws SQLException {
        return choicesParam("SELECT cu.UnitCode,CONCAT(cu.UnitCode,' - ',cu.UnitName) FROM programme_courseunit pc "
                +"JOIN courseunit cu ON cu.UnitCode=pc.UnitCode WHERE pc.ProgrammeID=? ORDER BY cu.UnitCode",programmeId);
    }
    public List<Choice> listCourseUnitsForStudent(String studentNo) throws SQLException {
        return choicesParam("SELECT cu.UnitCode,CONCAT(cu.UnitCode,' - ',cu.UnitName) FROM student s "
                +"JOIN programme_courseunit pc ON pc.ProgrammeID=s.ProgrammeID JOIN courseunit cu ON cu.UnitCode=pc.UnitCode "
                +"WHERE s.StudentNo=? AND s.StudentStatus='ACTIVE' ORDER BY cu.UnitCode",studentNo);
    }
    public List<Choice> listCourseUnits() throws SQLException {
        return choices("SELECT UnitCode,CONCAT(UnitCode,' - ',UnitName) FROM courseunit ORDER BY UnitCode");
    }
    /** Choice ID is StudentNo; the visible label uses the institution-facing RegistrationNo. */
    public List<Choice> listStudents() throws SQLException {
        return choices("SELECT StudentNo,CONCAT(RegistrationNo,' - ',FullName) FROM student "
                +"WHERE StudentStatus='ACTIVE' ORDER BY RegistrationNo");
    }
    public List<Choice> viewRegisteredUnits(String studentNo) throws SQLException {
        String sql="SELECT sr.RegistrationID,CONCAT(sr.CourseCode,' - ',cu.UnitName,' (',sr.AcademicYear,', ',sr.Semester,')') "
                +"FROM studentregistration sr JOIN courseunit cu ON cu.UnitCode=sr.CourseCode "
                +"WHERE sr.StudentNo=? AND sr.RegistrationStatus IN ('REGISTERED','COMPLETED') "
                +"ORDER BY sr.AcademicYear DESC,sr.Semester,sr.CourseCode";
        return choicesParam(sql,studentNo);
    }

    /** The single RegNO entered in this legacy form is used as both student key and registration number. */
    public void registerStudent(String regNo,String fullName,LocalDate dateOfBirth,String gender,String nationality,
                                String programmeId,List<String> unitCodes) throws SQLException {
        registerStudent(regNo,fullName,dateOfBirth,gender,nationality,programmeId,unitCodes,defaultAcademicYear(),"Semester 1");
    }
    public void registerStudent(String regNo,String fullName,LocalDate dateOfBirth,String gender,String nationality,
                                String programmeId,List<String> unitCodes,String academicYear,String semester) throws SQLException {
        if(blank(regNo)) throw new IllegalArgumentException("Please enter the student number / registration number.");
        if(blank(fullName)) throw new IllegalArgumentException("Please enter the student's full name.");
        if(dateOfBirth==null) throw new IllegalArgumentException("Please enter the date of birth.");
        if(blank(programmeId)) throw new IllegalArgumentException("Please choose the programme.");
        Connection c=db.getConnection(); boolean auto=c.getAutoCommit(); String id=regNo.trim();
        try { c.setAutoCommit(false);
            try(PreparedStatement p=c.prepareStatement("INSERT INTO student (StudentNo,RegistrationNo,FullName,DateOfBirth,"
                    +"Nationality,Gender,ProgrammeID,AdmissionDate,StudentStatus) VALUES (?,?,?,?,?,?,?,CURRENT_DATE,'ACTIVE')")) {
                p.setString(1,id); p.setString(2,id); p.setString(3,fullName.trim()); p.setDate(4,Date.valueOf(dateOfBirth));
                if(blank(nationality)) p.setNull(5,java.sql.Types.VARCHAR); else p.setString(5,nationality.trim());
                p.setString(6,gender); p.setString(7,programmeId); p.executeUpdate();
            }
            insertRegistrations(c,id,programmeId,unitCodes,academicYear,semester); c.commit();
        } catch(SQLException e) { c.rollback(); if(e.getErrorCode()==1062) throw new IllegalStateException("A student with that student/registration number already exists."); throw e; }
        catch(RuntimeException e) { c.rollback(); throw e; }
        finally { c.setAutoCommit(auto); }
    }

    public void registerUnits(String studentNo,List<String> unitCodes) throws SQLException {
        registerUnits(studentNo,unitCodes,defaultAcademicYear(),"Semester 1");
    }
    public void registerUnits(String studentNo,List<String> unitCodes,String academicYear,String semester) throws SQLException {
        String programmeId;
        try(PreparedStatement p=db.getConnection().prepareStatement("SELECT ProgrammeID FROM student WHERE StudentNo=? AND StudentStatus='ACTIVE'")) {
            p.setString(1,studentNo); try(ResultSet rs=p.executeQuery()) { if(!rs.next()) throw new IllegalArgumentException("Active student was not found."); programmeId=rs.getString(1); }
        }
        Connection c=db.getConnection(); boolean auto=c.getAutoCommit();
        try { c.setAutoCommit(false); insertRegistrations(c,studentNo,programmeId,unitCodes,academicYear,semester); c.commit(); }
        catch(SQLException|RuntimeException e) { c.rollback(); throw e; }
        finally { c.setAutoCommit(auto); }
    }

    public void removeRegistration(String registrationId) throws SQLException {
        long id; try { id=Long.parseLong(registrationId); } catch(NumberFormatException e) { throw new IllegalArgumentException("Invalid registration selection."); }
        try(PreparedStatement p=db.getConnection().prepareStatement("UPDATE studentregistration SET RegistrationStatus='DROPPED' "
                +"WHERE RegistrationID=? AND RegistrationStatus='REGISTERED'")) { p.setLong(1,id); p.executeUpdate(); }
    }

    private void insertRegistrations(Connection c,String studentNo,String programmeId,List<String> units,String year,String semester) throws SQLException {
        if(units==null||units.isEmpty()) return;
        String check="SELECT 1 FROM student s JOIN programme_courseunit pc ON pc.ProgrammeID=s.ProgrammeID "
                +"WHERE s.StudentNo=? AND s.ProgrammeID=? AND pc.UnitCode=? AND s.StudentStatus='ACTIVE'";
        String insert="INSERT IGNORE INTO studentregistration (StudentNo,ProgrammeID,CourseCode,AcademicYear,Semester) VALUES (?,?,?,?,?)";
        try(PreparedStatement cp=c.prepareStatement(check);PreparedStatement ip=c.prepareStatement(insert)) {
            for(String unit:units) { cp.setString(1,studentNo);cp.setString(2,programmeId);cp.setString(3,unit);
                try(ResultSet rs=cp.executeQuery()) { if(!rs.next()) throw new IllegalArgumentException("Course unit "+unit+" is not offered by this student's programme."); }
                ip.setString(1,studentNo);ip.setString(2,programmeId);ip.setString(3,unit);ip.setString(4,year);ip.setString(5,semester);ip.addBatch();
            }
            ip.executeBatch();
        }
    }
    private List<Choice> choicesParam(String sql,String value) throws SQLException {
        List<Choice> rows=new ArrayList<>(); try(PreparedStatement p=db.getConnection().prepareStatement(sql)) { p.setString(1,value);
            try(ResultSet rs=p.executeQuery()) { while(rs.next()) rows.add(new Choice(rs.getString(1),rs.getString(2))); } } return rows;
    }
    private List<Choice> choices(String sql) throws SQLException {
        List<Choice> rows=new ArrayList<>();try(PreparedStatement p=db.getConnection().prepareStatement(sql);ResultSet rs=p.executeQuery()) {
            while(rs.next()) rows.add(new Choice(rs.getString(1),rs.getString(2))); } return rows;
    }
    public static String defaultAcademicYear() { int y=Year.now().getValue(); return y+"/"+(y+1); }
    private static boolean blank(String s) { return s==null||s.trim().isEmpty(); }
}
