package gui;

import entity.UserAccount;
import service.AuthenticationException;
import service.AuthenticationService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.Arrays;

/** The login screen: a coloured brand side and a white form side. */
public class LoginPanel extends JPanel {

    /** Called when the user has logged in successfully. */
    public interface Listener {
        void loggedIn(UserAccount user);
    }

    private final AuthenticationService authService;
    private final Listener listener;
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JButton loginButton = Theme.kind(new JButton("Login"), "primary");

    public LoginPanel(AuthenticationService authService, Listener listener) {
        super(new BorderLayout());
        this.authService = authService;
        this.listener = listener;
        add(buildBrandSide(), BorderLayout.WEST);
        add(buildFormSide(), BorderLayout.CENTER);
        loginButton.addActionListener(e -> handleLogin());
    }

    public JButton getLoginButton() {
        return loginButton;
    }

    public void focusUsername() {
        usernameField.requestFocusInWindow();
    }

    private JPanel buildBrandSide() {
        JPanel brand = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new GradientPaint(0, 0, Theme.PRIMARY_DARK, getWidth(), getHeight(), Theme.ACCENT_DARK));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        brand.setPreferredSize(new Dimension(320, 440));
        brand.setLayout(new GridBagLayout());
        brand.setBorder(BorderFactory.createEmptyBorder(30, 32, 30, 32));

        JLabel name = new JLabel("ResultsHub");
        name.setFont(Theme.font(Font.BOLD, 34f));
        name.setForeground(Color.WHITE);
        JLabel tagline = new JLabel("<html>Student Results<br>Management System</html>");
        tagline.setFont(Theme.font(Font.PLAIN, 16f));
        tagline.setForeground(Theme.HEADER_SOFT);
        JLabel points = new JLabel("<html>View results<br>Exam timetable and seat<br>Complaints<br>Lecturer and HoD tools</html>");
        points.setFont(Theme.font(Font.PLAIN, 13f));
        points.setForeground(Theme.HEADER_FAINT);
        JLabel foot = new JLabel("Kisii University  |  COMP 305");
        foot.setFont(Theme.font(Font.PLAIN, 12f));
        foot.setForeground(Theme.HEADER_FAINT);

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        c.gridy = 0; c.weighty = 0; c.insets = new Insets(0, 0, 6, 0); brand.add(name, c);
        c.gridy = 1; c.insets = new Insets(0, 0, 28, 0); brand.add(tagline, c);
        c.gridy = 2; c.insets = new Insets(0, 0, 0, 0); brand.add(points, c);
        c.gridy = 3; c.weighty = 1; c.anchor = GridBagConstraints.SOUTHWEST; brand.add(foot, c);
        return brand;
    }

    private JPanel buildFormSide() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Theme.CARD);
        form.setBorder(BorderFactory.createEmptyBorder(30, 44, 30, 44));

        JLabel heading = new JLabel("Welcome back");
        heading.setFont(Theme.font(Font.BOLD, 26f));
        heading.setForeground(Theme.TEXT);
        JLabel sub = new JLabel("Sign in to continue");
        sub.setFont(Theme.font(Font.PLAIN, 14f));
        sub.setForeground(Theme.MUTED);

        styleField(usernameField);
        styleField(passwordField);

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.anchor = GridBagConstraints.WEST;
        c.gridy = 0; c.insets = new Insets(0, 0, 2, 0); form.add(heading, c);
        c.gridy = 1; c.insets = new Insets(0, 0, 26, 0); form.add(sub, c);
        c.gridy = 2; c.insets = new Insets(0, 0, 4, 0); form.add(label("Username"), c);
        c.gridy = 3; c.insets = new Insets(0, 0, 14, 0); form.add(usernameField, c);
        c.gridy = 4; c.insets = new Insets(0, 0, 4, 0); form.add(label("Password"), c);
        c.gridy = 5; c.insets = new Insets(0, 0, 24, 0); form.add(passwordField, c);
        loginButton.setFont(Theme.font(Font.BOLD, 14f));
        c.gridy = 6; c.insets = new Insets(0, 0, 0, 0); form.add(loginButton, c);
        return form;
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.font(Font.BOLD, 12f));
        l.setForeground(Theme.MUTED);
        return l;
    }

    private void styleField(JTextField field) {
        field.setFont(Theme.font(Font.PLAIN, 14f));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(9, 11, 9, 11)));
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
            listener.loggedIn(user);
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
}
