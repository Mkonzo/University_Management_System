import gui.LoginForm;
import service.DatabaseConnection;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Start the whole application from here: right-click -> Run 'Main.main()'. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // if this fails, Java's default look is used - no problem
            }
            try {
                DatabaseConnection db = new DatabaseConnection();
                new LoginForm(db).displayLoginForm();
            } catch (IllegalStateException e) {
                JOptionPane.showMessageDialog(null, e.getMessage(), "Start-up problem",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
