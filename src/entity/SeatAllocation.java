package entity;

/**
 * Gives one student one seat inside one RoomAllocation.
 * Unique rule: (allocationId, seatNumber). Seat labels look like A1, A2, B1, B2.
 *
 * ENTITY LAYER RULES: this class only holds data and small calculations.
 * It never talks to the database (no SQL) and never draws Swing screens.
 * The Service classes create these objects and pass them to the GUI.
 */
public class SeatAllocation {

    // ===== ATTRIBUTES (what the object knows) =====
    private int seatAllocationId;   // primary key
    private String studentNo;   // foreign key -> Student
    private int allocationId;   // foreign key -> RoomAllocation
    private String seatNumber;   // e.g. A1

    // ===== CONSTRUCTOR (builds the object from raw database values) =====
    public SeatAllocation(int seatAllocationId, String studentNo, int allocationId, String seatNumber) {
        this.seatAllocationId = seatAllocationId;
        this.studentNo = studentNo;
        this.allocationId = allocationId;
        this.seatNumber = seatNumber;
    }

    // ===== GETTERS AND SETTERS (read and change the attributes) =====
    public int getSeatAllocationId() { return seatAllocationId; }
    public void setSeatAllocationId(int seatAllocationId) { this.seatAllocationId = seatAllocationId; }

    public String getStudentNo() { return studentNo; }
    public void setStudentNo(String studentNo) { this.studentNo = studentNo; }

    public int getAllocationId() { return allocationId; }
    public void setAllocationId(int allocationId) { this.allocationId = allocationId; }

    public String getSeatNumber() { return seatNumber; }
    public void setSeatNumber(String seatNumber) { this.seatNumber = seatNumber; }

    @Override
    public String toString() {
        return "SeatAllocation{" +
                "seatAllocationId=" + seatAllocationId +
                ", studentNo=" + studentNo +
                ", allocationId=" + allocationId +
                ", seatNumber=" + seatNumber +
                "}";
    }
}
