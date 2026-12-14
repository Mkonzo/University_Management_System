-- ============================================================================
-- ResultsHub - Student Results Management System
-- COMP 305 | MariaDB 11.8 / MySQL 8.0+
--
-- Source basis:
--   Student_Results_Management_System_Software_Design_Plan.docx
--   student_results_class_diagram_classic (1).pdf
--   ResultsHub_Entity_Layer_Guide.pdf
--
-- Reconciled decisions:
--   * A course unit may belong to multiple programmes.
--   * Coursework is recorded out of 30; examination is recorded out of 70.
--   * Total = coursework + examination (no additional weighting).
--   * Grades: A >= 70, B >= 60, C >= 50, D >= 40, otherwise F.
--   * Lecturer approval is required before students can see a result.
--   * Editing an approved result returns it to DRAFT.
--   * Result changes and approvals are recorded in result_history.
--   * Role-to-identity consistency is enforced by the Java authentication layer.
--
-- IMPORTANT:
--   Review this schema against the live Java entity/service SQL before applying
--   it to any database containing data. This script creates a NEW schema and
--   does not migrate, delete, or modify an existing database.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS University
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE University;

-- --------------------------------------------------------------------------
-- 1. Department
-- A department may have many staff members and programmes.
-- HoDStaffID is nullable during setup and is constrained to a staff member
-- belonging to this same department.
-- --------------------------------------------------------------------------
CREATE TABLE department (
    DeptID       VARCHAR(50)  NOT NULL,
    DeptName     VARCHAR(150) NOT NULL,
    HoDStaffID   VARCHAR(50)  NULL,
    PRIMARY KEY (DeptID),
    UNIQUE KEY uq_department_name (DeptName),
    UNIQUE KEY uq_department_hod (HoDStaffID),
    KEY idx_department_hod_dept (HoDStaffID, DeptID)
) ENGINE=InnoDB;

