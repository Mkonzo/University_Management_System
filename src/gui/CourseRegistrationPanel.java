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

/** Administrator: give an existing student more course units (or take one away). */
public class CourseRegistrationPanel extends JPanel {

    private final StudentService service;
    private final JComboBox<Choice> studentCombo = new JComboBox<>();
    private final DefaultListModel<Choice> allUnits = new DefaultListModel<>();
    private final JList<Choice> allUnitsList = new JList<>(allUnits);
    private final DefaultListModel<Choice> registered = new DefaultListModel<>();
    private final JList<Choice> registeredList = new JList<>(registered);
    private final JLabel status = new JLabel(" ");

    public CourseRegistrationPanel(StudentService service) {
        super(new BorderLayout(0, 8));
        this.service = service;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Student:"));
        top.add(studentCombo);

        JButton add = new JButton("Register selected course units  \u2192");
        add.addActionListener(e -> addUnits());
        JPanel leftBottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        leftBottom.add(add);
        JPanel left = new JPanel(new BorderLayout());
        left.setBorder(BorderFactory.createTitledBorder("All course units (Ctrl+click for several)"));
        left.add(new JScrollPane(allUnitsList), BorderLayout.CENTER);
        left.add(leftBottom, BorderLayout.SOUTH);

        JButton remove = new JButton("Remove selected");
        remove.addActionListener(e -> removeUnit());
        JPanel rightBottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        rightBottom.add(remove);
        JPanel right = new JPanel(new BorderLayout());
        right.setBorder(BorderFactory.createTitledBorder("Registered for this student"));
        right.add(new JScrollPane(registeredList), BorderLayout.CENTER);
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
            for (Choice u : service.listCourseUnits()) allUnits.addElement(u);
            if (!students.isEmpty()) {
                studentCombo.addActionListener(e -> loadRegistered());
                loadRegistered();
            }
            status.setText("Course units from the student's programme and existing results count automatically; "
                    + "this list shows only the extra ones registered here.");
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
        }
    }

    private Choice student() {
        return (Choice) studentCombo.getSelectedItem();
    }

    private void loadRegistered() {
        registered.clear();
        Choice s = student();
        if (s == null) return;
        try {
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
            service.registerUnits(s.id, codes);
            loadRegistered();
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
            service.removeRegistration(s.id, u.id);
            loadRegistered();
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
        }
    }
}
