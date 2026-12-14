package service;

import entity.UserAccount;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;

/**
 * Login, password change and account creation.
 * Tables used: useraccount (new) plus student / staff (to look up the display name).
 * If MySQL says "Unknown column", the column names below differ from your database -
 * change the names inside the SQL text.
 */
public class AuthenticationService {

    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final String INVALID_LOGIN = "Invalid username or password.";

    private final DatabaseConnection db;

    public AuthenticationService(DatabaseConnection db) {
        this.db = db;
    }

    /** Checks the username and password. Returns the account, or throws if refused. */
    public UserAccount login(String username, char[] password)
            throws AuthenticationException, SQLException {
        String sql = "SELECT userId, username, passwordHash, role, studentNo, staffId, "
                + "mustChangePassword, isActive FROM useraccount WHERE username = ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new AuthenticationException(INVALID_LOGIN);
                }
                UserAccount account = new UserAccount(
                        rs.getInt("userId"),
                        rs.getString("username"),
                        rs.getString("passwordHash"),
                        rs.getString("role"),
                        rs.getString("studentNo"),
                        rs.getString("staffId"),
                        rs.getBoolean("mustChangePassword"),
                        rs.getBoolean("isActive"));
                if (!PasswordUtil.verify(password, account.getPasswordHash())) {
                    throw new AuthenticationException(INVALID_LOGIN);
                }
                if (!account.isActive()) {
                    throw new AuthenticationException(
                            "This account is deactivated. Please contact the administrator.");
                }
                return account;
            }
        }
    }

    /** True if the user must choose a new password before using the system. */
    public boolean requirePasswordChange(UserAccount account) {
        return account.isMustChangePassword();
    }

    /** Which dashboard to open: Admin, Student, Staff or HoD. */
    public String checkUserRole(UserAccount account) {
        return account.getRole();
    }

    /** Changes a password after checking the old one. */
    public void changePassword(int userId, char[] oldPassword, char[] newPassword)
            throws AuthenticationException, SQLException {
        if (newPassword.length < MIN_PASSWORD_LENGTH) {
            throw new AuthenticationException(
                    "The new password must be at least " + MIN_PASSWORD_LENGTH + " characters long.");
        }
        String currentHash = fetchPasswordHash(userId);
        if (!PasswordUtil.verify(oldPassword, currentHash)) {
            throw new AuthenticationException("The current password is not correct.");
        }
        if (Arrays.equals(oldPassword, newPassword)) {
            throw new AuthenticationException("The new password must be different from the old one.");
        }
        String sql = "UPDATE useraccount SET passwordHash = ?, mustChangePassword = FALSE WHERE userId = ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, PasswordUtil.hash(newPassword));
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    /**
     * Creates a login account (used by CreateAccountTool).
     * Rules: Admin -> no studentNo/staffId; Student -> studentNo only; Staff/HoD -> staffId only.
     * The new account must change its password at first login.
     */
    public void createAccount(String username, char[] password, String role,
                              String studentNo, String staffId)
            throws AuthenticationException, SQLException {
        if (username == null || username.trim().isEmpty()) {
            throw new AuthenticationException("Username cannot be empty.");
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            throw new AuthenticationException(
                    "The password must be at least " + MIN_PASSWORD_LENGTH + " characters long.");
        }
        // Reuse the entity's own rule check
        UserAccount draft = new UserAccount(0, username, "", role, studentNo, staffId, true, true);
        if (!draft.hasValidLinks()) {
            throw new AuthenticationException(
                    "Wrong links for role " + role + ". Admin: none; Student: StudentNo only; "
                            + "Staff/HoD: StaffID only.");
        }
        String sql = "INSERT INTO useraccount (username, passwordHash, role, studentNo, staffId, "
                + "mustChangePassword, isActive) VALUES (?, ?, ?, ?, ?, TRUE, TRUE)";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, PasswordUtil.hash(password));
            ps.setString(3, role);
            ps.setString(4, studentNo);
            ps.setString(5, staffId);
            ps.executeUpdate();
        }
    }

    /** The name to show on the dashboard ("Administrator" if the account has no student/staff link). */
    public String getDisplayName(UserAccount account) {
        try {
            if (account.getStudentNo() != null) {
                return lookupName("SELECT FullName FROM student WHERE StudentNo = ?",
                        account.getStudentNo(), account.getUsername());
            }
            if (account.getStaffId() != null) {
                return lookupName("SELECT FullName FROM staff WHERE StaffID = ?",
                        account.getStaffId(), account.getUsername());
            }
        } catch (SQLException e) {
            return account.getUsername();
        }
        return "Administrator";
    }

    // ---------- private helpers ----------

    private String lookupName(String sql, String id, String fallback) throws SQLException {
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : fallback;
            }
        }
    }

    private String fetchPasswordHash(int userId) throws AuthenticationException, SQLException {
        Connection conn = db.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT passwordHash FROM useraccount WHERE userId = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new AuthenticationException("Account not found.");
                }
                return rs.getString(1);
            }
        }
    }
}
