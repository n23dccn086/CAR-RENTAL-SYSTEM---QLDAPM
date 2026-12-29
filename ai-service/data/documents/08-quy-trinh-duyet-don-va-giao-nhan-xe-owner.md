# Quy trình Duyệt đơn và Giao nhận xe dành cho Chủ xe (Owner)

## Bước 1: Tiếp nhận và Duyệt đơn đặt xe
1. Chủ xe nhận thông báo chuông và vào mục "Đơn hàng"
2. Xem thông tin khách hàng, thời gian thuê, địa điểm nhận xe và tiền cọc khách đã thanh toán
3. Quyết định duyệt đơn trong vòng 4 giờ kể từ lúc khách cọc. Quá 4 giờ, hệ thống tự hủy đơn và khách được hoàn 100% cọc:
   - **Bấm Duyệt đơn**: Đơn chuyển sang trạng thái "Đã duyệt", khách nhận được thông báo để chuẩn bị nhận xe
   - **Bấm Từ chối đơn**: Đơn bị hủy, hệ thống tự tạo yêu cầu hoàn 100% tiền cọc cho khách, Admin duyệt thì tiền được hoàn
4. Đối với đơn có tài xế (`WITH_DRIVER`): Hệ thống đã chọn ngẫu nhiên tài xế rảnh lúc khách đặt. Khi Owner duyệt đơn, hệ thống gửi Magic Link cho tài xế, tài xế có 3 giờ để trả lời. Tài xế từ chối hoặc quá hạn thì hệ thống gán tài xế khác, tối đa 5 lần. Tài xế phải nhận chuyến thì mới lập được biên bản giao xe

## Bước 2: Bàn giao xe cho khách (Biên bản Giao xe - Pickup)
1. Gặp khách hàng tại điểm hẹn đúng giờ hẹn
2. Kiểm tra giấy tờ gốc của khách (GPLX, CCCD đối với khách thuê tự lái)
3. Mở chức năng "Biên bản giao xe" trên giao diện đơn hàng:
   - Nhập số công-tơ-mét (Odometer) hiện tại của xe
   - Ghi nhận mức nhiên liệu trong bình (theo vạch xăng)
   - Chụp ảnh 4 góc ngoại quan xe và các vết xước cũ (nếu có)
4. Cả Chủ xe và Khách hàng cùng ký xác nhận điện tử vào Biên bản giao xe
5. Đủ hai chữ ký, trao chìa khóa cho khách, đơn hàng chuyển sang trạng thái "Đang thuê"

## Bước 3: Nhận lại xe khi kết thúc chuyến (Biên bản Nhận xe - Return)
1. Gặp khách kiểm tra xe khi khách hoàn thành chuyến đi
2. Mở "Biên bản nhận xe" trên hệ thống:
   - Nhập số công-tơ-mét khi trả xe
   - Ghi nhận mức nhiên liệu thực tế lúc trả
   - Kiểm tra các va chạm, trầy xước mới phát sinh
3. Hệ thống tự động tính toán phụ phí:
   - **Phí vượt km**: Nếu vượt quá 300 km/ngày (áp dụng chung mọi loại xe), tính theo 3 bậc 5,000đ - 8,000đ - 12,000đ/km
   - **Phí quá giờ**: Nếu khách trả trễ so với giờ hẹn quy định
   - **Phí vệ sinh / xăng**: Nhập bổ sung nếu thiếu xăng hoặc xe quá bẩn
4. Chủ xe và Khách hàng ký xác nhận Biên bản nhận xe. Đủ hai chữ ký, đơn chuyển sang "Đã trả xe" và xe tự động về "Sẵn sàng"

## Bước 4: Hoàn tất đơn hàng và nhận thanh toán
1. Sau khi ký biên bản nhận xe, màn hình bên phía Khách hàng sẽ hiện nút thanh toán
2. Số tiền thanh toán cuối cùng bao gồm: `Số tiền thuê còn lại (sau trừ cọc) + Các phụ phí phát sinh`
3. Sau khi khách thanh toán thành công, đơn hàng chuyển sang trạng thái "Hoàn tất"
4. Doanh thu của đơn (sau khi trừ hoa hồng nền tảng) được cộng vào số dư khả dụng của chủ xe
