package gui;

import entity.UserAccount;
import service.ComplaintService;
import service.DatabaseConnection;
import service.ResultService;
import service.TimetableService;

import javax.swing.JTabbedPane;
import java.awt.BorderLayout;

/** Dashboard for lecturers (role: Staff): timetable, results and complaints for the units they teach. */
public class StaffDashboard extends BaseDashboard {

    public StaffDashboard(DatabaseConnection db, UserAccount user) {
        super(db, user, "Staff Dashboard");
        String staffId = user.getStaffId();
        TimetableService timetableService = new TimetableService(db);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Exam Timetable", new TimetablePanel(timetableService::viewStaffTimetable,
                "All exams in the faculty."));
        tabs.addTab("Results", new StaffResultsPanel(new ResultService(db), staffId));
        tabs.addTab("Complaints", new StaffComplaintsPanel(new ComplaintService(db), staffId));
        add(tabs, BorderLayout.CENTER);
    }
}
