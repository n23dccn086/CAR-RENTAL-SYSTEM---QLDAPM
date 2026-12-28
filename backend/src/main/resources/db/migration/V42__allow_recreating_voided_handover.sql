-- Admin có thể hủy biên bản chưa ký đủ để lập lại; mỗi đơn vẫn chỉ có một biên bản còn hiệu lực cho mỗi loại
ALTER TABLE handover_records DROP CONSTRAINT IF EXISTS uk_booking_type;
CREATE UNIQUE INDEX IF NOT EXISTS uk_handover_active
    ON handover_records (booking_id, handover_type) WHERE status <> 'CANCELLED';
