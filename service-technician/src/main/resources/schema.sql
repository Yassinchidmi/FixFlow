CREATE TABLE IF NOT EXISTS technician (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, display_name VARCHAR(120) NOT NULL, zone_codes VARCHAR(120) NOT NULL, certifications VARCHAR(200) NOT NULL, rating DOUBLE NOT NULL, daily_cap INT NOT NULL
);
CREATE TABLE IF NOT EXISTS dispatch_slot (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, technician_id BIGINT NOT NULL, work_date DATE NOT NULL, time_window VARCHAR(32) NOT NULL, state VARCHAR(20) NOT NULL, ticket_id BIGINT, lock_id VARCHAR(48), lock_expires_at TIMESTAMP, version INT NOT NULL DEFAULT 0, CONSTRAINT uq_tech_date_window UNIQUE(technician_id,work_date,time_window)
);
CREATE INDEX IF NOT EXISTS idx_slot_state_date ON dispatch_slot(work_date,state);
