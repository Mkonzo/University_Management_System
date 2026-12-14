package service;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Seat allocation for one AssessmentKey, using the current allocation/seat schema. */
public class SeatAllocationService {
    public static class SeatRow {
        public final String courseCode,courseName,studentNo,studentName,roomName,seatNumber;
        public final LocalDate date; public final LocalTime start;
        public SeatRow(String courseCode,String courseName,String studentNo,String studentName,String roomName,
                       String seatNumber,LocalDate date,LocalTime start){this.courseCode=courseCode;this.courseName=courseName;
            this.studentNo=studentNo;this.studentName=studentName;this.roomName=roomName;this.seatNumber=seatNumber;this.date=date;this.start=start;}
    }
    public static class RoomSlot {
        public final long allocationId; public final String roomId; public final int capacity;
        public RoomSlot(long allocationId,String roomId,int capacity){this.allocationId=allocationId;this.roomId=roomId;this.capacity=capacity;}
    }
    public static class Assignment {
        public final String studentNo,roomId,seatNumber; public final long allocationId;
        public Assignment(String studentNo,long allocationId,String roomId,String seatNumber){this.studentNo=studentNo;this.allocationId=allocationId;this.roomId=roomId;this.seatNumber=seatNumber;}
    }
    private static final String SEAT_PREFIX="SEAT";
    public static String seatLabel(int index){return String.format("%s%03d",SEAT_PREFIX,index+1);}
    public static List<Assignment> planSeats(List<RoomSlot> rooms,List<String> students){
        int cap=rooms.stream().mapToInt(r->r.capacity).sum();if(students.size()>cap)throw new IllegalStateException("Not enough seats: "+students.size()+" students but only "+cap+" seats in the allocated room(s).");
        List<Assignment> out=new ArrayList<>();int next=0;for(RoomSlot room:rooms)for(int seat=0;seat<room.capacity&&next<students.size();seat++)
            out.add(new Assignment(students.get(next++),room.allocationId,room.roomId,seatLabel(seat)));return out;
    }

    private final DatabaseConnection db;
    public SeatAllocationService(DatabaseConnection db){this.db=db;}

    /** Choice ID is AssessmentKey, not CourseCode, because a unit can have multiple assessments. */
    public List<Choice> listExams() throws SQLException {
        String sql="SELECT ra.AssessmentKey,ra.CourseUnit,cu.UnitName,MIN(ra.AssessmentDate) FirstDate,"
                +"ra.AcademicYear,ra.Semester,ra.AssessmentType FROM roomallocation ra "
                +"JOIN courseunit cu ON cu.UnitCode=ra.CourseUnit GROUP BY ra.AssessmentKey,ra.CourseUnit,cu.UnitName,"
                +"ra.AcademicYear,ra.Semester,ra.AssessmentType ORDER BY FirstDate,ra.CourseUnit,ra.AssessmentType";
        DateTimeFormatter fmt=DateTimeFormatter.ofPattern("dd MMM yyyy",Locale.ENGLISH);List<Choice> rows=new ArrayList<>();
        try(PreparedStatement p=db.getConnection().prepareStatement(sql);ResultSet rs=p.executeQuery()){
            while(rs.next()){Date d=rs.getDate("FirstDate");String label=rs.getString("CourseUnit")+" - "+rs.getString("UnitName")
                    +" | "+rs.getString("AssessmentType")+" | "+rs.getString("AcademicYear")+" "+rs.getString("Semester")
                    +(d==null?"":" | "+d.toLocalDate().format(fmt));rows.add(new Choice(rs.getString("AssessmentKey"),label));}
        }return rows;
    }
    public int checkRoomCapacity(String assessmentKey)throws SQLException{return loadRooms(db.getConnection(),assessmentKey).stream().mapToInt(r->r.capacity).sum();}
    public int countStudents(String assessmentKey)throws SQLException{return loadStudents(db.getConnection(),assessmentKey).size();}

