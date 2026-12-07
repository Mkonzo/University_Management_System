package entity;

/**
 * Represents one exam room (one row of the Room table).
 *
 * ENTITY LAYER RULES: this class only holds data and small calculations.
 * It never talks to the database (no SQL) and never draws Swing screens.
 * The Service classes create these objects and pass them to the GUI.
 */
public class Room {

    // ===== ATTRIBUTES (what the object knows) =====
    private String roomId;   // primary key
    private String roomName;
    private int capacity;   // number of seats

    // ===== CONSTRUCTOR (builds the object from raw database values) =====
    public Room(String roomId, String roomName, int capacity) {
        this.roomId = roomId;
        this.roomName = roomName;
        this.capacity = capacity;
    }

    // ===== GETTERS AND SETTERS (read and change the attributes) =====
    public String getRoomId() { return roomId; }
    public void setRoomId(String roomId) { this.roomId = roomId; }

    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }

    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }

    // ===== METHODS (what the object can do with its own data) =====
    /** True if the given number of students fits in this room. */
    public boolean canHold(int numberOfStudents) {
        return numberOfStudents <= capacity;
    }

    @Override
    public String toString() {
        return "Room{" +
                "roomId=" + roomId +
                ", roomName=" + roomName +
                ", capacity=" + capacity +
                "}";
    }
}
