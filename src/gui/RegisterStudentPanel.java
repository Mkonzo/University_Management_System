package gui;

import service.AuthenticationException;
import service.AuthenticationService;
import service.Choice;
import service.DatabaseConnection;
import service.StudentService;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.time.Year;

/** Administrator: register a new student (and, if wanted, their course units and login account). */
public class RegisterStudentPanel extends JPanel {

    private final StudentService studentService;
    private final AuthenticationService authService;

    private final JTextField regNoField = new JTextField(18);
    private final JTextField nameField = new JTextField(18);
    private final JTextField dobField = new JTextField(18);
    private final JComboBox<String> genderCombo = new JComboBox<>(new String[]{"Female", "Male"});
    private final JTextField nationalityField = new JTextField(18);
    private final JComboBox<Choice> programmeCombo = new JComboBox<>();
    private final JComboBox<String> yearCombo = new JComboBox<>();
    private final JComboBox<String> semesterCombo = new JComboBox<>(new String[]{"Semester 1", "Semester 2", "Semester 3"});
    private final DefaultListModel<Choice> unitModel = new DefaultListModel<>();
    private final JList<Choice> unitList = new JList<>(unitModel);
    private final JCheckBox accountBox = new JCheckBox(
            "Also create a login (username = RegNO, first password = RegNO in lowercase)", true);

    public RegisterStudentPanel(DatabaseConnection db) {
        super(new BorderLayout(16, 0));
        this.studentService = new StudentService(db);
        this.authService = new AuthenticationService(db);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton register = new JButton("Register Student");
        Theme.kind(register, "primary");
        register.addActionListener(e -> register());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Student details"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 6, 5, 6);
        c.anchor = GridBagConstraints.WEST;
        addRow(form, c, 0, "RegNO:", regNoField);
        addRow(form, c, 1, "Full name:", nameField);
        addRow(form, c, 2, "Date of birth (yyyy-mm-dd):", dobField);
        addRow(form, c, 3, "Gender:", genderCombo);
        addRow(form, c, 4, "Nationality:", nationalityField);
        addRow(form, c, 5, "Programme:", programmeCombo);
        int year = Year.now().getValue();
        yearCombo.addItem((year - 1) + "/" + year);
        yearCombo.addItem(year + "/" + (year + 1));
        yearCombo.addItem((year + 1) + "/" + (year + 2));
        yearCombo.setSelectedItem(StudentService.defaultAcademicYear());
        addRow(form, c, 6, "Academic year:", yearCombo);
        addRow(form, c, 7, "Semester:", semesterCombo);
        c.gridx = 0; c.gridy = 8; c.gridwidth = 2;
        form.add(accountBox, c);
        c.gridy = 9; c.anchor = GridBagConstraints.EAST;
        form.add(register, c);

        JPanel units = new JPanel(new BorderLayout());
        units.setBorder(BorderFactory.createTitledBorder("Course units offered by the selected programme (optional, Ctrl+click for several)"));
        units.add(UiUtil.scroll(unitList), BorderLayout.CENTER);

        JPanel left = new JPanel(new BorderLayout());
        left.add(form, BorderLayout.NORTH);

        add(left, BorderLayout.WEST);
        add(units, BorderLayout.CENTER);
        loadChoices();
    }

    private void addRow(JPanel form, GridBagConstraints c, int row, String label, java.awt.Component field) {
        c.gridwidth = 1;
        c.gridx = 0; c.gridy = row;
        form.add(new JLabel(label), c);
        c.gridx = 1;
        form.add(field, c);
    }

    private void loadChoices() {
        try {
            for (Choice p : studentService.listProgrammeChoices()) programmeCombo.addItem(p);
            programmeCombo.addActionListener(e -> reloadUnits());   // the unit list follows the department
            reloadUnits();
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
        }
    }

    /** Shows only the course units of the selected programme's department. */
    private void reloadUnits() {
        unitModel.clear();
        Choice programme = (Choice) programmeCombo.getSelectedItem();
        if (programme == null) return;
        try {
            for (Choice u : studentService.listCourseUnitsForProgramme(programme.id)) unitModel.addElement(u);
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
        }
    }

    private void register() {
        LocalDate dob;
        try {
            dob = LocalDate.parse(dobField.getText().trim());
        } catch (DateTimeParseException e) {
            UiUtil.showWarning(this, "The date of birth must look like 2004-05-31 (year-month-day).");
            return;
        }
        String regNo = regNoField.getText().trim();
        List<String> unitCodes = new ArrayList<>();
        for (Choice u : unitList.getSelectedValuesList()) unitCodes.add(u.id);
        Choice programme = (Choice) programmeCombo.getSelectedItem();

        try {
            studentService.registerStudent(regNo, nameField.getText(), dob,
                    (String) genderCombo.getSelectedItem(), nationalityField.getText(),
                    programme == null ? "" : programme.id, unitCodes,
                    (String) yearCombo.getSelectedItem(), (String) semesterCombo.getSelectedItem());
        } catch (IllegalStateException | IllegalArgumentException e) {
            UiUtil.showWarning(this, e.getMessage());
            return;
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
            return;
        }

        String message = "Student " + regNo + " has been registered.";
        if (accountBox.isSelected()) {
            try {
                authService.createAccount(regNo, regNo.toLowerCase().toCharArray(), "Student", regNo, null);
                message += "\nLogin created: username " + regNo + ", password " + regNo.toLowerCase()
                        + " (the student must change it at first login).";
            } catch (AuthenticationException | SQLException e) {
                message += "\nBut the login could not be created: " + e.getMessage();
            }
        }
        JOptionPane.showMessageDialog(this, message);
        clearForm();
    }

    private void clearForm() {
        regNoField.setText("");
        nameField.setText("");
        dobField.setText("");
        nationalityField.setText("");
        unitList.clearSelection();
    }
}
