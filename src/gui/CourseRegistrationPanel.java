package gui;

import service.Choice;
import service.StudentService;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.time.Year;

/** Administrator: give an existing student more course units (or take one away). */
public class CourseRegistrationPanel extends JPanel implements Refreshable {

    private final StudentService service;
    private final JComboBox<Choice> studentCombo = new JComboBox<>();
    private final JComboBox<String> yearCombo = new JComboBox<>();
    private final JComboBox<String> semesterCombo = new JComboBox<>(new String[]{"Semester 1", "Semester 2", "Semester 3"});
    private final DefaultListModel<Choice> allUnits = new DefaultListModel<>();
    private final JList<Choice> allUnitsList = new JList<>(allUnits);
    private final DefaultListModel<Choice> registered = new DefaultListModel<>();
    private final JList<Choice> registeredList = new JList<>(registered);
    private final JLabel status = new JLabel(" ");
    private boolean refreshing = false;

    public CourseRegistrationPanel(StudentService service) {
        super(new BorderLayout(0, 8));
        this.service = service;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Student:"));
        top.add(studentCombo);
        top.add(new JLabel("Academic year:"));
        int year = Year.now().getValue();
        yearCombo.addItem((year - 1) + "/" + year);
        yearCombo.addItem(year + "/" + (year + 1));
        yearCombo.addItem((year + 1) + "/" + (year + 2));
        yearCombo.setSelectedItem(StudentService.defaultAcademicYear());
        top.add(yearCombo);
        top.add(semesterCombo);

        JButton add = new JButton("Register selected course units  \u2192");
        Theme.kind(add, "primary");
        add.addActionListener(e -> addUnits());
        JPanel leftBottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        leftBottom.add(add);
        JPanel left = new JPanel(new BorderLayout());
        left.setBorder(BorderFactory.createTitledBorder("Course units offered by the student's programme (Ctrl+click for several)"));
        left.add(UiUtil.scroll(allUnitsList), BorderLayout.CENTER);
        left.add(leftBottom, BorderLayout.SOUTH);

        JButton remove = new JButton("Remove selected");
        Theme.kind(remove, "danger");
        remove.addActionListener(e -> removeUnit());
        JPanel rightBottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        rightBottom.add(remove);
        JPanel right = new JPanel(new BorderLayout());
        right.setBorder(BorderFactory.createTitledBorder("Registered for this student"));
        right.add(UiUtil.scroll(registeredList), BorderLayout.CENTER);
        right.add(rightBottom, BorderLayout.SOUTH);

        JPanel center = new JPanel(new GridLayout(1, 2, 12, 0));
        center.add(left);
        center.add(right);

        add(top, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        loadChoices();
    }

    private void loadChoices() {
        try {
            List<Choice> students = service.listStudents();
            for (Choice s : students) studentCombo.addItem(s);
            studentCombo.addActionListener(e -> {
                if (!refreshing) loadRegistered();
            });
            loadRegistered();
            status.setText("Registrations are saved for the selected academic year and semester. "
                    + "The right-hand list shows each registration and its period.");
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
        }
    }

    /** Reloads the student list (for example after a student was registered or deleted). */
    @Override
    public void refresh() {
        Choice previous = student();
        refreshing = true;
        try {
            studentCombo.removeAllItems();
            for (Choice s : service.listStudents()) studentCombo.addItem(s);
            if (previous != null) {
                for (int i = 0; i < studentCombo.getItemCount(); i++) {
                    if (studentCombo.getItemAt(i).id.equals(previous.id)) {
                        studentCombo.setSelectedIndex(i);
                        break;
                    }
                }
            }
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
        } finally {
            refreshing = false;
        }
        loadRegistered();
    }

    private Choice student() {
        return (Choice) studentCombo.getSelectedItem();
    }

    private void loadRegistered() {
        registered.clear();
        allUnits.clear();
        Choice s = student();
        if (s == null) return;
        try {
            for (Choice u : service.listCourseUnitsForStudent(s.id)) allUnits.addElement(u);
            for (Choice u : service.viewRegisteredUnits(s.id)) registered.addElement(u);
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
        }
    }

    private void addUnits() {
        Choice s = student();
        if (s == null) return;
        List<String> codes = new ArrayList<>();
        for (Choice u : allUnitsList.getSelectedValuesList()) codes.add(u.id);
        if (codes.isEmpty()) {
            UiUtil.showWarning(this, "Select one or more course units on the left first.");
            return;
        }
        try {
            service.registerUnits(s.id, codes, (String) yearCombo.getSelectedItem(),
                    (String) semesterCombo.getSelectedItem());
            loadRegistered();
        } catch (IllegalArgumentException e) {
            UiUtil.showWarning(this, e.getMessage());
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
        }
    }

    private void removeUnit() {
        Choice s = student();
        Choice u = registeredList.getSelectedValue();
        if (s == null || u == null) {
            UiUtil.showWarning(this, "Select a registered course unit on the right first.");
            return;
        }
        try {
            service.removeRegistration(u.id);
            loadRegistered();
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
        }
    }
}
