
    import entity.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;

    public class EntityTest {
        public static void main(String[] args) {
            // 1. Result is a read model; total and grade values come from MySQL generated columns.
            Result r = new Result(1L, new BigDecimal("25.00"), new BigDecimal("52.00"),
                    new BigDecimal("77.00"), "A", "DRAFT", "STAFF-1", null,
                    null, LocalDateTime.now(), LocalDateTime.now());
            System.out.println(r);

            // 2. Department and CourseUnit
            Department dept = new Department("CS", "Computer Science", null);
            System.out.println("Dept has HoD? " + dept.hasHoD());
            CourseUnit cu = new CourseUnit("COMP305", "OOP II", 3, dept);
            System.out.println(cu + " -> deptId " + cu.getHomeDeptId());

            // 3. UserAccount link rules
            UserAccount admin = new UserAccount(1, "admin", "hash123", "Admin", null, null, true, true);
            UserAccount badStudent = new UserAccount(2, "stud1", "hash456", "Student", null, null, true, true);
            System.out.println("Admin valid? " + admin.hasValidLinks());
            System.out.println("Student without studentNo valid? " + badStudent.hasValidLinks());

            // 4. Complaint status handling
            Complaint c = new Complaint(1, "S001", "COMP305", "Marks look wrong", LocalDate.now());
            System.out.println("Status: " + c.getStatus());
            c.updateStatus(Complaint.UNDER_REVIEW);
            System.out.println("Status: " + c.getStatus());

            // 5. Room clash detection
            RoomAllocation a1 = new RoomAllocation(1, "R1", "COMP305", LocalDate.of(2026, 12, 10),
                    LocalTime.of(9, 0), LocalTime.of(11, 0), "Examination");
            RoomAllocation a2 = new RoomAllocation(2, "R1", "COMP310", LocalDate.of(2026, 12, 10),
                    LocalTime.of(10, 0), LocalTime.of(12, 0), "Examination");
            System.out.println("Clash? " + a1.clashesWith(a2));
        }
    }

