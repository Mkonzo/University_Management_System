-- MySQL dump 10.13  Distrib 8.0.46, for Win64 (x86_64)
--
-- Host: localhost    Database: UNIVERSITY
-- ------------------------------------------------------
-- Server version	8.0.46

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `complaint`
--

DROP TABLE IF EXISTS `complaint`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `complaint` (
  `complaintId` int NOT NULL AUTO_INCREMENT,
  `studentNo` varchar(50) NOT NULL,
  `courseCode` varchar(50) NOT NULL,
  `complaintDescription` text NOT NULL,
  `response` text,
  `status` enum('Pending','Under Review','Resolved') NOT NULL DEFAULT 'Pending',
  `dateSubmitted` date NOT NULL,
  PRIMARY KEY (`complaintId`),
  KEY `fk_complaint_student` (`studentNo`),
  KEY `fk_complaint_course` (`courseCode`),
  CONSTRAINT `fk_complaint_course` FOREIGN KEY (`courseCode`) REFERENCES `courseunit` (`UnitCode`),
  CONSTRAINT `fk_complaint_student` FOREIGN KEY (`studentNo`) REFERENCES `student` (`RegNO`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `courseunit`
--

DROP TABLE IF EXISTS `courseunit`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `courseunit` (
  `UnitCode` varchar(50) NOT NULL,
  `UnitName` varchar(100) NOT NULL,
  `Grade` char(20) NOT NULL,
  `Department` varchar(100) NOT NULL,
  `Course` varchar(100) NOT NULL,
  PRIMARY KEY (`UnitCode`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `department`
--

DROP TABLE IF EXISTS `department`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `department` (
  `DeptID` varchar(50) NOT NULL,
  `DeptName` varchar(150) NOT NULL,
  `StaffID` varchar(50) NOT NULL,
  `StaffRank` varchar(50) NOT NULL,
  PRIMARY KEY (`DeptID`),
  KEY `StaffID` (`StaffID`),
  KEY `StaffRank` (`StaffRank`),
  CONSTRAINT `department_ibfk_1` FOREIGN KEY (`StaffID`) REFERENCES `staff` (`StaffID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `programme`
--

DROP TABLE IF EXISTS `programme`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `programme` (
  `programmeName` varchar(100) NOT NULL,
  `deptId` varchar(50) NOT NULL,
  PRIMARY KEY (`programmeName`),
  KEY `fk_programme_department` (`deptId`),
  CONSTRAINT `fk_programme_department` FOREIGN KEY (`deptId`) REFERENCES `department` (`DeptID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `results`
--

DROP TABLE IF EXISTS `results`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `results` (
  `RegNO` varchar(50) NOT NULL,
  `Course` varchar(100) NOT NULL,
  `Department` varchar(200) NOT NULL,
  `Grade` char(20) NOT NULL,
  `UnitCode` varchar(50) NOT NULL,
  KEY `UnitCode` (`UnitCode`),
  CONSTRAINT `results_ibfk_1` FOREIGN KEY (`UnitCode`) REFERENCES `courseunit` (`UnitCode`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `room`
--

DROP TABLE IF EXISTS `room`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `room` (
  `RoomID` varchar(50) NOT NULL,
  `RoomName` varchar(100) NOT NULL,
  `Capacity` int NOT NULL,
  PRIMARY KEY (`RoomID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `roomallocation`
--

DROP TABLE IF EXISTS `roomallocation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `roomallocation` (
  `RoomID` varchar(50) NOT NULL,
  `CourseUnit` varchar(150) NOT NULL,
  `Date` date NOT NULL,
  `StartTime` time NOT NULL,
  `EndTime` time NOT NULL,
  `Examiner` varchar(200) NOT NULL,
  PRIMARY KEY (`RoomID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `seatallocation`
--

DROP TABLE IF EXISTS `seatallocation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `seatallocation` (
  `seatAllocationId` int NOT NULL AUTO_INCREMENT,
  `studentNo` varchar(50) NOT NULL,
  `courseCode` varchar(50) NOT NULL,
  `roomId` varchar(50) NOT NULL,
  `seatNumber` varchar(10) NOT NULL,
  PRIMARY KEY (`seatAllocationId`),
  UNIQUE KEY `uq_seat_student` (`courseCode`,`studentNo`),
  UNIQUE KEY `uq_seat_place` (`courseCode`,`roomId`,`seatNumber`),
  KEY `fk_seat_student` (`studentNo`),
  KEY `fk_seat_room` (`roomId`),
  CONSTRAINT `fk_seat_course` FOREIGN KEY (`courseCode`) REFERENCES `courseunit` (`UnitCode`),
  CONSTRAINT `fk_seat_room` FOREIGN KEY (`roomId`) REFERENCES `room` (`RoomID`),
  CONSTRAINT `fk_seat_student` FOREIGN KEY (`studentNo`) REFERENCES `student` (`RegNO`)
) ENGINE=InnoDB AUTO_INCREMENT=103 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `staff`
--

DROP TABLE IF EXISTS `staff`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `staff` (
  `StaffID` varchar(50) NOT NULL,
  `FullName` char(200) NOT NULL,
  `StaffRank` varchar(50) DEFAULT NULL,
  `DateOfBirth` date NOT NULL,
  `Gender` varchar(100) NOT NULL,
  `DeptID` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`StaffID`),
  KEY `fk_staff_department` (`DeptID`),
  CONSTRAINT `fk_staff_department` FOREIGN KEY (`DeptID`) REFERENCES `department` (`DeptID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `student`
--

DROP TABLE IF EXISTS `student`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `student` (
  `RegNO` varchar(50) NOT NULL,
  `FullName` varchar(200) NOT NULL,
  `DateOfBirth` date NOT NULL,
  `Nationality` varchar(150) DEFAULT NULL,
  `Gender` varchar(50) NOT NULL,
  `Course` varchar(100) NOT NULL,
  `SeatNO` varchar(50) NOT NULL,
  PRIMARY KEY (`RegNO`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `studentregistration`
--

DROP TABLE IF EXISTS `studentregistration`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `studentregistration` (
  `registrationId` int NOT NULL AUTO_INCREMENT,
  `studentNo` varchar(50) NOT NULL,
  `courseCode` varchar(50) NOT NULL,
  `registeredOn` date NOT NULL DEFAULT (curdate()),
  PRIMARY KEY (`registrationId`),
  UNIQUE KEY `uq_registration` (`studentNo`,`courseCode`),
  KEY `fk_registration_course` (`courseCode`),
  CONSTRAINT `fk_registration_course` FOREIGN KEY (`courseCode`) REFERENCES `courseunit` (`UnitCode`),
  CONSTRAINT `fk_registration_student` FOREIGN KEY (`studentNo`) REFERENCES `student` (`RegNO`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `teachingassignment`
--

DROP TABLE IF EXISTS `teachingassignment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `teachingassignment` (
  `assignmentId` int NOT NULL AUTO_INCREMENT,
  `staffId` varchar(50) NOT NULL,
  `courseCode` varchar(50) NOT NULL,
  PRIMARY KEY (`assignmentId`),
  UNIQUE KEY `uq_assignment` (`staffId`,`courseCode`),
  KEY `fk_assign_course` (`courseCode`),
  CONSTRAINT `fk_assign_course` FOREIGN KEY (`courseCode`) REFERENCES `courseunit` (`UnitCode`),
  CONSTRAINT `fk_assign_staff` FOREIGN KEY (`staffId`) REFERENCES `staff` (`StaffID`)
) ENGINE=InnoDB AUTO_INCREMENT=36 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `useraccount`
--

DROP TABLE IF EXISTS `useraccount`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `useraccount` (
  `userId` int NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `passwordHash` varchar(255) NOT NULL,
  `role` enum('Admin','Student','Staff','HoD') NOT NULL,
  `studentNo` varchar(50) DEFAULT NULL,
  `staffId` varchar(50) DEFAULT NULL,
  `mustChangePassword` tinyint(1) NOT NULL DEFAULT '1',
  `isActive` tinyint(1) NOT NULL DEFAULT '1',
  PRIMARY KEY (`userId`),
  UNIQUE KEY `uq_user_username` (`username`),
  UNIQUE KEY `uq_user_studentNo` (`studentNo`),
  UNIQUE KEY `uq_user_staffId` (`staffId`),
  CONSTRAINT `fk_user_staff` FOREIGN KEY (`staffId`) REFERENCES `staff` (`StaffID`),
  CONSTRAINT `fk_user_student` FOREIGN KEY (`studentNo`) REFERENCES `student` (`RegNO`),
  CONSTRAINT `chk_user_links` CHECK ((((`role` = _utf8mb4'Admin') and (`studentNo` is null) and (`staffId` is null)) or ((`role` = _utf8mb4'Student') and (`studentNo` is not null) and (`staffId` is null)) or ((`role` in (_utf8mb4'Staff',_utf8mb4'HoD')) and (`staffId` is not null) and (`studentNo` is null))))
) ENGINE=InnoDB AUTO_INCREMENT=20 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping routines for database 'UNIVERSITY'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-14  9:57:17
