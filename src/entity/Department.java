package entity;

/**
 * Represents one row of the Department table.
 * hodStaffId points to the Staff member who is Head of Department (can be null at first).
 *
 * ENTITY LAYER RULES: this class only holds data and small calculations.
 * It never talks to the database (no SQL) and never draws Swing screens.
 * The Service classes create these objects and pass them to the GUI.
 */
public class Department {

    // ===== ATTRIBUTES (what the object knows) =====
    private String deptId;   // primary key
    private String name;
    private String hodStaffId;   // nullable until a HoD is designated

    // ===== CONSTRUCTOR (builds the object from raw database values) =====
    public Department(String deptId, String name, String hodStaffId) {
        this.deptId = deptId;
        this.name = name;
        this.hodStaffId = hodStaffId;
    }

    // ===== GETTERS AND SETTERS (read and change the attributes) =====
    public String getDeptId() { return deptId; }
    public void setDeptId(String deptId) { this.deptId = deptId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getHodStaffId() { return hodStaffId; }
    public void setHodStaffId(String hodStaffId) { this.hodStaffId = hodStaffId; }

    // ===== METHODS (what the object can do with its own data) =====
    /** True if a Head of Department has been designated. */
    public boolean hasHoD() {
        return hodStaffId != null && !hodStaffId.trim().isEmpty();
    }

    @Override
    public String toString() {
        return "Department{" +
                "deptId=" + deptId +
                ", name=" + name +
                ", hodStaffId=" + hodStaffId +
                "}";
    }
}
