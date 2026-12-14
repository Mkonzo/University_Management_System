package gui;

import entity.Result;
import entity.UserAccount;
import service.DatabaseConnection;
import service.ResultService;
import service.ResultService.CoursePeriod;
import service.ResultService.HistoryRow;
import service.ResultService.LecturerResultRow;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/** Lecturer result entry and approval panel. All database work runs off the EDT. */
public class StaffResultsPanel extends JPanel {

    private static final String SELECT = "Select";

    private final DatabaseConnection db;
    private final UserAccount lecturer;
    private final List<CoursePeriod> assignments = new ArrayList<>();
    private final List<LecturerResultRow> visibleRows = new ArrayList<>();

    private final JComboBox<CourseOption> courseCombo = new JComboBox<>();
    private final JComboBox<String> yearCombo = new JComboBox<>();
    private final JComboBox<String> semesterCombo = new JComboBox<>();
    private final JTextField searchField = new JTextField(18);
    private final JTextField courseworkField = new JTextField(7);
    private final JTextField examinationField = new JTextField(7);
    private final JLabel status = new JLabel("Loading assigned course units…");
    private final DefaultTableModel model = UiUtil.readOnlyModel(
            "Student No.", "Registration No.", "Student Name", "Coursework /30",
            "Examination /70", "Total", "Grade", "Status");
    private final JTable table = UiUtil.makeTable(model);
    private final JButton refreshButton = new JButton("Refresh");
    private final JButton searchButton = new JButton("Search");
    private final JButton saveButton = Theme.kind(new JButton("Save result"), "primary");
    private final JButton approveButton = Theme.kind(new JButton("Approve selected"), "primary");
    private final JButton historyButton = new JButton("View history");
    private boolean updatingFilters;
    private boolean busy;

