DROP DATABASE IF EXISTS medichaindb;
CREATE DATABASE medichaindb CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE medichaindb;

CREATE TABLE pharmacies (
    pharmacy_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    license_number VARCHAR(50) NOT NULL UNIQUE,
    city VARCHAR(80) NOT NULL,
    contact_number VARCHAR(25) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE medicines (
    item_code VARCHAR(30) PRIMARY KEY,
    item_name VARCHAR(150) NOT NULL,
    manufacturer VARCHAR(100) NOT NULL,
    dosage_form ENUM('TABLET', 'SYRUP', 'VACCINE') NOT NULL,
    base_price DECIMAL(10,2) NOT NULL,
    tablets_per_strip INT NULL,
    moisture_sensitive BOOLEAN NULL,
    volume_ml DOUBLE NULL,
    requires_shaking BOOLEAN NULL,
    min_temp_celsius DOUBLE NULL,
    max_temp_celsius DOUBLE NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE medicine_batches (
    batch_code VARCHAR(30) NOT NULL,
    item_code VARCHAR(30) NOT NULL,
    pharmacy_id INT NOT NULL,
    quantity INT NOT NULL,
    mfg_date DATE NOT NULL,
    expiry_date DATE NOT NULL,
    purchase_cost DECIMAL(10,2) NOT NULL,
    aisle INT NULL,
    shelf INT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (batch_code, pharmacy_id),
    CONSTRAINT fk_batch_item FOREIGN KEY (item_code) REFERENCES medicines (item_code) ON DELETE CASCADE,
    CONSTRAINT fk_batch_pharmacy FOREIGN KEY (pharmacy_id) REFERENCES pharmacies (pharmacy_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE transfer_requests (
    request_id INT AUTO_INCREMENT PRIMARY KEY,
    from_pharmacy_id INT NOT NULL,
    to_pharmacy_id INT NOT NULL,
    batch_code VARCHAR(30) NOT NULL,
    quantity INT NOT NULL,
    urgency ENUM('EMERGENCY', 'ROUTINE') NOT NULL,
    status ENUM('PENDING', 'DISPATCHED', 'COMPLETED', 'REJECTED') DEFAULT 'PENDING',
    requested_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    remarks VARCHAR(255),
    CONSTRAINT fk_transfer_from FOREIGN KEY (from_pharmacy_id) REFERENCES pharmacies (pharmacy_id),
    CONSTRAINT fk_transfer_to FOREIGN KEY (to_pharmacy_id) REFERENCES pharmacies (pharmacy_id)
) ENGINE=InnoDB;

INSERT INTO pharmacies (pharmacy_id, name, license_number, city, contact_number) VALUES
(101, 'City Central Pharmacy', 'LIC-NY-9021', 'Manhattan', '+1-555-0101'),
(102, 'North General Medical', 'LIC-NY-9022', 'Bronx', '+1-555-0102'),
(103, 'Metro Health Drugstore', 'LIC-NY-9023', 'Brooklyn', '+1-555-0103'),
(104, 'Queens Care Dispensary', 'LIC-NY-9024', 'Queens', '+1-555-0104');

INSERT INTO medicines (item_code, item_name, manufacturer, dosage_form, base_price, tablets_per_strip, moisture_sensitive, volume_ml, requires_shaking, min_temp_celsius, max_temp_celsius) VALUES
('MED-AMX-500', 'Amoxicillin 500mg', 'Pfizer Labs', 'TABLET', 12.50, 10, TRUE, NULL, NULL, NULL, NULL),
('MED-AZT-250', 'Azithromycin 250mg', 'Teva Pharma', 'TABLET', 18.00, 6, FALSE, NULL, NULL, NULL, NULL),
('MED-PCM-SYR', 'Paracetamol Suspension 100ml', 'GSK Consumer', 'SYRUP', 6.50, NULL, NULL, 100.0, TRUE, NULL, NULL),
('MED-MET-850', 'Metformin 850mg', 'Merck', 'TABLET', 8.20, 15, FALSE, NULL, NULL, NULL, NULL),
('VAC-COVID-01', 'mRNA Vaccine SpikeVax', 'Moderna', 'VACCINE', 45.00, NULL, NULL, NULL, NULL, -20.0, -15.0);

INSERT INTO medicine_batches (batch_code, item_code, pharmacy_id, quantity, mfg_date, expiry_date, purchase_cost, aisle, shelf) VALUES
('MED-2026-B101', 'MED-AMX-500', 101, 150, '2025-06-01', DATE_ADD(CURDATE(), INTERVAL 25 DAY), 10.00, 0, 0),

('MED-2026-B102', 'MED-AMX-500', 102, 12, '2025-10-01', DATE_ADD(CURDATE(), INTERVAL 365 DAY), 10.00, 0, 1),

('MED-2026-B103', 'MED-AZT-250', 102, 120, '2025-07-01', DATE_ADD(CURDATE(), INTERVAL 45 DAY), 15.00, 0, 2),

('MED-2026-B104', 'MED-AZT-250', 103, 5, '2025-09-01', DATE_ADD(CURDATE(), INTERVAL 400 DAY), 15.00, 1, 0),

('MED-2026-B105', 'MED-PCM-SYR', 104, 200, '2025-08-01', DATE_ADD(CURDATE(), INTERVAL 540 DAY), 5.20, 1, 1),

('MED-2026-B106', 'MED-MET-850', 101, 250, '2025-05-01', DATE_ADD(CURDATE(), INTERVAL 300 DAY), 6.80, 1, 2);

INSERT INTO transfer_requests (request_id, from_pharmacy_id, to_pharmacy_id, batch_code, quantity, urgency, status, remarks) VALUES
(1001, 101, 102, 'MED-2026-B101', 40, 'EMERGENCY', 'COMPLETED', 'Redistributed near-expiry surplus to relieve critical shortage'),
(1002, 102, 103, 'MED-2026-B103', 35, 'ROUTINE', 'DISPATCHED', 'Routine stock balancing');
