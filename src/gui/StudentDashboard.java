package gui;

import entity.Complaint;
import entity.UserAccount;
import service.ComplaintService;
import service.DatabaseConnection;
import service.ResultService;
import service.ResultService.StudentResultRow;
import service.SeatAllocationService;
import service.TimetableService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.List;

/**
 * The student's window. Two tabs:
 *  - My Results: the U-turn flow in action (Service returns a list, this class fills the table)
 *  - My Complaints: submit a complaint and see the status of earlier ones
 *  - Exam Timetable and My Seat: when and where to sit each exam
 */
public class StudentDashboard extends BaseDashboard {

    private final DefaultTableModel complaintsModel = UiUtil.readOnlyModel(
            "ID", "Course", "Complaint", "Response", "Status", "Date");

    private final JComboBox<String> courseCombo = new JComboBox<>();
    private final JLabel lecturerLabel = new JLabel(" ");
    private final JTextArea descriptionArea = new JTextArea(4, 40);
    private final List<Long> complaintRegistrationIds = new java.util.ArrayList<>();
    private final JButton submitButton = Theme.kind(new JButton("Submit Complaint"), "primary");

    public StudentDashboard(DatabaseConnection db, UserAccount user) {
        super(db, user, "Student Dashboard");
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("My Results", new StudentResultsPanel(db, user));
        tabs.addTab("My Complaints", buildComplaintsTab());

        TimetableService timetableService = new TimetableService(db);
        SeatAllocationService seatService = new SeatAllocationService(db);
        String regNo = user.getStudentNo();
        tabs.addTab("Exam Timetable", new TimetablePanel(
                () -> timetableService.viewStudentTimetable(regNo),
                "Exams for the course units you take."));
        tabs.addTab("My Seat", new SeatRowsPanel(
                () -> seatService.viewSeatAllocation(regNo),
                "Your seat for each exam. The administrator assigns seats before the exam."));
        add(tabs, BorderLayout.CENTER);

        loadComplaintOptions();
        viewComplaints();
    }

    /** Load only approved registrations for the complaint selector. */
    private void loadComplaintOptions() {
        new SwingWorker<List<StudentResultRow>, Void>() {
            @Override protected List<StudentResultRow> doInBackground() throws Exception {
                DatabaseConnection workerDb = new DatabaseConnection();
                try {
                    return new ResultService(workerDb).viewApprovedStudentResults(user, null, null);
                } finally {
                    workerDb.disconnect();
                }
            }

            @Override protected void done() {
                try {
                    List<StudentResultRow> rows = get();
                    courseCombo.removeAllItems();
                    complaintRegistrationIds.clear();
                    for (StudentResultRow row : rows) {
                        courseCombo.addItem(row.courseCode + " - " + row.courseName + " ("
                                + row.academicYear + ", " + row.semester + ")");
                        complaintRegistrationIds.add(row.result.getRegistrationId());
                    }
                    updateConcernedLecturer();
                } catch (Exception e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    showDatabaseError(cause instanceof SQLException ? (SQLException) cause
                            : new SQLException(cause));
                }
            }
        }.execute();
    }

    // ---------------- My Complaints ----------------