    public StaffResultsPanel(DatabaseConnection db, UserAccount lecturer) {
        super(new BorderLayout(0, 10));
        this.db = db;
        this.lecturer = lecturer;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.add(new JLabel("Course unit:"));
        filters.add(courseCombo);
        filters.add(new JLabel("Academic year:"));
        filters.add(yearCombo);
        filters.add(new JLabel("Semester:"));
        filters.add(semesterCombo);
        filters.add(new JLabel("Search student:"));
        filters.add(searchField);
        filters.add(searchButton);
        filters.add(refreshButton);

        JPanel entry = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        entry.setBorder(BorderFactory.createTitledBorder("Result marks"));
        entry.add(new JLabel("Coursework (0–30):"));
        entry.add(courseworkField);
        entry.add(new JLabel("Examination (0–70):"));
        entry.add(examinationField);
        entry.add(saveButton);
        entry.add(approveButton);
        entry.add(historyButton);

        JPanel south = new JPanel(new BorderLayout(0, 6));
        south.add(entry, BorderLayout.NORTH);
        south.add(status, BorderLayout.SOUTH);
        add(filters, BorderLayout.NORTH);
        add(UiUtil.scroll(table), BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);

        courseCombo.addActionListener(e -> rebuildYears());
        yearCombo.addActionListener(e -> rebuildSemesters());
        semesterCombo.addActionListener(e -> loadRows());
        searchButton.addActionListener(e -> loadRows());
        searchField.addActionListener(e -> loadRows());
        refreshButton.addActionListener(e -> loadRows());
        saveButton.addActionListener(e -> saveResult());
        approveButton.addActionListener(e -> approveSelected());
        historyButton.addActionListener(e -> showHistory());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) showSelectedResult();
        });
        setActionsEnabled(false);
        loadAssignments();
    }

    private void loadAssignments() {
        runAsync("Loading assignments…", () -> withService(s -> s.viewAssignedCoursePeriods(lecturer)), rows -> {
            assignments.clear();
            assignments.addAll(rows);
            if (rows.isEmpty()) {
                status.setText("No course units are assigned to your staff account.");
                return;
            }
            Map<String, CourseOption> courses = new LinkedHashMap<>();
            for (CoursePeriod p : rows) courses.putIfAbsent(p.courseCode, new CourseOption(p.courseCode, p.courseName));
            updatingFilters = true;
            for (CourseOption option : courses.values()) courseCombo.addItem(option);
            updatingFilters = false;
            rebuildYears();
        });
    }

    private void rebuildYears() {
        if (updatingFilters) return;
        CourseOption course = (CourseOption) courseCombo.getSelectedItem();
        updatingFilters = true;
        yearCombo.removeAllItems();
        if (course != null) {
            for (String year : distinctYears(course.code)) yearCombo.addItem(year);
        }
        updatingFilters = false;
        rebuildSemesters();
    }

    private List<String> distinctYears(String courseCode) {
        List<String> years = new ArrayList<>();
        for (CoursePeriod p : assignments) {
            if (p.courseCode.equals(courseCode) && !years.contains(p.academicYear)) years.add(p.academicYear);
        }
        return years;
    }

    private void rebuildSemesters() {
        if (updatingFilters) return;
        CourseOption course = (CourseOption) courseCombo.getSelectedItem();
        String year = (String) yearCombo.getSelectedItem();
        updatingFilters = true;
        semesterCombo.removeAllItems();
        if (course != null && year != null) {
            for (String semester : distinctSemesters(course.code, year)) semesterCombo.addItem(semester);
        }
        updatingFilters = false;
        loadRows();
    }

    private List<String> distinctSemesters(String courseCode, String year) {
        List<String> semesters = new ArrayList<>();
        for (CoursePeriod p : assignments) {
            if (p.courseCode.equals(courseCode) && p.academicYear.equals(year)
                    && !semesters.contains(p.semester)) semesters.add(p.semester);
        }
        return semesters;
    }

    private CoursePeriod selectedPeriod() {
        CourseOption course = (CourseOption) courseCombo.getSelectedItem();
        String year = (String) yearCombo.getSelectedItem();
        String semester = (String) semesterCombo.getSelectedItem();
        if (course == null || year == null || semester == null) return null;
        for (CoursePeriod period : assignments) {
            if (period.courseCode.equals(course.code) && period.academicYear.equals(year)
                    && period.semester.equals(semester)) return period;
        }
        return null;
    }

    private void loadRows() {
        if (updatingFilters || busy) return;
        CoursePeriod period = selectedPeriod();
        if (period == null) {
            clearRows("Choose an assigned course unit and period.");
            return;
        }
        String search = searchField.getText();
        runAsync("Loading registered students…",
                () -> withService(s -> s.viewLecturerResults(lecturer, period, search)), rows -> {
                    visibleRows.clear();
                    visibleRows.addAll(rows);
                    model.setRowCount(0);
                    for (LecturerResultRow row : rows) {
                        Result result = row.result;
                        model.addRow(new Object[]{row.studentNo, row.registrationNo, row.studentName,
                                result == null ? "" : result.getCoursework(),
                                result == null ? "" : result.getExamination(),
                                result == null ? "" : result.getTotal(),
                                result == null ? "" : result.getGrade(),
                                result == null ? "NOT ENTERED" : result.getResultStatus()});
                    }
                    status.setText(rows.isEmpty() ? "No registered students match this selection."
                            : rows.size() + " registered student(s). Select a student to enter or review marks.");
                    updateSelectedActions();
                });
    }

    private void saveResult() {
        int rowIndex = table.getSelectedRow();
        if (rowIndex < 0 || rowIndex >= visibleRows.size()) {
            UiUtil.showWarning(this, "Select a registered student first.");
            return;
        }
        BigDecimal coursework;
        BigDecimal examination;
        try {
            coursework = parseMark(courseworkField.getText(), "Coursework");
            examination = parseMark(examinationField.getText(), "Examination");
            coursework = ResultService.validateMark(coursework, true);
            examination = ResultService.validateMark(examination, false);
        } catch (IllegalArgumentException e) {
            UiUtil.showWarning(this, e.getMessage());
            return;
        }
        LecturerResultRow row = visibleRows.get(rowIndex);
        boolean updating = row.result != null;
        if (updating && row.result.isApproved()) {
            int answer = JOptionPane.showConfirmDialog(this,
                    "Editing this approved result will return it to DRAFT and hide it from the student until reapproved. Continue?",
                    "Edit approved result", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) return;
        }
        BigDecimal cw = coursework;
        BigDecimal exam = examination;
        runAsync("Saving result and audit history…", () -> withService(s -> updating
                        ? s.updateResult(lecturer, row.registrationId, cw, exam)
                        : s.createResult(lecturer, row.registrationId, cw, exam)), saved -> {
                    status.setText("Saved as " + saved.getResultStatus() + "; total "
                            + saved.getTotal() + ", grade " + saved.getGrade() + ".");
                    loadRows();
                });
    }

    private static BigDecimal parseMark(String text, String label) {
        if (text == null || text.trim().isEmpty()) throw new IllegalArgumentException(label + " is required.");
        try {
            return new BigDecimal(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + " must be a valid number.");
        }
    }

    private void approveSelected() {
        int rowIndex = table.getSelectedRow();
        if (rowIndex < 0 || rowIndex >= visibleRows.size()) {
            UiUtil.showWarning(this, "Select a draft result first.");
            return;
        }
        LecturerResultRow row = visibleRows.get(rowIndex);
        if (row.result == null) {
            UiUtil.showWarning(this, "Enter the marks before approving this result.");
            return;
        }
        if (row.result.isApproved()) {
            UiUtil.showWarning(this, "This result is already approved.");
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Approve the result for " + row.studentName + "? The student will be able to view it.",
                "Confirm result approval", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) return;
        runAsync("Approving result and recording history…",
                () -> withService(s -> s.approveResult(lecturer, row.registrationId)), approved -> {
                    status.setText("Approved. Total " + approved.getTotal() + ", grade " + approved.getGrade() + ".");
                    loadRows();
                });
    }

    private void showSelectedResult() {
        int index = table.getSelectedRow();
        if (index < 0 || index >= visibleRows.size()) {
            courseworkField.setText("");
            examinationField.setText("");
            updateSelectedActions();
            return;
        }
        Result result = visibleRows.get(index).result;
        courseworkField.setText(result == null || result.getCoursework() == null
                ? "" : result.getCoursework().toPlainString());
        examinationField.setText(result == null || result.getExamination() == null
                ? "" : result.getExamination().toPlainString());
        updateSelectedActions();
    }

    private void updateSelectedActions() {
        int index = table.getSelectedRow();
        Result result = index < 0 || index >= visibleRows.size() ? null : visibleRows.get(index).result;
        approveButton.setEnabled(!busy && result != null && !result.isApproved());
        historyButton.setEnabled(!busy && result != null);
        saveButton.setEnabled(!busy && index >= 0 && index < visibleRows.size());
    }

    private void showHistory() {
        int index = table.getSelectedRow();
        if (index < 0 || index >= visibleRows.size() || visibleRows.get(index).result == null) return;
        long registrationId = visibleRows.get(index).registrationId;
        runAsync("Loading result history…", () -> withService(s -> s.viewResultHistory(lecturer, registrationId)),
                rows -> displayHistory(rows));
    }

    private void displayHistory(List<HistoryRow> rows) {
        DefaultTableModel historyModel = UiUtil.readOnlyModel("Action", "Old CW", "New CW", "Old Exam",
                "New Exam", "Old Total", "New Total", "Old Grade", "New Grade", "Old Status",
                "New Status", "Changed By", "Changed At", "Notes");
        for (HistoryRow r : rows) {
            historyModel.addRow(new Object[]{r.actionType, r.oldCoursework, r.newCoursework,
                    r.oldExamination, r.newExamination, r.oldTotal, r.newTotal, r.oldGrade,
                    r.newGrade, r.oldStatus, r.newStatus, r.changedBy, r.changedAt, r.notes});
        }
        JTable historyTable = UiUtil.makeTable(historyModel);
        JDialog dialog = new JDialog(javax.swing.SwingUtilities.getWindowAncestor(this),
                "Result history", JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout(8, 8));
        dialog.add(UiUtil.scroll(historyTable), BorderLayout.CENTER);
        dialog.add(new JLabel(rows.isEmpty() ? "No history entries." : rows.size() + " audit event(s)."),
                BorderLayout.SOUTH);
        dialog.setSize(1100, 360);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void clearRows(String message) {
        visibleRows.clear();
        model.setRowCount(0);
        status.setText(message);
        updateSelectedActions();
    }

    private <T> void runAsync(String loading, Callable<T> task, Consumer<T> onSuccess) {
        if (busy) return;
        busy = true;
        status.setText(loading);
        setActionsEnabled(false);
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return task.call(); }

            @Override protected void done() {
                T value = null;
                boolean succeeded = false;
                try {
                    value = get();
                    succeeded = true;
                } catch (Exception e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    status.setText("Operation failed.");
                    JOptionPane.showMessageDialog(StaffResultsPanel.this, cause.getMessage(),
                            "Results", JOptionPane.ERROR_MESSAGE);
                } finally {
                    busy = false;
                    setActionsEnabled(true);
                    updateSelectedActions();
                }
                if (succeeded) onSuccess.accept(value);
            }
        }.execute();
    }

    private <T> T withService(ServiceCall<T> action) throws Exception {
        DatabaseConnection workerDb = new DatabaseConnection();
        try {
            return action.run(new ResultService(workerDb));
        } finally {
            workerDb.disconnect();
        }
    }

    private interface ServiceCall<T> {
        T run(ResultService service) throws Exception;
    }

    private void setActionsEnabled(boolean enabled) {
        courseCombo.setEnabled(enabled);
        yearCombo.setEnabled(enabled);
        semesterCombo.setEnabled(enabled);
        searchField.setEnabled(enabled);
        searchButton.setEnabled(enabled);
        refreshButton.setEnabled(enabled);
        courseworkField.setEnabled(enabled);
        examinationField.setEnabled(enabled);
        saveButton.setEnabled(enabled);
        approveButton.setEnabled(enabled);
        historyButton.setEnabled(enabled);
    }

    private static final class CourseOption {
        final String code;
        final String name;

        CourseOption(String code, String name) { this.code = code; this.name = name; }
        @Override public String toString() { return code + " - " + name; }
    }
}
