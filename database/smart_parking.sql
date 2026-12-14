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

-- One row is stored for each successfully completed parking visit.
CREATE TABLE IF NOT EXISTS parking_tickets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ticket_reference VARCHAR(32) NOT NULL,
    registration_number VARCHAR(32) NOT NULL,
    vehicle_type VARCHAR(10) NOT NULL,
    slot_id VARCHAR(20) NOT NULL,
    entry_time DATETIME NOT NULL,
    exit_time DATETIME NOT NULL,
    parking_hours INT NOT NULL,
    total_amount DECIMAL(10, 2) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_parking_ticket_vehicle
        FOREIGN KEY (registration_number)
        REFERENCES vehicles(registration_number)
        ON DELETE RESTRICT
);

-- One simulated payment belongs to one completed parking ticket.
CREATE TABLE IF NOT EXISTS payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ticket_id BIGINT NOT NULL UNIQUE,
    amount DECIMAL(10, 2) NOT NULL,
    payment_method VARCHAR(10) NOT NULL,
    payment_status VARCHAR(20) NOT NULL,
    paid_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_payment_ticket
        FOREIGN KEY (ticket_id)
        REFERENCES parking_tickets(id)
        ON DELETE RESTRICT
);

-- History is linked to the same database ticket ID as its payment.
CREATE TABLE IF NOT EXISTS parking_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ticket_id BIGINT NOT NULL UNIQUE,
    recorded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_history_ticket
        FOREIGN KEY (ticket_id)
        REFERENCES parking_tickets(id)
        ON DELETE RESTRICT
);
