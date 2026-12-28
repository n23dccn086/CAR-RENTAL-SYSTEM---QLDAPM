# Kết quả thực thi 480 kịch bản giao diện

Ngày chạy: 28/12/2026. Kết quả từng kịch bản, kèm bằng chứng, nằm trong 10 file đặc tả cùng thư mục.

## 1. Tổng hợp

| File | Số kịch bản | Passed | Failed | Not applicable |
|---|---|---|---|---|
| [01-public-navigation.md](01-public-navigation.md) | 48 | 47 | 0 | 1 |
| [02-authentication.md](02-authentication.md) | 60 | 55 | 0 | 5 |
| [03-account-verification.md](03-account-verification.md) | 24 | 24 | 0 | 0 |
| [04-booking-management.md](04-booking-management.md) | 48 | 39 | 0 | 9 |
| [05-payment-management.md](05-payment-management.md) | 24 | 24 | 0 | 0 |
| [06-vehicle-management.md](06-vehicle-management.md) | 36 | 35 | 0 | 1 |
| [07-owner-operations.md](07-owner-operations.md) | 48 | 46 | 0 | 2 |
| [08-handover-and-driver.md](08-handover-and-driver.md) | 24 | 23 | 0 | 1 |
| [09-reviews-notifications.md](09-reviews-notifications.md) | 48 | 47 | 0 | 1 |
| [10-administration.md](10-administration.md) | 120 | 111 | 0 | 9 |
| **Tổng** | **480** | **451** | **0** | **29** |

Đây là kết quả của bản đã sửa lỗi. Lượt chạy đầu tiên có nhiều kịch bản Failed; các lỗi thật tìm được ghi ở mục 3.

## 2. Cách chạy

- Script Playwright điều khiển Google Chrome thật, chạy 12 loại kịch bản trên 40 route. Không phải người bấm tay từng kịch bản.
- Môi trường riêng: PostgreSQL và Redis trong Docker, đủ 39 migration, dữ liệu mẫu tạo qua API; backend, frontend build từ mã nguồn hiện tại.
- Cả 480 kịch bản của lượt cuối chạy trên cùng một bản build. Loại 1–9 và loại 10–12 dùng hai CSDL mới riêng, vì loại 11 làm thay đổi dữ liệu.
- Loại 8 (co giãn màn hình) đo ở 1280, 768 và 375 px, kiểm tra thanh đầu trang và phần nội dung. Hộp thoại không được đo riêng ở loại này.
- Loại 9 (bàn phím) kiểm tra phím Tab tới được điều khiển và có viền focus, không kiểm tra bằng trình đọc màn hình.
- Loại 12 đổi giá trị ở CSDL, tải lại trang, so giá trị hiện trên màn hình với API, rồi trả lại giá trị cũ.

## 3. Lỗi tìm được và đã sửa

| # | Mức | Lỗi | Cách sửa |
|---|---|---|---|
| 1 | Nghiêm trọng | 6 yêu cầu đặt cùng xe, cùng ngày gửi đồng thời đều được nhận | Khóa dòng xe (và chủ xe, khi có tài xế) trước khi kiểm tra trùng lịch |
| 2 | Nghiêm trọng | 5 lệnh rút toàn bộ số dư gửi đồng thời đều được nhận | Khóa dòng chủ xe trước khi tính số dư |
| 3 | Nghiêm trọng | Duyệt hoàn tiền, duyệt rút tiền gửi đồng thời bị xử lý lặp | Khóa dòng yêu cầu trước khi kiểm tra trạng thái |
| 4 | Cao | Xác nhận thanh toán, đánh giá, đăng ký chủ xe gửi đồng thời bị ghi lặp | Khóa dòng tương ứng; vi phạm dữ liệu duy nhất trả 409 |
| 5 | Cao | `GET /reviews/all` trả dữ liệu cho khách và chủ xe | Chỉ cho Admin |
| 6 | Cao | Trên điện thoại, logo và nút menu nằm ngoài màn hình; nhiều trang tràn ngang | Thêm `styles/responsive.css` |
| 7 | TB | Id không phải số trên URL làm API trả 500 | Trả 400 "Tham số id không hợp lệ" |
| 8 | TB | Mất kết nối máy chủ nhưng 25 màn hình không báo; đăng nhập báo nhầm "sai mật khẩu" | Dải thông báo chung `NetworkBanner` |
| 9 | TB | Trang đặt xe và 2 trang thanh toán không báo khi xe hoặc đơn không tồn tại | Hiện lỗi từ máy chủ |
| 10 | TB | `/owner/dashboard`, `/owner/withdrawals` cho Admin vào nhưng API từ chối | Chỉ cho Chủ xe |
| 11 | Thấp | Thẻ chọn cổng thanh toán và dòng danh sách không dùng được bằng bàn phím; ô nhập không có viền focus | `utils/clickable.js` và viền focus chung |

## 4. Kịch bản không áp dụng

- **Trang chủ không có ô nhập và không có tham số trên URL:** Invalid input or identifier (`/`).
- **Màn hình không hiển thị dữ liệu từ backend:** State consistency (`/login`), State consistency (`/register`), State consistency (`/forgot-password`), State consistency (`/reset-password`), State consistency (`/cars/create`).
- **Mọi vai trò có tài khoản web đều được phép, không có vai trò ngoài quyền:** Unauthorized role (`/profile`), Unauthorized role (`/bookings/:id`), Unauthorized role (`/handover/:id`), Unauthorized role (`/notifications`).
- **Route công khai chỉ chuyển hướng; quyền kiểm tra ở route đích:** Unauthorized role (`/disputes`), Unauthorized role (`/admin/disputes`).
- **Route chỉ chuyển hướng, không tải dữ liệu:** Slow network (`/disputes`), Network failure (`/disputes`), Slow network (`/admin/disputes`), Network failure (`/admin/disputes`).
- **Route chỉ chuyển hướng, không có giao diện riêng:** Responsive layout (`/disputes`), Keyboard navigation (`/disputes`), Responsive layout (`/admin/disputes`), Keyboard navigation (`/admin/disputes`).
- **Route chỉ chuyển hướng, kiểm tra ở route đích:** Invalid input or identifier (`/disputes`), Repeated interaction (`/disputes`), State consistency (`/disputes`), Invalid input or identifier (`/admin/disputes`), Repeated interaction (`/admin/disputes`), State consistency (`/admin/disputes`).
- **Trang chỉ hiển thị số liệu, không có ô nhập hoặc tham số:** Invalid input or identifier (`/owner/dashboard`), Invalid input or identifier (`/admin/dashboard`).
- **Trang chỉ hiển thị số liệu và liên kết, không có thao tác ghi:** Repeated interaction (`/owner/dashboard`).

## 5. Phần chưa kiểm chứng

- Thanh toán chạy ở chế độ giả lập. MoMo sandbox được thử riêng: tạo giao dịch và mở được trang MoMo thật, còn thông báo "đã trả tiền" do script tự ký, chưa trả bằng ứng dụng MoMo.
- Câu trả lời do Gemini sinh ra chưa được kiểm tra vì không có khóa API; phần gợi ý xe và hướng dẫn khẩn cấp không cần Gemini và đã kiểm tra.
