-- MySQL dump 10.13  Distrib 8.4.13, for macos26.6 (arm64)
--
-- Host: localhost    Database: medichaindb
-- ------------------------------------------------------
-- Server version	8.4.13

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
-- Table structure for table `medicine_batches`
--

DROP TABLE IF EXISTS `medicine_batches`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `medicine_batches` (
  `batch_code` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `item_code` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `pharmacy_id` int NOT NULL,
  `quantity` int NOT NULL,
  `mfg_date` date NOT NULL,
  `expiry_date` date NOT NULL,
  `purchase_cost` decimal(10,2) NOT NULL,
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `aisle` int DEFAULT NULL,
  `shelf` int DEFAULT NULL,
  PRIMARY KEY (`batch_code`,`pharmacy_id`),
  KEY `fk_batch_pharmacy` (`pharmacy_id`),
  CONSTRAINT `fk_batch_pharmacy` FOREIGN KEY (`pharmacy_id`) REFERENCES `pharmacies` (`pharmacy_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `medicine_batches`
--

LOCK TABLES `medicine_batches` WRITE;
/*!40000 ALTER TABLE `medicine_batches` DISABLE KEYS */;
INSERT INTO `medicine_batches` VALUES ('MED-2026-B101','MED-AMX-500',101,55,'2025-06-01','2027-01-05',10.00,'2026-12-11 08:45:18',0,0),('MED-2026-B101','MED-AMX-500',102,16,'2025-06-01','2027-01-05',10.00,'2026-12-12 06:26:11',1,0),('MED-2026-B101','MED-AMX-500',103,20,'2025-06-01','2027-01-05',10.00,'2026-12-14 15:21:42',2,0),('MED-2026-B101','MED-AMX-500',104,20,'2025-06-01','2027-01-05',10.00,'2026-12-14 15:24:24',2,1),('MED-2026-B102','MED-AMX-500',102,12,'2025-10-01','2027-12-11',10.00,'2026-12-11 08:45:18',0,1),('MED-2026-B103','MED-AZT-250',102,120,'2025-07-01','2027-01-25',15.00,'2026-12-11 08:45:18',0,2),('MED-2026-B104','MED-AZT-250',103,5,'2025-09-01','2028-01-15',15.00,'2026-12-11 08:45:18',0,3),('MED-2026-B105','MED-PCM-SYR',104,200,'2025-08-01','2028-06-03',5.20,'2026-12-11 08:45:18',0,4),('MED-2026-B106','MED-MET-850',101,49,'2025-05-01','2027-10-07',6.80,'2026-12-11 08:45:18',0,5),('MED-2026-B201','MED-AMX-500',101,80,'2025-01-15','2027-01-15',12.50,'2026-12-12 06:27:04',1,1),('MED-2026-B202','MED-AZT-250',103,60,'2025-02-10','2027-02-10',18.00,'2026-12-12 06:27:04',1,2),('MED-2026-B203','MED-PCM-SYR',102,120,'2025-03-01','2027-03-01',6.50,'2026-12-12 06:27:04',1,3),('MED-2026-B207','MED-CIP-500',104,95,'2025-04-12','2027-04-12',14.20,'2026-12-12 06:27:04',1,4),('MED-2026-B208','MED-IBU-401',106,50,'2026-12-08','2027-12-08',5.00,'2026-12-12 06:33:21',1,5),('MED-2027-B202','MED-ABC-700',107,400,'2027-01-19','2028-01-19',20.00,'2026-12-14 15:34:37',2,2);
/*!40000 ALTER TABLE `medicine_batches` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `medicines`
--

DROP TABLE IF EXISTS `medicines`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `medicines` (
  `item_code` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `item_name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `manufacturer` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `dosage_form` enum('TABLET','SYRUP','VACCINE') COLLATE utf8mb4_unicode_ci NOT NULL,
  `base_price` decimal(10,2) NOT NULL,
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `tablets_per_strip` int DEFAULT NULL,
  `moisture_sensitive` tinyint(1) DEFAULT NULL,
  `volume_ml` double DEFAULT NULL,
  `requires_shaking` tinyint(1) DEFAULT NULL,
  `min_temp_celsius` double DEFAULT NULL,
  `max_temp_celsius` double DEFAULT NULL,
  PRIMARY KEY (`item_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `medicines`
--

LOCK TABLES `medicines` WRITE;
/*!40000 ALTER TABLE `medicines` DISABLE KEYS */;
INSERT INTO `medicines` VALUES ('MED-ABC-700','BOROSIL','ARYAN','TABLET',20.00,'2026-12-14 15:32:36',10,0,NULL,NULL,NULL,NULL),('MED-AMX-500','Amoxicillin 500mg','Pfizer Labs','TABLET',12.50,'2026-12-11 08:45:18',NULL,NULL,NULL,NULL,NULL,NULL),('MED-AZT-250','Azithromycin 250mg','Teva Pharma','TABLET',18.00,'2026-12-11 08:45:18',NULL,NULL,NULL,NULL,NULL,NULL),('MED-CIP-500','Ciprofloxacin 500mg','Bayer','TABLET',180.00,'2026-12-14 15:21:24',10,0,NULL,NULL,NULL,NULL),('MED-IBU-401','Cofsil','Ambani','SYRUP',5.00,'2026-12-12 06:31:13',NULL,NULL,NULL,NULL,NULL,NULL),('MED-MET-850','Metformin 850mg','Merck','TABLET',8.20,'2026-12-11 08:45:18',NULL,NULL,NULL,NULL,NULL,NULL),('MED-PCM-SYR','Paracetamol Suspension 100ml','GSK Consumer','SYRUP',6.50,'2026-12-11 08:45:18',NULL,NULL,NULL,NULL,NULL,NULL),('VAC-COVID-01','mRNA Vaccine SpikeVax','Moderna','VACCINE',45.00,'2026-12-11 08:45:18',NULL,NULL,NULL,NULL,NULL,NULL);
/*!40000 ALTER TABLE `medicines` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `pharmacies`
--

DROP TABLE IF EXISTS `pharmacies`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pharmacies` (
  `pharmacy_id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `license_number` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `city` varchar(80) COLLATE utf8mb4_unicode_ci NOT NULL,
  `contact_number` varchar(25) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`pharmacy_id`),
  UNIQUE KEY `license_number` (`license_number`)
) ENGINE=InnoDB AUTO_INCREMENT=108 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `pharmacies`
--

LOCK TABLES `pharmacies` WRITE;
/*!40000 ALTER TABLE `pharmacies` DISABLE KEYS */;
INSERT INTO `pharmacies` VALUES (101,'City Central Pharmacy','LIC-NY-9021','Manhattan','+1-555-0101','2026-12-11 08:45:18'),(102,'North General Medical','LIC-NY-9022','Bronx','+1-555-0102','2026-12-11 08:45:18'),(103,'Metro Health Drugstore','LIC-NY-9023','Brooklyn','+1-555-0103','2026-12-11 08:45:18'),(104,'Queens Care Dispensary','LIC-NY-9024','Queens','+1-555-0104','2026-12-11 08:45:18'),(105,'Prabnoorph','LIC-NY-9034','Patiala','7000940654','2026-12-11 08:49:40'),(106,'AryanPh','LIC-NY-9028','Chandigarh','7696738930','2026-12-12 06:30:08'),(107,'G3ph','LIC-CH-9095','Patila','8799424352','2026-12-14 15:31:42');
/*!40000 ALTER TABLE `pharmacies` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `transfer_requests`
--

DROP TABLE IF EXISTS `transfer_requests`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `transfer_requests` (
  `request_id` int NOT NULL AUTO_INCREMENT,
  `from_pharmacy_id` int NOT NULL,
  `to_pharmacy_id` int NOT NULL,
  `batch_code` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  `quantity` int NOT NULL,
  `urgency` enum('EMERGENCY','ROUTINE') COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` enum('PENDING','DISPATCHED','COMPLETED','REJECTED') COLLATE utf8mb4_unicode_ci DEFAULT 'PENDING',
  `requested_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `remarks` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`request_id`),
  KEY `fk_transfer_from` (`from_pharmacy_id`),
  KEY `fk_transfer_to` (`to_pharmacy_id`),
  CONSTRAINT `fk_transfer_from` FOREIGN KEY (`from_pharmacy_id`) REFERENCES `pharmacies` (`pharmacy_id`),
  CONSTRAINT `fk_transfer_to` FOREIGN KEY (`to_pharmacy_id`) REFERENCES `pharmacies` (`pharmacy_id`)
) ENGINE=InnoDB AUTO_INCREMENT=1012 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `transfer_requests`
--

LOCK TABLES `transfer_requests` WRITE;
/*!40000 ALTER TABLE `transfer_requests` DISABLE KEYS */;
INSERT INTO `transfer_requests` VALUES (1001,101,102,'MED-2026-B101',40,'EMERGENCY','COMPLETED','2026-12-11 08:45:18','Redistributed near-expiry surplus to relieve critical shortage'),(1002,102,103,'MED-2026-B103',35,'ROUTINE','DISPATCHED','2026-12-11 08:45:18','Routine stock balancing'),(1003,101,102,'MED-2026-B101',8,'ROUTINE','COMPLETED','2026-12-12 00:56:11','Delivered and accepted at facility #102'),(1004,101,102,'MED-2026-B101',10,'EMERGENCY','COMPLETED','2026-12-12 00:59:06','Test transfer'),(1005,101,102,'MED-2026-B101',8,'EMERGENCY','COMPLETED','2026-12-14 09:36:17','Delivered and accepted at facility #102'),(1006,101,102,'MED-2026-B101',8,'EMERGENCY','COMPLETED','2026-12-14 09:43:04','Delivered and accepted at facility #102'),(1007,101,102,'MED-2026-B101',3,'EMERGENCY','COMPLETED','2026-12-14 09:43:55','Delivered and accepted at facility #102'),(1008,101,102,'MED-2026-B101',8,'EMERGENCY','COMPLETED','2026-12-14 09:45:47','Delivered and accepted at facility #102'),(1009,101,103,'MED-2026-B101',20,'EMERGENCY','COMPLETED','2026-12-14 09:51:43','Delivered and accepted at facility #103'),(1010,101,104,'MED-2026-B101',20,'ROUTINE','COMPLETED','2026-12-14 09:54:24','Delivered and accepted at facility #104'),(1011,101,102,'MED-2026-B101',10,'EMERGENCY','COMPLETED','2026-12-14 10:00:08','Test transfer');
/*!40000 ALTER TABLE `transfer_requests` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-15 10:20:50
