# Quy trình Xét duyệt và Quản trị hệ thống dành cho Admin

## Bước 1: Xét duyệt Xe mới của Chủ xe
1. Truy cập mục "Duyệt xe" trên thanh điều hướng Admin
2. Lọc danh sách theo trạng thái xe, chọn "Chờ duyệt" để xem xe cần xử lý
3. Nhấp vào xe để kiểm tra tính hợp lệ:
   - Thông tin thông số kỹ thuật (Hãng, model, năm sản xuất, số chỗ, biển số xe)
   - Hình ảnh xe rõ ràng, không mờ nhòe, không vi phạm bản quyền
   - Mức giá thuê hợp lý với mặt bằng thị trường
4. Bấm "Duyệt xe" để xe xuất hiện trên Bộ sưu tập cho khách đặt thuê, hoặc bấm "Từ chối" kèm ghi chú lý do để chủ xe cập nhật lại

## Bước 2: Xét duyệt Hồ sơ Đăng ký Chủ xe (Owner Request)
1. Truy cập mục "Duyệt chủ xe" trên thanh điều hướng
2. Xem thông tin hồ sơ của khách hàng gửi yêu cầu nâng cấp tài khoản
3. Kiểm tra thông tin cá nhân, tài khoản ngân hàng và 5 ảnh: CCCD 2 mặt, GPKD / giấy tờ kinh doanh 2 mặt, ảnh selfie cầm CCCD
4. Thực hiện quyết định:
   - **Chấp thuận**: Hệ thống tự động cập nhật Role tài khoản người dùng từ `CUSTOMER` lên `OWNER`. Người dùng nhận thông báo nâng quyền thành công và đăng nhập lại để cập nhật giao diện chủ xe
   - **Từ chối**: Nhập lý do từ chối gửi thông báo cho khách hàng để khách bổ sung hồ sơ nếu cần

## Bước 3: Xác minh Giấy tờ Người dùng (GPLX & CCCD)
1. Truy cập mục "Người dùng" -> Lọc hồ sơ "Chờ duyệt"
2. Kiểm tra bộ 5 ảnh của khách hàng:
   - Mặt trước và mặt sau Căn cước công dân (CCCD)
   - Mặt trước và mặt sau Giấy phép lái xe (GPLX hạng B1/B2 còn hạn)
   - Ảnh chân dung (selfie) chính chủ
3. Nếu hợp lệ: Bấm "Duyệt", cấp quyền cho người dùng được đặt thuê xe tự lái
4. Nếu không hợp lệ: Bấm "Từ chối" kèm mô tả lỗi (ảnh mờ, giấy tờ hết hạn...) để khách chụp lại

## Bước 4: Xét duyệt Yêu cầu Rút tiền
1. Truy cập mục "Duyệt rút tiền"
2. Kiểm tra thông tin số tài khoản nhận tiền và số dư của chủ xe
3. Hợp lệ: Chuyển khoản cho chủ xe, bấm "Duyệt & Chuyển" rồi "Xác nhận giải ngân". Lệnh chuyển sang "Đã chuyển"
4. Không hợp lệ: Bấm "Từ chối" kèm lý do, số tiền được trả lại số dư khả dụng của chủ xe

## Bước 5: Xét duyệt Yêu cầu Hoàn cọc
1. Truy cập mục "Hoàn tiền"
2. Yêu cầu được hệ thống tự tạo khi đơn đã cọc bị hủy, số tiền hoàn đã tính sẵn theo chính sách hoàn cọc
3. Bấm "Duyệt" để ghi nhận đã hoàn, khách nhận được thông báo
4. Hoặc từ chối kèm lý do. Khách có thể gửi lại yêu cầu sau khi bị từ chối
