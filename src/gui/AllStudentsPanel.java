package gui;

import service.StudentService;
import service.StudentService.StudentDetail;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Administrator: every student of every department (each student belongs to ONE department). Search, filter by department,
 * click a column title to sort, and delete the selected student.
 */
public class AllStudentsPanel extends JPanel implements Refreshable {

    private static final String ALL_DEPARTMENTS = "All departments";

    private final StudentService service;
    private final DefaultTableModel model = UiUtil.readOnlyModel(
            "Student No", "Registration No", "Student Name", "Programme", "Department", "Gender", "Nationality", "Date of Birth");
    private final JTable table = UiUtil.makeTable(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private final JTextField searchField = new JTextField(18);
    private final JComboBox<String> departmentCombo = new JComboBox<>();
    private final JLabel count = new JLabel(" ");

    public AllStudentsPanel(StudentService service) {
        super(new BorderLayout(0, 10));
        this.service = service;
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        table.setRowSorter(sorter);
        int[] widths = {135, 150, 170, 230, 220, 90, 110, 120};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(e -> refresh());
        JButton deleteButton = Theme.kind(new JButton("Withdraw selected student"), "danger");
        deleteButton.addActionListener(e -> deleteSelected());

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        toolbar.setOpaque(false);
        toolbar.add(new JLabel("Search:"));
        toolbar.add(searchField);
        toolbar.add(new JLabel("Department:"));
        toolbar.add(departmentCombo);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(refreshButton);
        buttons.add(deleteButton);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(toolbar, BorderLayout.WEST);
        top.add(buttons, BorderLayout.EAST);

        count.setForeground(Theme.MUTED);
        add(top, BorderLayout.NORTH);
        add(UiUtil.scroll(table), BorderLayout.CENTER);
        add(count, BorderLayout.SOUTH);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        loadDepartments();
        refresh();
    }

    private void loadDepartments() {
        try {
            departmentCombo.addItem(ALL_DEPARTMENTS);
            for (String d : service.listDepartments()) {
                departmentCombo.addItem(d);
            }
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
        }
        departmentCombo.addActionListener(e -> applyFilter());
    }

    @Override
    public void refresh() {
        try {
            List<StudentDetail> rows = service.viewAllStudents();
            model.setRowCount(0);
            for (StudentDetail s : rows) {
                model.addRow(new Object[]{s.studentNo, s.regNo, s.name, s.programme, s.departments, s.gender,
                        s.nationality, UiUtil.formatDate(s.dateOfBirth)});
            }
            applyFilter();
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
        }
    }

    private void applyFilter() {
        List<RowFilter<DefaultTableModel, Integer>> filters = new ArrayList<>();
        String text = searchField.getText().trim();
        if (!text.isEmpty()) {
            filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(text), 0, 1, 2, 3));
        }
        String department = (String) departmentCombo.getSelectedItem();
        if (department != null && !ALL_DEPARTMENTS.equals(department)) {
            filters.add(RowFilter.regexFilter("^" + Pattern.quote(department) + "$", 4));
        }
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
        count.setText(table.getRowCount() + " of " + model.getRowCount() + " students shown");
    }

    private void deleteSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiUtil.showWarning(this, "Select a student in the table first.");
            return;
        }
        int row = table.convertRowIndexToModel(viewRow);
        String studentNo = model.getValueAt(row, 0).toString();
        String regNo = model.getValueAt(row, 1).toString();
        String name = model.getValueAt(row, 2).toString();
        try {
            String related = service.describeRelatedRecords(studentNo);
            String message = "Withdraw " + name + " (" + regNo + ")?\n\n"
                    + "Their account will be deactivated and active registrations dropped. "
                    + "Results, history, complaints, and account records are retained.\n\n" + related;
            Object[] options = {"Withdraw", "Cancel"};
            int choice = JOptionPane.showOptionDialog(this, message, "Withdraw student",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE, null, options, options[1]);
            if (choice != 0) {
                return;
            }
            service.deleteStudent(studentNo);
            refresh();
            JOptionPane.showMessageDialog(this, name + " has been withdrawn.");
        } catch (IllegalStateException e) {
            UiUtil.showWarning(this, e.getMessage());
            refresh();
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
        }
    }
}
