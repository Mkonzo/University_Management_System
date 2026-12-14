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

/** Read-only views of room allocations using the AssessmentDate/ExaminerStaffID schema. */
public class TimetableService {
    public static class TimetableRow {
        public final String courseCode, courseName, roomName, examiner;
        public final LocalDate date;
        public final LocalTime start, end;
        public TimetableRow(String courseCode,String courseName,String roomName,String examiner,
                            LocalDate date,LocalTime start,LocalTime end) {
            this.courseCode=courseCode;this.courseName=courseName;this.roomName=roomName;this.examiner=examiner;
            this.date=date;this.start=start;this.end=end;
        }
    }
    public static class RoomUseRow {
        public final String roomName,courseCode,courseName,examiner;
        public final int capacity;
        public final LocalDate date;
        public final LocalTime start,end;
        public RoomUseRow(String roomName,int capacity,String courseCode,String courseName,LocalDate date,
                          LocalTime start,LocalTime end,String examiner) {
            this.roomName=roomName;this.capacity=capacity;this.courseCode=courseCode;this.courseName=courseName;
            this.date=date;this.start=start;this.end=end;this.examiner=examiner;
        }
    }

    private static final String BASE="SELECT ra.CourseUnit AS code,cu.UnitName AS unitName,rm.RoomName AS roomName,"
            +"ex.FullName AS examiner,ra.AssessmentDate AS examDate,ra.StartTime AS startTime,ra.EndTime AS endTime "
            +"FROM roomallocation ra JOIN room rm ON rm.RoomID=ra.RoomID "
            +"JOIN courseunit cu ON cu.UnitCode=ra.CourseUnit LEFT JOIN staff ex ON ex.StaffID=ra.ExaminerStaffID ";
    private static final String ORDER=" ORDER BY ra.AssessmentDate,ra.StartTime,ra.RoomID";
    private final DatabaseConnection db;
    public TimetableService(DatabaseConnection db) { this.db=db; }

    public List<TimetableRow> viewStudentTimetable(String studentNo) throws SQLException {
        String sql=BASE+"WHERE EXISTS (SELECT 1 FROM studentregistration sr WHERE sr.StudentNo=? "
                +"AND sr.CourseCode=ra.CourseUnit AND sr.AcademicYear=ra.AcademicYear AND sr.Semester=ra.Semester "
                +"AND sr.RegistrationStatus IN ('REGISTERED','COMPLETED'))"+ORDER;
        return query(sql,studentNo);
    }
    public List<TimetableRow> viewStaffTimetable() throws SQLException { return query(BASE+ORDER); }
    public List<TimetableRow> viewDepartmentTimetable(String deptName) throws SQLException {
        return query(BASE+"JOIN department d ON d.DeptID=cu.HomeDeptID WHERE d.DeptName=?"+ORDER,deptName);
    }
    public List<RoomUseRow> viewDepartmentRoomAllocation(String deptName) throws SQLException {
        String sql="SELECT rm.RoomName,rm.Capacity,ra.CourseUnit,cu.UnitName,ra.AssessmentDate AS examDate,"
                +"ra.StartTime AS startTime,ra.EndTime AS endTime,ex.FullName AS examiner "
                +"FROM roomallocation ra JOIN room rm ON rm.RoomID=ra.RoomID "
                +"JOIN courseunit cu ON cu.UnitCode=ra.CourseUnit JOIN department d ON d.DeptID=cu.HomeDeptID "
                +"LEFT JOIN staff ex ON ex.StaffID=ra.ExaminerStaffID WHERE d.DeptName=? "
                +"ORDER BY ra.AssessmentDate,ra.StartTime,ra.RoomID";
        List<RoomUseRow> rows=new ArrayList<>();
        try(PreparedStatement ps=db.getConnection().prepareStatement(sql)){ps.setString(1,deptName);try(ResultSet rs=ps.executeQuery()){
            while(rs.next()) rows.add(new RoomUseRow(rs.getString("RoomName"),rs.getInt("Capacity"),rs.getString("CourseUnit"),
                    rs.getString("UnitName"),date(rs,"examDate"),time(rs,"startTime"),time(rs,"endTime"),rs.getString("examiner")));
        }}return rows;
    }
    private List<TimetableRow> query(String sql,String...params)throws SQLException{
        List<TimetableRow> rows=new ArrayList<>();try(PreparedStatement ps=db.getConnection().prepareStatement(sql)){
            for(int i=0;i<params.length;i++)ps.setString(i+1,params[i]);try(ResultSet rs=ps.executeQuery()){
                while(rs.next())rows.add(new TimetableRow(rs.getString("code"),rs.getString("unitName"),rs.getString("roomName"),
                        rs.getString("examiner"),date(rs,"examDate"),time(rs,"startTime"),time(rs,"endTime")));
            }}return rows;
    }
    private static LocalDate date(ResultSet rs,String column)throws SQLException{Date d=rs.getDate(column);return d==null?null:d.toLocalDate();}
    private static LocalTime time(ResultSet rs,String column)throws SQLException{Time t=rs.getTime(column);return t==null?null:t.toLocalTime();}
}
