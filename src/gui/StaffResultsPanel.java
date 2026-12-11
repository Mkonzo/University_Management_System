package gui;

import service.Choice;
import service.ResultService;
import service.ResultService.CourseResultRow;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.util.List;

/** Lecturer: choose one of your course units, then enter or edit each student's grade. */
public class StaffResultsPanel extends JPanel {

    private final ResultService service;
    private final String staffId;
    private final JComboBox<Choice> unitCombo = new JComboBox<>();
    private final DefaultTableModel model = UiUtil.readOnlyModel("RegNO", "Student Name", "Grade");
    private final JTable table = UiUtil.makeTable(model);
    private final JComboBox<String> gradeCombo = new JComboBox<>(ResultService.GRADES.toArray(new String[0]));
    private final JLabel status = new JLabel(" ");

    public StaffResultsPanel(ResultService service, String staffId) {
        super(new BorderLayout(0, 8));
        this.service = service;
        this.staffId = staffId;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Course unit:"));
        top.add(unitCombo);

        JButton save = new JButton("Save grade for selected student");
        Theme.kind(save, "primary");
        save.addActionListener(e -> saveGrade());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bottom.add(new JLabel("Grade:"));
        bottom.add(gradeCombo);
        bottom.add(save);
        bottom.add(status);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) showSelectedGrade();
        });

        add(top, BorderLayout.NORTH);
        add(UiUtil.scroll(table), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
        loadUnits();
    }

    private void loadUnits() {
        try {
            List<Choice> units = service.viewAssignedUnits(staffId);
            for (Choice c : units) {
                unitCombo.addItem(c);
            }
            if (units.isEmpty()) {
                status.setText("You are not assigned to any course unit yet. Ask your Head of Department.");
                return;
            }
            unitCombo.addActionListener(e -> loadStudents());   // added after filling
            loadStudents();
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
        }
    }

    private Choice selectedUnit() {
        return (Choice) unitCombo.getSelectedItem();
    }

    private void loadStudents() {
        Choice unit = selectedUnit();
        if (unit == null) return;
        try {
            List<CourseResultRow> rows = service.viewCourseResults(unit.id);
            model.setRowCount(0);
            for (CourseResultRow r : rows) {
                model.addRow(new Object[]{r.regNo, r.studentName, r.grade == null ? "(not entered)" : r.grade});
            }
            status.setText(rows.size() + " student(s). Select one, choose a grade and save.");
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
        }
    }

    private void showSelectedGrade() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        Object grade = model.getValueAt(row, 2);
        if (grade != null && ResultService.GRADES.contains(grade.toString())) {
            gradeCombo.setSelectedItem(grade.toString());
        }
    }

    private void saveGrade() {
        Choice unit = selectedUnit();
        int row = table.getSelectedRow();
        if (unit == null || row < 0) {
            UiUtil.showWarning(this, "Please select a student in the table first.");
            return;
        }
        String regNo = model.getValueAt(row, 0).toString();
        try {
            service.saveGrade(staffId, regNo, unit.id, (String) gradeCombo.getSelectedItem());
            loadStudents();
            table.setRowSelectionInterval(row, row);
            status.setText("Saved.");
        } catch (IllegalStateException | IllegalArgumentException e) {
            UiUtil.showWarning(this, e.getMessage());
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
        }
    }
}
