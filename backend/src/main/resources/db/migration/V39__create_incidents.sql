-- UC-D04 (tài xế báo sự cố) và UC-AI04 (khách báo sự cố khẩn cấp)
CREATE TABLE IF NOT EXISTS incidents (
    id BIGSERIAL PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    reporter_role VARCHAR(20) NOT NULL,
    reporter_id BIGINT NOT NULL,
    incident_type VARCHAR(30) NOT NULL,
    description TEXT NOT NULL,
    location VARCHAR(255),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    resolution_note TEXT,
    resolved_by BIGINT,
    resolved_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_incidents_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_incidents_booking ON incidents(booking_id);
CREATE INDEX IF NOT EXISTS idx_incidents_status ON incidents(status);
