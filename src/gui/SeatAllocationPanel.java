package gui;

import service.Choice;
import service.SeatAllocationService;
import service.SeatAllocationService.SeatRow;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.util.List;

/**
 * Administrator: pick an exam and click Allocate Seats.
 * The table stays EMPTY until you click the button, then it shows SEAT001, SEAT002 ... for every student.
 */
public class SeatAllocationPanel extends JPanel {

    private final SeatAllocationService service;
    private final JComboBox<Choice> examCombo = new JComboBox<>();
    private final JLabel info = new JLabel(" ");
    private final DefaultTableModel model = UiUtil.readOnlyModel("Room", "Seat", "Student No", "Student Name");

    public SeatAllocationPanel(SeatAllocationService service) {
        super(new BorderLayout(0, 8));
        this.service = service;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton allocate = new JButton("Allocate Seats");
        Theme.kind(allocate, "primary");
        allocate.addActionListener(e -> allocate());

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Assessment:"));
        top.add(examCombo);
        top.add(allocate);

        JPanel north = new JPanel(new BorderLayout());
        north.add(top, BorderLayout.NORTH);
        north.add(info, BorderLayout.SOUTH);

        add(north, BorderLayout.NORTH);
        add(UiUtil.scroll(UiUtil.makeTable(model)), BorderLayout.CENTER);
        loadExams();
    }

    private void loadExams() {
        try {
            List<Choice> exams = service.listExams();
            for (Choice c : exams) {
                examCombo.addItem(c);
            }
            if (exams.isEmpty()) {
                info.setText("No exams have a room yet. Add rows to the roomallocation table first.");
                return;
            }
            examCombo.addActionListener(e -> showNumbers());   // added after filling, so it does not fire early
            showNumbers();
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
        }
    }

    private Choice selected() {
        return (Choice) examCombo.getSelectedItem();
    }

    /** Shows how many students and seats there are, and clears the table. */
    private void showNumbers() {
        model.setRowCount(0);
        Choice exam = selected();
        if (exam == null) return;
        try {
            int students = service.countStudents(exam.id);
            int seats = service.checkRoomCapacity(exam.id);
            info.setText("Students: " + students + "   |   Seats in the allocated room(s): " + seats
                    + (students > seats ? "   -  NOT ENOUGH SEATS" : ""));
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
        }
    }

    private void allocate() {
        Choice exam = selected();
        if (exam == null) return;
        try {
            if (!service.viewAllocation(exam.id).isEmpty()) {
                int answer = JOptionPane.showConfirmDialog(this,
                        "Seats were already assigned for this exam. Assign them again from scratch?",
                        "Confirm", JOptionPane.YES_NO_OPTION);
                if (answer != JOptionPane.YES_OPTION) return;
            }
            List<SeatRow> rows = service.allocateSeats(exam.id);
            model.setRowCount(0);
            for (SeatRow r : rows) {
                model.addRow(new Object[]{r.roomName, r.seatNumber, r.studentNo, r.studentName});
            }
            JOptionPane.showMessageDialog(this, rows.size() + " student(s) have been given seats.");
        } catch (IllegalStateException e) {
            UiUtil.showWarning(this, e.getMessage());
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
        }
    }
}
