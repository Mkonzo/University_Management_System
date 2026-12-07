package gui;

import entity.UserAccount;
import service.ComplaintService;
import service.DatabaseConnection;
import service.ResultService;
import service.TeachingAssignmentService;
import service.TimetableService;

import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.sql.SQLException;

/** Dashboard for Heads of Department (role: HoD). */
public class HoDDashboard extends BaseDashboard {

    public HoDDashboard(DatabaseConnection db, UserAccount user) {
        super(db, user, "Head of Department Dashboard");
        TeachingAssignmentService assignments = new TeachingAssignmentService(db);
        String deptName = findDepartment(assignments, user.getStaffId());
        if (deptName == null) {
            add(new JLabel("  Your staff record has no department, so no department data can be shown."),
                    BorderLayout.CENTER);
            return;
        }
        TimetableService timetableService = new TimetableService(db);
        ResultService resultService = new ResultService(db);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Department Timetable & Room Allocation", new TimetablePanel(
                () -> timetableService.viewDepartmentTimetable(deptName),
                "Department examination timetable and room allocations for " + deptName + "."));
        tabs.addTab("Department Results", new DepartmentResultsPanel(resultService, deptName));
        tabs.addTab("Teaching Assignments", new TeachingAssignmentsPanel(assignments, deptName));
        // A Head of Department is also a lecturer, so they can handle complaints and grades too:
        tabs.addTab("My Results", new StaffResultsPanel(resultService, user.getStaffId()));
               add(tabs, BorderLayout.CENTER);
    }

    private static String findDepartment(TeachingAssignmentService service, String staffId) {
        try {
            return service.getDepartmentName(staffId);
        } catch (SQLException e) {
            return null;
        }
    }
}
