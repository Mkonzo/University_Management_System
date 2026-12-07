package gui;

import service.ResultService;
import service.ResultService.DepartmentResultRow;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.sql.SQLException;
import java.util.List;

/** Head of Department: results of the department's course units (read-only). */
public class DepartmentResultsPanel extends JPanel {

    private final ResultService service;
    private final String deptName;
    private final DefaultTableModel model = UiUtil.readOnlyModel(
            "RegNO", "Student Name", "Course Code", "Course Name", "Grade");
    private final JLabel status = new JLabel(" ");

    public DepartmentResultsPanel(ResultService service, String deptName) {
        super(new BorderLayout(0, 8));
        this.service = service;
        this.deptName = deptName;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton refresh = new JButton("Refresh");
        refresh.addActionListener(e -> load());
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(status, BorderLayout.WEST);
        bottom.add(refresh, BorderLayout.EAST);

        add(new JLabel("Department: " + deptName + "  (read-only - Heads of Department cannot edit results)"),
                BorderLayout.NORTH);
        add(new JScrollPane(UiUtil.makeTable(model)), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
        load();
    }

    private void load() {
        try {
            List<DepartmentResultRow> rows = service.viewDepartmentResults(deptName);
            model.setRowCount(0);
            for (DepartmentResultRow r : rows) {
                model.addRow(new Object[]{r.regNo, r.studentName == null ? "" : r.studentName,
                        r.courseCode, r.courseName, r.grade});
            }
            status.setText(rows.size() + " result(s).");
        } catch (SQLException e) {
            UiUtil.showDatabaseError(this, e);
        }
    }
}
