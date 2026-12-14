package gui;

import entity.Result;
import entity.UserAccount;
import service.DatabaseConnection;
import service.ResultService;
import service.ResultService.CoursePeriod;
import service.ResultService.StudentResultRow;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/** Displays only the authenticated student's approved results. */
public final class StudentResultsPanel extends JPanel {

    private static final String ALL_YEARS = "All academic years";
    private static final String ALL_SEMESTERS = "All semesters";

    private final DatabaseConnection db;
    private final UserAccount student;
    private final JComboBox<String> yearFilter = new JComboBox<>();
    private final JComboBox<String> semesterFilter = new JComboBox<>();
    private final JLabel status = new JLabel("Loading approved results…");
    private final DefaultTableModel model = UiUtil.readOnlyModel("Course Code", "Course Unit",
            "Academic Year", "Semester", "Coursework /30", "Examination /70",
            "Total", "Grade", "Status");
    private final JButton refresh = new JButton("Refresh");
    private boolean busy;
    private boolean updatingFilters;

    public StudentResultsPanel(DatabaseConnection db, UserAccount student) {
        super(new BorderLayout(0, 8));
        this.db = db;
        this.student = student;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.add(new JLabel("Academic year:"));
        filters.add(yearFilter);
        filters.add(new JLabel("Semester:"));
        filters.add(semesterFilter);
        filters.add(refresh);
        add(filters, BorderLayout.NORTH);
        add(UiUtil.scroll(UiUtil.makeTable(model)), BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);

        yearFilter.addActionListener(e -> loadResults());
        semesterFilter.addActionListener(e -> loadResults());
        refresh.addActionListener(e -> loadResults());
        loadPeriods();
    }

    private void loadPeriods() {
        runAsync("Loading available result periods…",
                () -> withService(s -> s.viewApprovedStudentPeriods(student)), periods -> {
            updatingFilters = true;
            yearFilter.removeAllItems();
            semesterFilter.removeAllItems();
            yearFilter.addItem(ALL_YEARS);
            semesterFilter.addItem(ALL_SEMESTERS);
            for (CoursePeriod period : periods) {
                if (!contains(yearFilter, period.academicYear)) yearFilter.addItem(period.academicYear);
                if (!contains(semesterFilter, period.semester)) semesterFilter.addItem(period.semester);
            }
            updatingFilters = false;
            loadResults();
        });
    }

    private static boolean contains(JComboBox<String> combo, String value) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).equals(value)) return true;
        }
        return false;
    }

    public void loadResults() {
        if (busy || updatingFilters) return;
        String year = (String) yearFilter.getSelectedItem();
        String semester = (String) semesterFilter.getSelectedItem();
        if (ALL_YEARS.equals(year)) year = null;
        if (ALL_SEMESTERS.equals(semester)) semester = null;
        String selectedYear = year;
        String selectedSemester = semester;
        runAsync("Loading approved results…",
                () -> withService(s -> s.viewApprovedStudentResults(student, selectedYear, selectedSemester)), rows -> {
                    model.setRowCount(0);
                    for (StudentResultRow row : rows) {
                        Result result = row.result;
                        model.addRow(new Object[]{row.courseCode, row.courseName, row.academicYear,
                                row.semester, result.getCoursework(), result.getExamination(),
                                result.getTotal(), result.getGrade(), result.getResultStatus()});
                    }
                    status.setText(rows.isEmpty()
                            ? "No approved results are available for this period yet."
                            : rows.size() + " approved result(s). Draft results are not shown.");
                });
    }

    private <T> void runAsync(String loading, Callable<T> task, Consumer<T> onSuccess) {
        if (busy) return;
        busy = true;
        refresh.setEnabled(false);
        yearFilter.setEnabled(false);
        semesterFilter.setEnabled(false);
        status.setText(loading);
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
                    model.setRowCount(0);
                    status.setText("Could not load results.");
                    UiUtil.showDatabaseError(StudentResultsPanel.this,
                            cause instanceof SQLException ? (SQLException) cause : new SQLException(cause));
                } finally {
                    busy = false;
                    refresh.setEnabled(true);
                    yearFilter.setEnabled(true);
                    semesterFilter.setEnabled(true);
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
}
