-- Phân biệt tài xế bị Admin khóa với tài xế chủ xe tự cho nghỉ, để chủ xe không tự mở khóa của Admin.
-- Hibernate có thể đã tạo cột trước (không có mặc định) nên đặt lại từng ràng buộc.
ALTER TABLE drivers ADD COLUMN IF NOT EXISTS locked_by_admin BOOLEAN;
ALTER TABLE drivers ALTER COLUMN locked_by_admin SET DEFAULT FALSE;
UPDATE drivers SET locked_by_admin = FALSE WHERE locked_by_admin IS NULL;
ALTER TABLE drivers ALTER COLUMN locked_by_admin SET NOT NULL;

-- Khóa theo tài khoản trùng số điện thoại: mở khóa tài khoản thì mở theo
ALTER TABLE drivers ADD COLUMN IF NOT EXISTS locked_with_account BOOLEAN;
ALTER TABLE drivers ALTER COLUMN locked_with_account SET DEFAULT FALSE;
UPDATE drivers SET locked_with_account = FALSE WHERE locked_with_account IS NULL;
ALTER TABLE drivers ALTER COLUMN locked_with_account SET NOT NULL;

-- Dữ liệu cũ không biết ai đã khóa; tài khoản cùng số đang bị khóa thì coi như Admin khóa cho an toàn
UPDATE drivers d
SET locked_by_admin = TRUE, locked_with_account = TRUE
FROM users u
WHERE u.phone = d.phone
  AND d.status = 'INACTIVE'
  AND d.locked_by_admin = FALSE
  AND (u.is_active = FALSE OR u.deleted_at IS NOT NULL);
