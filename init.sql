CREATE DATABASE IF NOT EXISTS vehicle_sim;
USE vehicle_sim;

CREATE TABLE IF NOT EXISTS routes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS stops (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    sequence_order INT NOT NULL,
    route_id BIGINT NOT NULL,
    FOREIGN KEY (route_id) REFERENCES routes(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS vehicles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    plate_number VARCHAR(20) NOT NULL UNIQUE,
    vehicle_type VARCHAR(50) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    route_id BIGINT,
    FOREIGN KEY (route_id) REFERENCES routes(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS vehicle_locations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    speed DOUBLE DEFAULT 0,
    heading DOUBLE DEFAULT 0,
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE CASCADE,
    INDEX idx_vehicle_timestamp (vehicle_id, timestamp)
);

-- Ornek rotalar ve duraklar
INSERT INTO routes (name) VALUES ('Sultanahmet - Eminonu Ring');

INSERT INTO stops (name, latitude, longitude, sequence_order, route_id) VALUES
('Sultanahmet Meydani', 41.0054, 28.9768, 1, 1),
('Gulhane Parki', 41.0112, 28.9812, 2, 1),
('Eminonu Iskelesi', 41.0196, 28.9723, 3, 1),
('Beyazit Meydani', 41.0094, 28.9652, 4, 1);

-- Ornek araclar ekle (Istanbul bolgesinde)
INSERT INTO vehicles (plate_number, vehicle_type, status, route_id) VALUES
('34 ABC 001', 'BUS', 'ACTIVE', 1),
('34 DEF 002', 'MINIBUS', 'ACTIVE', NULL),
('34 GHI 003', 'TAXI', 'ACTIVE', NULL),
('34 JKL 004', 'BUS', 'ACTIVE', 1),
('34 MNO 005', 'TAXI', 'ACTIVE', NULL);
