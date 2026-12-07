package entity;

/**
 * Represents one row of the CourseUnit table.
 * The course code is the unique identifier (same name but different code = different unit).
 *
 * ENTITY LAYER RULES: this class only holds data and small calculations.
 * It never talks to the database (no SQL) and never draws Swing screens.
 * The Service classes create these objects and pass them to the GUI.
 */
public class CourseUnit {

    // ===== ATTRIBUTES (what the object knows) =====
    private String code;   // primary key
    private String name;
    private int creditUnits;
    private Department homeDept;   // the department that owns this course unit

    // ===== CONSTRUCTOR (builds the object from raw database values) =====
    public CourseUnit(String code, String name, int creditUnits, Department homeDept) {
        this.code = code;
        this.name = name;
        this.creditUnits = creditUnits;
        this.homeDept = homeDept;
    }

    // ===== GETTERS AND SETTERS (read and change the attributes) =====
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getCreditUnits() { return creditUnits; }
    public void setCreditUnits(int creditUnits) { this.creditUnits = creditUnits; }

    public Department getHomeDept() { return homeDept; }
    public void setHomeDept(Department homeDept) { this.homeDept = homeDept; }

    // ===== METHODS (what the object can do with its own data) =====
    /** Handy shortcut: the department id to store in the database (foreign key). */
    public String getHomeDeptId() {
        return (homeDept == null) ? null : homeDept.getDeptId();
    }

    @Override
    public String toString() {
        return "CourseUnit{" +
                "code=" + code +
                ", name=" + name +
                ", creditUnits=" + creditUnits +
                ", homeDept=" + homeDept +
                "}";
    }
}
