package gui;

import entity.UserAccount;
import service.AuthenticationException;
import service.AuthenticationService;
import service.DatabaseConnection;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.Arrays;

/** The first window the user sees: username + password, then the right dashboard opens. */
public class LoginForm extends JFrame {

    private final DatabaseConnection db;
    private final AuthenticationService authService;

    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JButton loginButton = new JButton("Login");

    public LoginForm(DatabaseConnection db) {
        super("ResultsHub - Login");
        this.db = db;
        this.authService = new AuthenticationService(db);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        buildScreen();
    }

    private void buildScreen() {
        JLabel title = new JLabel("ResultsHub", JLabel.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 26f));
        JLabel subtitle = new JLabel("Student Results Management System", JLabel.CENTER);

        JPanel header = new JPanel(new BorderLayout());
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0; c.gridy = 0; form.add(new JLabel("Username:"), c);
        c.gridx = 1;              form.add(usernameField, c);
        c.gridx = 0; c.gridy = 1; form.add(new JLabel("Password:"), c);
        c.gridx = 1;              form.add(passwordField, c);
        c.gridx = 1; c.gridy = 2; c.anchor = GridBagConstraints.EAST;
        form.add(loginButton, c);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));
        root.add(header, BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);
        setContentPane(root);

        loginButton.addActionListener(e -> handleLogin());
        getRootPane().setDefaultButton(loginButton);   // pressing Enter also logs in
    }

    /** Shows the window in the middle of the screen. */
    public void displayLoginForm() {
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
        usernameField.requestFocusInWindow();
    }

    /** Runs when the Login button (or Enter) is pressed. */
    public void handleLogin() {
        String username = usernameField.getText().trim();
        char[] password = passwordField.getPassword();
        if (username.isEmpty() || password.length == 0) {
            showErrorMessage("Please enter your username and password.");
            return;
        }
        try {
            UserAccount user = authService.login(username, password);
            if (authService.requirePasswordChange(user)) {
                boolean changed = ChangePasswordDialog.show(this, authService, user, true);
                if (!changed) {
                    showErrorMessage("You must set a new password before you can continue.");
                    return;
                }
            }
            openDashboard(user);
        } catch (AuthenticationException e) {
            showErrorMessage(e.getMessage());
        } catch (SQLException e) {
            showErrorMessage("Database problem: " + e.getMessage());
        } finally {
            Arrays.fill(password, '\0');
            passwordField.setText("");
        }
    }

    public void showErrorMessage(String message) {
        JOptionPane.showMessageDialog(this, message, "Login", JOptionPane.WARNING_MESSAGE);
    }

    /** Opens the dashboard that matches the user's role, then closes this window. */
    public void openDashboard(UserAccount user) {
        BaseDashboard dashboard;
        switch (authService.checkUserRole(user)) {
            case "Student": dashboard = new StudentDashboard(db, user); break;
            case "Staff":   dashboard = new StaffDashboard(db, user);   break;
            case "HoD":     dashboard = new HoDDashboard(db, user);     break;
            case "Admin":   dashboard = new AdminDashboard(db, user);   break;
            default:
                showErrorMessage("Unknown role: " + user.getRole());
                return;
        }
        dispose();
        dashboard.displayDashboard();
    }
}