    private JPanel buildComplaintsTab() {
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        submitButton.addActionListener(e -> submitComplaint());
        courseCombo.addActionListener(e -> updateConcernedLecturer());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("New complaint"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0; c.gridy = 0; form.add(new JLabel("Course unit:"), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1; form.add(courseCombo, c);
        c.gridx = 0; c.gridy = 1; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        c.anchor = GridBagConstraints.WEST; form.add(new JLabel("Concerned lecturer:"), c);
        c.gridx = 1; form.add(lecturerLabel, c);
        c.gridx = 0; c.gridy = 2; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        c.anchor = GridBagConstraints.NORTHWEST; form.add(new JLabel("What is wrong?"), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        form.add(UiUtil.scroll(descriptionArea), c);
        c.gridx = 1; c.gridy = 3; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        c.anchor = GridBagConstraints.EAST; form.add(submitButton, c);

        JTable table = UiUtil.makeTable(complaintsModel);
        table.getColumnModel().getColumn(0).setMaxWidth(50);

        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panel.add(form, BorderLayout.NORTH);
        panel.add(UiUtil.scroll(table), BorderLayout.CENTER);
        return panel;
    }

    /** Shows which lecturer the complaint will concern (the one who teaches the chosen course unit). */
    private void updateConcernedLecturer() {
        int index = courseCombo.getSelectedIndex();
        if (index < 0 || index >= complaintRegistrationIds.size()) {
            lecturerLabel.setText(" ");
            return;
        }
        long registrationId = complaintRegistrationIds.get(index);
        lecturerLabel.setText("Loading…");
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() throws Exception {
                DatabaseConnection workerDb = new DatabaseConnection();
                try {
                    return new ComplaintService(workerDb).findConcernedLecturers(user, registrationId);
                } finally {
                    workerDb.disconnect();
                }
            }

            @Override protected void done() {
                try {
                    if (index < complaintRegistrationIds.size() && courseCombo.getSelectedIndex() == index
                            && complaintRegistrationIds.get(index) == registrationId) lecturerLabel.setText(get());
                } catch (Exception e) {
                    lecturerLabel.setText(" ");
                }
            }
        }.execute();
    }

    /** Sends the complaint to ComplaintService, then reloads the list. */
    public void submitComplaint() {
        int index = courseCombo.getSelectedIndex();
        if (index < 0 || index >= complaintRegistrationIds.size()) {
            JOptionPane.showMessageDialog(this,
                    "You can only complain about a course that has a published result.");
            return;
        }
        final long registrationId = complaintRegistrationIds.get(index);
        final String description = descriptionArea.getText();
        submitButton.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                DatabaseConnection workerDb = new DatabaseConnection();
                try {
                    new ComplaintService(workerDb).submitComplaint(user, registrationId, description);
                    return null;
                } finally {
                    workerDb.disconnect();
                }
            }

            @Override protected void done() {
                submitButton.setEnabled(true);
                try {
                    get();
                    descriptionArea.setText("");
                    JOptionPane.showMessageDialog(StudentDashboard.this, "Your complaint has been submitted.");
                    viewComplaints();
                } catch (Exception e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    if (cause instanceof IllegalArgumentException || cause instanceof SecurityException) {
                        JOptionPane.showMessageDialog(StudentDashboard.this, cause.getMessage(),
                                "Could not submit complaint", JOptionPane.WARNING_MESSAGE);
                    } else {
                        showDatabaseError(cause instanceof SQLException ? (SQLException) cause
                                : new SQLException(cause));
                    }
                }
            }
        }.execute();
    }

    /** Loads this student's complaints into the table. */
    public void viewComplaints() {
        new SwingWorker<List<Complaint>, Void>() {
            @Override protected List<Complaint> doInBackground() throws Exception {
                DatabaseConnection workerDb = new DatabaseConnection();
                try {
                    return new ComplaintService(workerDb).viewComplaints(user);
                } finally {
                    workerDb.disconnect();
                }
            }

            @Override protected void done() {
                try {
                    List<Complaint> complaints = get();
                    complaintsModel.setRowCount(0);
                    for (Complaint c : complaints) {
                        complaintsModel.addRow(new Object[]{c.getComplaintId(), c.getCourseCode(),
                                c.getComplaintDescription(), c.getResponse() == null ? "(no response yet)" : c.getResponse(),
                                c.getStatus(), c.getDateSubmitted()});
                    }
                } catch (Exception e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    showDatabaseError(cause instanceof SQLException ? (SQLException) cause : new SQLException(cause));
                }
            }
        }.execute();
    }

    private void showDatabaseError(SQLException e) {
        JOptionPane.showMessageDialog(this, "Database problem: " + e.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
    }
}
