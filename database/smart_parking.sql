CREATE DATABASE IF NOT EXISTS smart_parking;
USE smart_parking;

CREATE TABLE IF NOT EXISTS vehicles (
    registration_number VARCHAR(32) PRIMARY KEY,
    brand VARCHAR(80) NOT NULL,
    vehicle_name VARCHAR(80) NOT NULL,
    vehicle_type VARCHAR(10) NOT NULL
);

CREATE TABLE IF NOT EXISTS customers (
    customer_id INT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    phone_number VARCHAR(20) NOT NULL,
    registration_number VARCHAR(32) NOT NULL,
    CONSTRAINT fk_customer_vehicle
        FOREIGN KEY (registration_number)
        REFERENCES vehicles(registration_number)
        ON DELETE RESTRICT
);