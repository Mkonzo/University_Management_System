package entity;

/**
 * Represents one row of the Result table.
 * registrationId is BOTH the primary key and a foreign key to StudentRegistration,
 * so one registration has at most one result.
 * The database stores only courseWork and exam. Total and grade are CALCULATED here.
 *
 * ENTITY LAYER RULES: this class only holds data and small calculations.
 * It never talks to the database (no SQL) and never draws Swing screens.
 * The Service classes create these objects and pass them to the GUI.
 */
public class Result {

    // ===== ATTRIBUTES (what the object knows) =====
    private int registrationId;   // primary key + foreign key -> StudentRegistration
    private double courseWork;   // coursework mark (assumed out of 100 - confirm)
    private double exam;   // exam mark (assumed out of 100 - confirm)

    // ===== CONSTRUCTOR (builds the object from raw database values) =====
    public Result(int registrationId, double courseWork, double exam) {
        this.registrationId = registrationId;
        this.courseWork = courseWork;
        this.exam = exam;
    }

    // ===== GETTERS AND SETTERS (read and change the attributes) =====
    public int getRegistrationId() { return registrationId; }
    public void setRegistrationId(int registrationId) { this.registrationId = registrationId; }

    public double getCourseWork() { return courseWork; }
    public void setCourseWork(double courseWork) { this.courseWork = courseWork; }

    public double getExam() { return exam; }
    public void setExam(double exam) { this.exam = exam; }

    // ===== METHODS (what the object can do with its own data) =====
    /** Total = (courseWork x 0.30) + (exam x 0.70)  -- from the Software Design Plan. */
    public double calculateTotal() {
        return (courseWork * 0.30) + (exam * 0.70);
    }

    /**
     * Converts the total into a letter grade.
     * TODO: the university must confirm the official boundaries. These are PLACEHOLDERS.
     */
    public String calculateGrade() {
        double total = calculateTotal();
        if (total >= 70) return "A";
        else if (total >= 60) return "B";
        else if (total >= 50) return "C";
        else if (total >= 40) return "D";
        else return "E";
    }

    /** Returns a ready-to-display summary line (useful for testing). */
    public String viewResult() {
        return String.format("Registration %d | CW: %.1f | Exam: %.1f | Total: %.1f | Grade: %s",
                registrationId, courseWork, exam, calculateTotal(), calculateGrade());
    }

    @Override
    public String toString() {
        return "Result{" +
                "registrationId=" + registrationId +
                ", courseWork=" + courseWork +
                ", exam=" + exam +
                "}";
    }
}