-- --------------------------------------------------------------------------
-- 2. Staff
-- Every staff member belongs to one department.
-- --------------------------------------------------------------------------
CREATE TABLE staff (
    StaffID       VARCHAR(50)  NOT NULL,
    FullName      VARCHAR(200) NOT NULL,
    StaffRank     VARCHAR(150) NULL,
    DateOfBirth   DATE         NOT NULL,
    Gender        VARCHAR(30)  NOT NULL,
    DeptID        VARCHAR(50)  NOT NULL,
    PRIMARY KEY (StaffID),
    UNIQUE KEY uq_staff_id_department (StaffID, DeptID),
    KEY idx_staff_dept (DeptID),
    CONSTRAINT fk_staff_department
      FOREIGN KEY (DeptID) REFERENCES department (DeptID)
      ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- Add the HoD relationship after staff exists. The composite FK guarantees
-- that the designated HoD belongs to the department they head.
ALTER TABLE department
  ADD CONSTRAINT fk_department_hod_same_department
  FOREIGN KEY (HoDStaffID, DeptID)
  REFERENCES staff (StaffID, DeptID)
  ON UPDATE CASCADE ON DELETE RESTRICT;

-- --------------------------------------------------------------------------
-- 3. Programme
-- Each programme is owned by one department.
-- --------------------------------------------------------------------------
CREATE TABLE programme (
    ProgrammeID    VARCHAR(50)  NOT NULL,
    ProgrammeCode  VARCHAR(30)  NOT NULL,
    ProgrammeName  VARCHAR(200) NOT NULL,
    DeptID         VARCHAR(50)  NOT NULL,
    PRIMARY KEY (ProgrammeID),
    UNIQUE KEY uq_programme_code (ProgrammeCode),
    UNIQUE KEY uq_programme_name_dept (ProgrammeName, DeptID),
    UNIQUE KEY uq_programme_id_dept (ProgrammeID, DeptID),
    KEY idx_programme_dept (DeptID),
    CONSTRAINT fk_programme_department
      FOREIGN KEY (DeptID) REFERENCES department (DeptID)
      ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- --------------------------------------------------------------------------
-- 4. Course unit
-- A course unit has one home department. It is not stored once per programme.
-- --------------------------------------------------------------------------
CREATE TABLE courseunit (
    UnitCode      VARCHAR(50)  NOT NULL,
    UnitName      VARCHAR(150) NOT NULL,
    CreditUnits   INT          NOT NULL,
    HomeDeptID    VARCHAR(50)  NOT NULL,
    PRIMARY KEY (UnitCode),
    KEY idx_courseunit_department (HomeDeptID),
    CONSTRAINT chk_courseunit_credit_units CHECK (CreditUnits > 0),
    CONSTRAINT fk_courseunit_department
      FOREIGN KEY (HomeDeptID) REFERENCES department (DeptID)
      ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- --------------------------------------------------------------------------
-- 5. Programme-course unit junction
-- Many-to-many: a programme contains many units; a unit may be shared by
-- multiple programmes.
-- --------------------------------------------------------------------------
CREATE TABLE programme_courseunit (
    ProgrammeID  VARCHAR(50) NOT NULL,
    UnitCode     VARCHAR(50) NOT NULL,
    PRIMARY KEY (ProgrammeID, UnitCode),
    KEY idx_programme_courseunit_unit (UnitCode),
    CONSTRAINT fk_pcu_programme
      FOREIGN KEY (ProgrammeID) REFERENCES programme (ProgrammeID)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_pcu_courseunit
      FOREIGN KEY (UnitCode) REFERENCES courseunit (UnitCode)
      ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- --------------------------------------------------------------------------
-- 6. Student
-- studentNo is the internal/student identity used by the Java model.
-- registrationNo is the institution-facing registration number and is unique.
-- --------------------------------------------------------------------------
CREATE TABLE student (
    StudentNo       VARCHAR(50)  NOT NULL,
    RegistrationNo  VARCHAR(50)  NOT NULL,
    FullName        VARCHAR(200) NOT NULL,
    DateOfBirth     DATE         NOT NULL,
    Nationality     VARCHAR(100) NULL,
    Gender          VARCHAR(30)  NOT NULL,
    ProgrammeID     VARCHAR(50)  NOT NULL,
    AdmissionDate   DATE         NULL,
    StudentStatus   ENUM('ACTIVE', 'SUSPENDED', 'COMPLETED', 'WITHDRAWN')
                    NOT NULL DEFAULT 'ACTIVE',
    PRIMARY KEY (StudentNo),
    UNIQUE KEY uq_student_registration_no (RegistrationNo),
    UNIQUE KEY uq_student_no_programme (StudentNo, ProgrammeID),
    KEY idx_student_programme (ProgrammeID),
    KEY idx_student_name (FullName),
    CONSTRAINT fk_student_programme
      FOREIGN KEY (ProgrammeID) REFERENCES programme (ProgrammeID)
      ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- --------------------------------------------------------------------------
-- 7. Student registration
-- One row represents one student's registration for one unit in one academic
-- year and semester. ProgrammeID is retained here so composite FKs can enforce
-- that the student is registered only for a unit offered by their programme.
-- --------------------------------------------------------------------------
CREATE TABLE studentregistration (
    RegistrationID  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    StudentNo       VARCHAR(50)     NOT NULL,
    ProgrammeID     VARCHAR(50)     NOT NULL,
    CourseCode      VARCHAR(50)     NOT NULL,
    AcademicYear    VARCHAR(20)     NOT NULL,
    Semester        VARCHAR(20)     NOT NULL,
    RegistrationDate DATE           NOT NULL DEFAULT (CURRENT_DATE),
    RegistrationStatus ENUM('REGISTERED', 'DROPPED', 'COMPLETED')
                       NOT NULL DEFAULT 'REGISTERED',
    PRIMARY KEY (RegistrationID),
    UNIQUE KEY uq_student_unit_period
      (StudentNo, CourseCode, AcademicYear, Semester),
    UNIQUE KEY uq_registration_student_unit_period
      (RegistrationID, StudentNo, CourseCode, AcademicYear, Semester),
    KEY idx_registration_course_period (CourseCode, AcademicYear, Semester),
    KEY idx_registration_student_period (StudentNo, AcademicYear, Semester),
    CONSTRAINT fk_registration_student_programme
      FOREIGN KEY (StudentNo, ProgrammeID)
      REFERENCES student (StudentNo, ProgrammeID)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_registration_programme_unit
      FOREIGN KEY (ProgrammeID, CourseCode)
      REFERENCES programme_courseunit (ProgrammeID, UnitCode)
      ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- --------------------------------------------------------------------------
-- 8. Teaching assignment
-- Supports multiple lecturers per unit and multiple units per lecturer.
-- --------------------------------------------------------------------------
CREATE TABLE teachingassignment (
    AssignmentID  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    StaffID       VARCHAR(50)     NOT NULL,
    CourseCode    VARCHAR(50)     NOT NULL,
    AcademicYear  VARCHAR(20)     NOT NULL,
    Semester      VARCHAR(20)     NOT NULL,
    AssignedAt    TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (AssignmentID),
    UNIQUE KEY uq_teaching_assignment
      (StaffID, CourseCode, AcademicYear, Semester),
    KEY idx_teaching_course_period (CourseCode, AcademicYear, Semester),
    CONSTRAINT fk_assignment_staff
      FOREIGN KEY (StaffID) REFERENCES staff (StaffID)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_assignment_courseunit
      FOREIGN KEY (CourseCode) REFERENCES courseunit (UnitCode)
      ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- --------------------------------------------------------------------------
-- 9. Results
-- Exactly one result per student registration.
-- Total and Grade are generated by MySQL from the raw marks, preventing the
-- GUI from supplying inconsistent calculated values.
-- --------------------------------------------------------------------------
CREATE TABLE results (
    RegistrationID  BIGINT UNSIGNED NOT NULL,
    Coursework      DECIMAL(5,2)    NOT NULL,
    Examination     DECIMAL(5,2)    NOT NULL,
    Total           DECIMAL(5,2)
      GENERATED ALWAYS AS (Coursework + Examination) STORED,
    Grade           CHAR(1)
      GENERATED ALWAYS AS (
        CASE
          WHEN Coursework + Examination >= 70 THEN 'A'
          WHEN Coursework + Examination >= 60 THEN 'B'
          WHEN Coursework + Examination >= 50 THEN 'C'
          WHEN Coursework + Examination >= 40 THEN 'D'
          ELSE 'F'
        END
      ) STORED,
    ResultStatus    ENUM('DRAFT', 'APPROVED') NOT NULL DEFAULT 'DRAFT',
    EnteredBy       VARCHAR(50)     NOT NULL,
    ApprovedBy      VARCHAR(50)     NULL,
    ApprovedAt      DATETIME        NULL,
    CreatedAt       TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UpdatedAt       TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
                                      ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (RegistrationID),
    KEY idx_results_status (ResultStatus),
    KEY idx_results_entered_by (EnteredBy),
    KEY idx_results_approved_by (ApprovedBy),
    CONSTRAINT chk_results_coursework CHECK (Coursework BETWEEN 0 AND 30),
    CONSTRAINT chk_results_examination CHECK (Examination BETWEEN 0 AND 70),
    CONSTRAINT fk_results_registration
      FOREIGN KEY (RegistrationID) REFERENCES studentregistration (RegistrationID)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_results_entered_by
      FOREIGN KEY (EnteredBy) REFERENCES staff (StaffID)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_results_approved_by
      FOREIGN KEY (ApprovedBy) REFERENCES staff (StaffID)
      ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- --------------------------------------------------------------------------
-- 10. Result history
-- Append-only audit trail. Create/update/approve actions are recorded by the
-- ResultService in the same transaction as the corresponding result change.
-- For APPROVED actions, mark values may be repeated to show the approved state.
-- --------------------------------------------------------------------------
CREATE TABLE result_history (
    HistoryID       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    RegistrationID  BIGINT UNSIGNED NOT NULL,
    ActionType      ENUM('CREATED', 'UPDATED', 'APPROVED') NOT NULL,
    OldCoursework   DECIMAL(5,2) NULL,
    NewCoursework   DECIMAL(5,2) NOT NULL,
    OldExamination  DECIMAL(5,2) NULL,
    NewExamination  DECIMAL(5,2) NOT NULL,
    OldTotal        DECIMAL(5,2) NULL,
    NewTotal        DECIMAL(5,2) NOT NULL,
    OldGrade        CHAR(1) NULL,
    NewGrade        CHAR(1) NOT NULL,
    OldStatus       ENUM('DRAFT', 'APPROVED') NULL,
    NewStatus       ENUM('DRAFT', 'APPROVED') NOT NULL,
    ChangedBy       VARCHAR(50) NOT NULL,
    ChangedAt       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    Notes           VARCHAR(500) NULL,
    PRIMARY KEY (HistoryID),
    KEY idx_result_history_registration (RegistrationID, ChangedAt),
    KEY idx_result_history_actor (ChangedBy),
    CONSTRAINT fk_result_history_result
      FOREIGN KEY (RegistrationID) REFERENCES results (RegistrationID)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_result_history_staff
      FOREIGN KEY (ChangedBy) REFERENCES staff (StaffID)
      ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- --------------------------------------------------------------------------
-- 11. User accounts
-- Admin: both StudentNo and StaffID NULL.
-- Student: StudentNo populated, StaffID NULL.
-- Staff/HoD: StaffID populated, StudentNo NULL.
-- Unique nullable FKs enforce at most one account per student/staff member.
-- --------------------------------------------------------------------------
CREATE TABLE useraccount (
    UserID             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    Username           VARCHAR(100)    NOT NULL,
    PasswordHash       VARCHAR(255)    NOT NULL,
    Role               ENUM('Admin', 'Student', 'Staff', 'HoD') NOT NULL,
    StudentNo          VARCHAR(50)     NULL,
    StaffID            VARCHAR(50)     NULL,
    MustChangePassword BOOLEAN         NOT NULL DEFAULT TRUE,
    IsActive           BOOLEAN         NOT NULL DEFAULT TRUE,
    CreatedAt          TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UpdatedAt          TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
                                         ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (UserID),
    UNIQUE KEY uq_useraccount_username (Username),
    UNIQUE KEY uq_useraccount_student (StudentNo),
    UNIQUE KEY uq_useraccount_staff (StaffID),
    -- Role-to-identity consistency is enforced by AuthenticationService.
    CONSTRAINT fk_useraccount_student
      FOREIGN KEY (StudentNo) REFERENCES student (StudentNo)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_useraccount_staff
      FOREIGN KEY (StaffID) REFERENCES staff (StaffID)
      ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- --------------------------------------------------------------------------
-- 12. Room
-- --------------------------------------------------------------------------
CREATE TABLE room (
    RoomID       VARCHAR(50)  NOT NULL,
    RoomName     VARCHAR(100) NOT NULL,
    Capacity     INT          NOT NULL,
    PRIMARY KEY (RoomID),
    UNIQUE KEY uq_room_name (RoomName),
    CONSTRAINT chk_room_capacity CHECK (Capacity > 0)
) ENGINE=InnoDB;

-- --------------------------------------------------------------------------
-- 13. Room allocation
-- Each row allocates one room to an assessment.
-- AssessmentKey groups multiple room rows belonging to the same assessment;
-- this avoids introducing a separate Assessment entity in Version 1.
-- --------------------------------------------------------------------------
CREATE TABLE roomallocation (
    AllocationID    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    AssessmentKey   CHAR(36)        NOT NULL,
    CourseUnit      VARCHAR(50)     NOT NULL,
    AcademicYear    VARCHAR(20)     NOT NULL,
    Semester        VARCHAR(20)     NOT NULL,
    AssessmentType  ENUM('CAT', 'TEST', 'EXAM', 'OTHER') NOT NULL,
    RoomID          VARCHAR(50)     NOT NULL,
    AssessmentDate  DATE            NOT NULL,
    StartTime       TIME            NOT NULL,
    EndTime         TIME            NOT NULL,
    ExaminerStaffID VARCHAR(50)     NULL,
    CreatedAt       TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (AllocationID),
    UNIQUE KEY uq_room_assessment_start (RoomID, AssessmentDate, StartTime),
    UNIQUE KEY uq_allocation_assessment_key (AllocationID, AssessmentKey),
    KEY idx_roomallocation_assessment (AssessmentKey),
    KEY idx_roomallocation_course_date (CourseUnit, AssessmentDate),
    KEY idx_roomallocation_period (AcademicYear, Semester),
    CONSTRAINT chk_roomallocation_time CHECK (EndTime > StartTime),
    CONSTRAINT fk_roomallocation_courseunit
      FOREIGN KEY (CourseUnit) REFERENCES courseunit (UnitCode)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_roomallocation_room
      FOREIGN KEY (RoomID) REFERENCES room (RoomID)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_roomallocation_examiner
      FOREIGN KEY (ExaminerStaffID) REFERENCES staff (StaffID)
      ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- --------------------------------------------------------------------------
-- 14. Seat allocation
-- A student receives one seat per AssessmentKey, even when an assessment uses
-- multiple rooms. Unique (AllocationID, SeatNumber) prevents duplicate seats
-- inside one room allocation.
-- --------------------------------------------------------------------------
CREATE TABLE seatallocation (
    SeatAllocationID BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    StudentNo        VARCHAR(50)     NOT NULL,
    AllocationID     BIGINT UNSIGNED NOT NULL,
    AssessmentKey    CHAR(36)        NOT NULL,
    SeatNumber       VARCHAR(20)     NOT NULL,
    AllocatedAt      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (SeatAllocationID),
    UNIQUE KEY uq_seat_per_room (AllocationID, SeatNumber),
    UNIQUE KEY uq_student_per_assessment (StudentNo, AssessmentKey),
    UNIQUE KEY uq_student_per_room (StudentNo, AllocationID),
    KEY idx_seatallocation_assessment (AssessmentKey),
    CONSTRAINT fk_seatallocation_student
      FOREIGN KEY (StudentNo) REFERENCES student (StudentNo)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_seatallocation_roomallocation
      FOREIGN KEY (AllocationID, AssessmentKey)
      REFERENCES roomallocation (AllocationID, AssessmentKey)
      ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- --------------------------------------------------------------------------
-- 15. Complaint
-- A complaint is tied to a particular student registration. Assigned lecturers
-- are determined by TeachingAssignment for the matching unit and period.
-- --------------------------------------------------------------------------
CREATE TABLE complaint (
    ComplaintID          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    RegistrationID       BIGINT UNSIGNED NOT NULL,
    ComplaintDescription TEXT            NOT NULL,
    Response             TEXT            NULL,
    Status               ENUM('Pending', 'Under Review', 'Resolved')
                         NOT NULL DEFAULT 'Pending',
    HandledBy            VARCHAR(50)     NULL,
    DateSubmitted        TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    RespondedAt          DATETIME        NULL,
    UpdatedAt            TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
                                             ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (ComplaintID),
    KEY idx_complaint_registration (RegistrationID),
    KEY idx_complaint_status (Status),
    KEY idx_complaint_handler (HandledBy),
    CONSTRAINT fk_complaint_registration
      FOREIGN KEY (RegistrationID) REFERENCES studentregistration (RegistrationID)
      ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_complaint_handler
      FOREIGN KEY (HandledBy) REFERENCES staff (StaffID)
      ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- ============================================================================
-- END OF SCHEMA
--
-- Rules that must also be enforced in Java services / transactions:
-- 1. Lecturer may enter/edit/approve results only when assigned to the unit
--    for the registration's academic year and semester.
-- 2. Only APPROVED results are visible to the student who owns the registration.
-- 3. Editing an APPROVED result must set it back to DRAFT and clear ApprovedBy
--    and ApprovedAt before a new approval.
-- 4. Insert/update the result and its result_history row in ONE transaction.
-- 5. An APPROVED result must be approved by an eligible lecturer.
-- 6. A student may be seated only if registered for the course unit and period
--    of the associated assessment.
-- 7. Seat allocation must not exceed each room's capacity or the combined
--    capacity of all rooms for the assessment.
-- 8. Prevent overlapping room allocations using a transaction/locking strategy;
--    a simple UNIQUE key cannot detect all time-interval overlaps.
-- 9. HoD department access must be restricted to the department linked to the
--    authenticated HoD's staff record.
-- 10. Do not physically delete historical results, result history, room
--     allocations, registrations, or accounts; use controlled status changes.
-- ============================================================================
