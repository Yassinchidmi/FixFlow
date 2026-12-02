CREATE TABLE IF NOT EXISTS part_item (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(64) NOT NULL UNIQUE, name VARCHAR(140) NOT NULL, category VARCHAR(32) NOT NULL, base_price DECIMAL(12,2) NOT NULL, available_stock INT NOT NULL DEFAULT 0 CHECK(available_stock>=0), reserved_count INT NOT NULL DEFAULT 0 CHECK(reserved_count>=0), warehouse VARCHAR(100) NOT NULL
);
CREATE TABLE IF NOT EXISTS part_reservation (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, part_code VARCHAR(64) NOT NULL, ticket_id BIGINT NOT NULL, quantity INT NOT NULL, state VARCHAR(20) NOT NULL, warehouse VARCHAR(100) NOT NULL, unit_price DECIMAL(12,2) NOT NULL, created_at TIMESTAMP NOT NULL, confirmed_at TIMESTAMP, CONSTRAINT uq_part_ticket UNIQUE(part_code,ticket_id)
);

