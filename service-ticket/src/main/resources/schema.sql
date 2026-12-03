CREATE TABLE IF NOT EXISTS repair_ticket (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, ticket_number VARCHAR(40) NOT NULL UNIQUE, customer_id BIGINT NOT NULL, appliance_id BIGINT NOT NULL, address_id BIGINT NOT NULL, technician_id BIGINT, slot_id BIGINT, slot_lock_id VARCHAR(48), service_date DATE, time_window VARCHAR(32), part_code VARCHAR(64), reservation_id BIGINT, authorization_amount DECIMAL(12,2), state VARCHAR(32) NOT NULL, priority VARCHAR(20) NOT NULL, fault_code VARCHAR(48) NOT NULL, description VARCHAR(1000), diagnosis VARCHAR(1600), diagnostic_fee DECIMAL(12,2) NOT NULL, estimate DECIMAL(12,2), quote DECIMAL(12,2), price_cap DECIMAL(12,2), labour_amount DECIMAL(12,2), part_unit_price DECIMAL(12,2), cancellation_fee DECIMAL(12,2), sla_deadline TIMESTAMP, created_at TIMESTAMP NOT NULL, updated_at TIMESTAMP NOT NULL, dispatch_at TIMESTAMP, completed_at TIMESTAMP, rework_parent_id BIGINT, active_appliance_id BIGINT UNIQUE, idempotency_key VARCHAR(180) UNIQUE, failure_message VARCHAR(500), sla_breached BOOLEAN NOT NULL DEFAULT FALSE, credit_issued BOOLEAN NOT NULL DEFAULT FALSE, version INT NOT NULL DEFAULT 0, zone_code VARCHAR(40), customer_name VARCHAR(120), appliance_summary VARCHAR(180), technician_name VARCHAR(120)
);
CREATE INDEX IF NOT EXISTS idx_ticket_sla_state ON repair_ticket(sla_deadline,state);
CREATE INDEX IF NOT EXISTS idx_ticket_customer_created ON repair_ticket(customer_id,created_at);
CREATE TABLE IF NOT EXISTS ticket_event (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, ticket_id BIGINT NOT NULL, from_state VARCHAR(32), to_state VARCHAR(32) NOT NULL, note VARCHAR(600) NOT NULL, actor VARCHAR(80) NOT NULL, created_at TIMESTAMP NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_ticket_event_ticket ON ticket_event(ticket_id,created_at);
CREATE TABLE IF NOT EXISTS ticket_invoice (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, ticket_id BIGINT NOT NULL UNIQUE, diagnostic_fee DECIMAL(12,2) NOT NULL, labour DECIMAL(12,2) NOT NULL, parts DECIMAL(12,2) NOT NULL, credit DECIMAL(12,2) NOT NULL, total DECIMAL(12,2) NOT NULL, warranty_until DATE NOT NULL
);

CREATE TABLE IF NOT EXISTS technician_settlement (ticket_id BIGINT PRIMARY KEY, technician_id BIGINT NOT NULL, amount DECIMAL(12,2) NOT NULL, acknowledged_by BIGINT NOT NULL, acknowledged_at TIMESTAMP NOT NULL);
