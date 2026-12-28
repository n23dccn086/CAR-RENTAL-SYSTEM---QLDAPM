-- Hoa hồng áp dụng cho từng đơn, chốt lúc đơn hoàn tất: Admin đổi hoa hồng sau này không làm đổi thu nhập cũ của chủ xe
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS commission_rate NUMERIC(5,2);

UPDATE bookings SET commission_rate = LEAST(100, COALESCE(
    (SELECT CAST(config_value AS NUMERIC) FROM platform_config
      WHERE config_key = 'commission_rate' AND config_value ~ '^[0-9]{1,3}([.][0-9]+)?$'), 15))
WHERE status = 'COMPLETED' AND commission_rate IS NULL;

-- Form từ chối rút tiền cho nhập tới 500 ký tự
ALTER TABLE withdrawals ALTER COLUMN reject_reason TYPE TEXT;

-- Xe nhập từ Excel bị gán cứng "tự lái" dù chủ xe chưa từng chọn hình thức thuê; dữ liệu mẫu (V26) giữ nguyên
UPDATE cars SET rental_mode = 'BOTH'
WHERE rental_mode = 'SELF_DRIVE' AND extra_km_price = 5000 AND delivery_fee = 100000
  AND cleaning_fee = 0 AND delivery_radius = 20;

-- Thông báo hoàn tiền cũ lưu mã yêu cầu hoàn thay vì mã đơn, nên liên kết "Xem chi tiết đơn" mở nhầm đơn
UPDATE notifications n SET reference_id = r.booking_id
FROM refunds r WHERE n.type = 'REFUND_SUCCESS' AND n.reference_id = r.id;
