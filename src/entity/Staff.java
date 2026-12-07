package entity;

import java.time.LocalDate;

/**
 * Represents lecturers and other staff (one row of the Staff table).
 * A Head of Department (HoD) is still a Staff member - there is NO separate HoD class.
 * The HoD role lives in UserAccount.role and Department.hodStaffId.
 *
 * ENTITY LAYER RULES: this class only holds data and small calculations.
 * It never talks to the database (no SQL) and never draws Swing screens.
 * The Service classes create these objects and pass them to the GUI.
 */
public class Staff {

    // ===== ATTRIBUTES (what the object knows) =====
    private String staffId;   // primary key
    private String name;
    private String rank;
    private LocalDate dateOfBirth;
    private String gender;
    private String deptId;   // foreign key -> Department.deptId

    // ===== CONSTRUCTOR (builds the object from raw database values) =====
    public Staff(String staffId, String name, String rank, LocalDate dateOfBirth, String gender, String deptId) {
        this.staffId = staffId;
        this.name = name;
        this.rank = rank;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.deptId = deptId;
    }

    // ===== GETTERS AND SETTERS (read and change the attributes) =====
    public String getStaffId() { return staffId; }
    public void setStaffId(String staffId) { this.staffId = staffId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getRank() { return rank; }
    public void setRank(String rank) { this.rank = rank; }

    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getDeptId() { return deptId; }
    public void setDeptId(String deptId) { this.deptId = deptId; }

    @Override
    public String toString() {
        return "Staff{" +
                "staffId=" + staffId +
                ", name=" + name +
                ", rank=" + rank +
                ", dateOfBirth=" + dateOfBirth +
                ", gender=" + gender +
                ", deptId=" + deptId +
                "}";
    }
}
