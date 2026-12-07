package entity;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Reserves ONE room for ONE assessment (Test or Examination).
 * If an assessment needs several rooms, create several RoomAllocation objects.
 *
 * ENTITY LAYER RULES: this class only holds data and small calculations.
 * It never talks to the database (no SQL) and never draws Swing screens.
 * The Service classes create these objects and pass them to the GUI.
 */
public class RoomAllocation {

    // ===== ATTRIBUTES (what the object knows) =====
    private int allocationId;   // primary key
    private String roomId;   // foreign key -> Room.roomId
    private String courseUnit;   // course code, foreign key -> CourseUnit.code
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private String assessmentType;   // Test or Examination

    // ===== CONSTRUCTOR (builds the object from raw database values) =====
    public RoomAllocation(int allocationId, String roomId, String courseUnit, LocalDate date, LocalTime startTime, LocalTime endTime, String assessmentType) {
        this.allocationId = allocationId;
        this.roomId = roomId;
        this.courseUnit = courseUnit;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.assessmentType = assessmentType;
    }

    // ===== GETTERS AND SETTERS (read and change the attributes) =====
    public int getAllocationId() { return allocationId; }
    public void setAllocationId(int allocationId) { this.allocationId = allocationId; }

    public String getRoomId() { return roomId; }
    public void setRoomId(String roomId) { this.roomId = roomId; }

    public String getCourseUnit() { return courseUnit; }
    public void setCourseUnit(String courseUnit) { this.courseUnit = courseUnit; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }

    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }

    public String getAssessmentType() { return assessmentType; }
    public void setAssessmentType(String assessmentType) { this.assessmentType = assessmentType; }

    // ===== METHODS (what the object can do with its own data) =====
    /**
     * True if this allocation uses the same room, on the same day, at an overlapping time
     * as the other one. TimetableService can use this to detect clashes.
     */
    public boolean clashesWith(RoomAllocation other) {
        if (other == null) return false;
        if (!this.roomId.equals(other.roomId)) return false;
        if (!this.date.equals(other.date)) return false;
        return this.startTime.isBefore(other.endTime) && other.startTime.isBefore(this.endTime);
    }

    @Override
    public String toString() {
        return "RoomAllocation{" +
                "allocationId=" + allocationId +
                ", roomId=" + roomId +
                ", courseUnit=" + courseUnit +
                ", date=" + date +
                ", startTime=" + startTime +
                ", endTime=" + endTime +
                ", assessmentType=" + assessmentType +
                "}";
    }
}
