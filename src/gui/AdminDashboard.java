package gui;

import entity.UserAccount;
import service.DatabaseConnection;
import service.SeatAllocationService;
import service.StudentService;
import service.TimetableService;

import javax.swing.JTabbedPane;
import java.awt.BorderLayout;

/** Dashboard for administrators (role: Admin). */
public class AdminDashboard extends BaseDashboard {

    public AdminDashboard(DatabaseConnection db, UserAccount user) {
        super(db, user, "Admin Dashboard");
        TimetableService timetableService = new TimetableService(db);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Seat Allocation", new SeatAllocationPanel(new SeatAllocationService(db)));
        tabs.addTab("Exam Timetable", new TimetablePanel(timetableService::viewStaffTimetable,
                "All exams and their rooms."));
        tabs.addTab("Register Student", new RegisterStudentPanel(db));
        tabs.addTab("Course Registration", new CourseRegistrationPanel(new StudentService(db)));
        add(tabs, BorderLayout.CENTER);
    }
}
