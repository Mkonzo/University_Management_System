package entity;

/**
 * Represents one login account (one row of the UserAccount table).
 * Rules: Admin -> studentNo and staffId are both null.
 *        Student -> only studentNo is set.   Staff/HoD -> only staffId is set.
 * Passwords are stored as a HASH, never as plain text.
 *
 * ENTITY LAYER RULES: this class only holds data and small calculations.
 * It never talks to the database (no SQL) and never draws Swing screens.
 * The Service classes create these objects and pass them to the GUI.
 */
public class UserAccount {

    // ===== ATTRIBUTES (what the object knows) =====
    private int userId;   // primary key
    private String username;   // unique
    private String passwordHash;   // secure hash, never the real password
    private String role;   // Admin, Student, Staff or HoD
    private String studentNo;   // nullable
    private String staffId;   // nullable
    private boolean mustChangePassword;   // true on first login
    private boolean isActive;   // false = account deactivated

    // ===== CONSTRUCTOR (builds the object from raw database values) =====
    public UserAccount(int userId, String username, String passwordHash, String role, String studentNo, String staffId, boolean mustChangePassword, boolean isActive) {
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.studentNo = studentNo;
        this.staffId = staffId;
        this.mustChangePassword = mustChangePassword;
        this.isActive = isActive;
    }

    // ===== GETTERS AND SETTERS (read and change the attributes) =====
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getStudentNo() { return studentNo; }
    public void setStudentNo(String studentNo) { this.studentNo = studentNo; }

    public String getStaffId() { return staffId; }
    public void setStaffId(String staffId) { this.staffId = staffId; }

    public boolean isMustChangePassword() { return mustChangePassword; }
    public void setMustChangePassword(boolean mustChangePassword) { this.mustChangePassword = mustChangePassword; }

    public boolean isActive() { return isActive; }
    public void setActive(boolean isActive) { this.isActive = isActive; }

    // ===== METHODS (what the object can do with its own data) =====
    public boolean isAdmin()   { return "Admin".equalsIgnoreCase(role); }
    public boolean isStudent() { return "Student".equalsIgnoreCase(role); }
    public boolean isStaff()   { return "Staff".equalsIgnoreCase(role); }
    public boolean isHoD()     { return "HoD".equalsIgnoreCase(role); }

    /** Checks the link rules from the design plan (section 6.3). */
    public boolean hasValidLinks() {
        if (isAdmin())   return studentNo == null && staffId == null;
        if (isStudent()) return studentNo != null && staffId == null;
        if (isStaff() || isHoD()) return staffId != null && studentNo == null;
        return false; // unknown role
    }

    @Override
    public String toString() {
        return "UserAccount{" +
                "userId=" + userId +
                ", username=" + username +
                ", role=" + role +
                ", studentNo=" + studentNo +
                ", staffId=" + staffId +
                ", mustChangePassword=" + mustChangePassword +
                ", isActive=" + isActive +
                "}";
    }
}
