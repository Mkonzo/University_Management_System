package gui;

import entity.UserAccount;
import service.AuthenticationService;
import service.DatabaseConnection;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;

/**
 * The parts every dashboard shares: a top bar with the welcome text,
 * a Change Password button and a Logout button.
 * StudentDashboard, StaffDashboard, HoDDashboard and AdminDashboard extend this class.
 */
public abstract class BaseDashboard extends JFrame {

    protected final DatabaseConnection db;
    protected final AuthenticationService authService;
    protected final UserAccount user;

    protected BaseDashboard(DatabaseConnection db, UserAccount user, String dashboardName) {
        super("ResultsHub - " + dashboardName);
        this.db = db;
        this.user = user;
        this.authService = new AuthenticationService(db);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        JLabel title = new JLabel(dashboardName);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        JLabel welcome = new JLabel("Welcome, " + authService.getDisplayName(user)
                + "  (" + user.getRole() + ")");

        JPanel left = new JPanel(new BorderLayout());
        left.setOpaque(false);
        left.add(title, BorderLayout.NORTH);
        left.add(welcome, BorderLayout.SOUTH);

        JButton passwordButton = new JButton("Change Password");
        JButton logoutButton = new JButton("Logout");
        passwordButton.addActionListener(e -> changePassword());
        logoutButton.addActionListener(e -> logout());

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        right.setOpaque(false);
        right.add(passwordButton);
        right.add(logoutButton);

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        topBar.add(left, BorderLayout.WEST);
        topBar.add(right, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);
    }

    /** Shows the dashboard window. */
    public void displayDashboard() {
        setPreferredSize(new Dimension(1000, 620));
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    public void changePassword() {
        ChangePasswordDialog.show(this, authService, user, false);
    }

    /** Closes this window and goes back to the login screen. */
    public void logout() {
        dispose();
        new LoginForm(db).displayLoginForm();
    }

    /** Fills the centre of a dashboard that is not built yet with a short list of planned features. */
    protected void showComingSoon(String heading, String... features) {
        StringBuilder text = new StringBuilder(heading).append("\n\nPlanned features:\n");
        for (String feature : features) {
            text.append("  \u2022 ").append(feature).append('\n');
        }
        JTextArea area = new JTextArea(text.toString());
        area.setEditable(false);
        area.setFont(area.getFont().deriveFont(15f));
        area.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        add(new JScrollPane(area), BorderLayout.CENTER);
    }
}