    public List<SeatRow> allocateSeats(String assessmentKey)throws SQLException{
        Connection c=db.getConnection();List<RoomSlot> rooms=loadRooms(c,assessmentKey);if(rooms.isEmpty())throw new IllegalStateException("No rooms are assigned to this assessment.");
        List<String> students=loadStudents(c,assessmentKey);if(students.isEmpty())throw new IllegalStateException("No registered students were found for this assessment.");
        List<Assignment> plan=planSeats(rooms,students);boolean auto=c.getAutoCommit();
        try{c.setAutoCommit(false);try(PreparedStatement d=c.prepareStatement("DELETE FROM seatallocation WHERE AssessmentKey=?")){d.setString(1,assessmentKey);d.executeUpdate();}
            try(PreparedStatement p=c.prepareStatement("INSERT INTO seatallocation (StudentNo,AllocationID,AssessmentKey,SeatNumber) VALUES (?,?,?,?)")){
                for(Assignment a:plan){p.setString(1,a.studentNo);p.setLong(2,a.allocationId);p.setString(3,assessmentKey);p.setString(4,a.seatNumber);p.addBatch();}p.executeBatch();}
            c.commit();
        }catch(SQLException|RuntimeException e){c.rollback();throw e;}finally{c.setAutoCommit(auto);}
        return viewAllocation(assessmentKey);
    }
    public List<SeatRow> viewAllocation(String assessmentKey)throws SQLException{
        return read("WHERE sa.AssessmentKey=? ORDER BY rm.RoomName,LENGTH(sa.SeatNumber),sa.SeatNumber",assessmentKey);
    }
    public List<SeatRow> viewSeatAllocation(String studentNo)throws SQLException{
        return read("WHERE sa.StudentNo=? ORDER BY ra.AssessmentDate,ra.StartTime,ra.CourseUnit",studentNo);
    }
    private List<SeatRow> read(String condition,String value)throws SQLException{
        String sql="SELECT ra.CourseUnit,cu.UnitName,sa.StudentNo,st.FullName,rm.RoomName,sa.SeatNumber,"
                +"ra.AssessmentDate AS examDate,ra.StartTime AS startTime FROM seatallocation sa "
                +"JOIN roomallocation ra ON ra.AllocationID=sa.AllocationID AND ra.AssessmentKey=sa.AssessmentKey "
                +"JOIN student st ON st.StudentNo=sa.StudentNo JOIN room rm ON rm.RoomID=ra.RoomID "
                +"JOIN courseunit cu ON cu.UnitCode=ra.CourseUnit "+condition;
        List<SeatRow> rows=new ArrayList<>();try(PreparedStatement p=db.getConnection().prepareStatement(sql)){p.setString(1,value);try(ResultSet rs=p.executeQuery()){
            while(rs.next()){Date d=rs.getDate("examDate");java.sql.Time t=rs.getTime("startTime");rows.add(new SeatRow(rs.getString("CourseUnit"),rs.getString("UnitName"),
                    rs.getString("StudentNo"),rs.getString("FullName"),rs.getString("RoomName"),rs.getString("SeatNumber"),d==null?null:d.toLocalDate(),t==null?null:t.toLocalTime()));}}
        }return rows;
    }
    private List<RoomSlot> loadRooms(Connection c,String assessmentKey)throws SQLException{
        String sql="SELECT ra.AllocationID,ra.RoomID,rm.Capacity FROM roomallocation ra JOIN room rm ON rm.RoomID=ra.RoomID "
                +"WHERE ra.AssessmentKey=? ORDER BY ra.RoomID,ra.AllocationID";List<RoomSlot> rows=new ArrayList<>();
        try(PreparedStatement p=c.prepareStatement(sql)){p.setString(1,assessmentKey);try(ResultSet rs=p.executeQuery()){
            while(rs.next())rows.add(new RoomSlot(rs.getLong("AllocationID"),rs.getString("RoomID"),rs.getInt("Capacity")));}}return rows;
    }
    private List<String> loadStudents(Connection c,String assessmentKey)throws SQLException{
        List<String> rows=new ArrayList<>();try(PreparedStatement p=c.prepareStatement(Eligibility.STUDENTS_FOR_ASSESSMENT)){p.setString(1,assessmentKey);try(ResultSet rs=p.executeQuery()){
            while(rs.next())rows.add(rs.getString("StudentNo"));}}return rows;
    }
}
