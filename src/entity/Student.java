package entity;

import java.time.LocalDate;

/**
 * Represents one row of the Student table.
 * Primary key: studentNo. registrationNo should be unique.
 *
 * ENTITY LAYER RULES: this class only holds data and small calculations.
 * It never talks to the database (no SQL) and never draws Swing screens.
 * The Service classes create these objects and pass them to the GUI.
 */
public class Student {

    // ===== ATTRIBUTES (what the object knows) =====
    private String studentNo;   // primary key
    private String registrationNo;   // unique
    private String name;
    private LocalDate dateOfBirth;
    private String gender;
    private String nationality;

    // ===== CONSTRUCTOR (builds the object from raw database values) =====
    public Student(String studentNo, String registrationNo, String name, LocalDate dateOfBirth, String gender, String nationality) {
        this.studentNo = studentNo;
        this.registrationNo = registrationNo;
        this.name = name;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.nationality = nationality;
    }

    // ===== GETTERS AND SETTERS (read and change the attributes) =====
    public String getStudentNo() { return studentNo; }
    public void setStudentNo(String studentNo) { this.studentNo = studentNo; }

    public String getRegistrationNo() { return registrationNo; }
    public void setRegistrationNo(String registrationNo) { this.registrationNo = registrationNo; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getNationality() { return nationality; }
    public void setNationality(String nationality) { this.nationality = nationality; }

    @Override
    public String toString() {
        return "Student{" +
                "studentNo=" + studentNo +
                ", registrationNo=" + registrationNo +
                ", name=" + name +
                ", dateOfBirth=" + dateOfBirth +
                ", gender=" + gender +
                ", nationality=" + nationality +
                "}";
    }
}
