# Tổng hợp sửa lỗi qua 8 vòng review

Phạm vi: các commit ngày 28/12/2026 và 3 luồng chính là đặt xe, hoàn cọc, rút tiền. Code nằm trên nhánh `feature/fix-bug-6`.

Cách đọc nhanh: xem mục 1 để biết tổng số, mục 2–6 để hiểu từng luồng chạy thế nào sau khi sửa, mục 7 để tra từng lỗi theo vòng.

## 1. Tổng quan

| Vòng | Important | Có sẵn từ trước | Tổng | Đã sửa |
|---|---|---|---|---|
| 1 | 5 | 17 | 22 | 22 |
| 2 | 3 | 12 | 15 | 15 |
| 3 | 5 | 7 | 12 | 12 |
| 4 | 5 | 7 | 12 | 12 |
| 5 | 7 | 5 | 12 | 12 |
| 6 | 1 | 9 | 10 | 8 |
| 7 | 4 | 6 | 10 | 9 |
| 8 | 2 | 1 | 3 | 3 |
| **Tổng** | **32** | **64** | **96** | **93** |

- **Important**: lỗi do phần code đang review gây ra hoặc làm nặng thêm.
- **Có sẵn từ trước**: lỗi đã nằm trong code cũ, review phát hiện thêm. Mức này không có nghĩa là nhẹ, nhiều lỗi bảo mật và lỗi tiền nằm ở đây.
- 3 lỗi chưa sửa vì muốn sửa phải thêm luồng mới hoặc đổi chính sách, xem mục 9. Đợt sửa này chỉ sửa lỗi trên luồng cũ, không thêm bước nào.
- Các bản sửa của vòng 8 đã qua test nhưng chưa có vòng review nào soát lại.

Kiểm tra sau khi sửa xong:

| Kiểm tra | Kết quả |
|---|---|
| Test backend (đơn vị và tích hợp) | 180/180 đạt |
| Test chatbot | 59/59 đạt |
| ESLint và build web | Không lỗi |
| Chạy thật 3 luồng tiền trên CSDL mới | 63/63 đạt |
| Chạy thật các bản sửa vòng 6–8 (biên bản, khóa tài xế, phiên đăng nhập) | Đạt |
| Mở 8 màn hình bị ảnh hưởng trên Chrome | 8/8 đạt |

## 2. Luồng đặt xe

```mermaid
stateDiagram-v2
    [*] --> PENDING: Khách đặt xe
    PENDING --> PAID: Trả cọc
    PENDING --> CANCELLED: Quá 12 giờ chưa cọc
    PAID --> APPROVED: Chủ xe duyệt hoặc tài xế nhận chuyến
    PAID --> CANCELLED: Quá 4 giờ chưa duyệt (hoàn 100%)
    APPROVED --> RENTED: Hai bên ký biên bản giao xe
    APPROVED --> CANCELLED: Khách hủy hoặc chủ xe từ chối
    RENTED --> RETURNED: Hai bên ký biên bản trả xe
    RETURNED --> COMPLETED: Trả nốt tiền
    COMPLETED --> [*]
```

### Bước 1: Đặt xe và trả cọc

Code chính: `BookingServiceImpl.createBooking`, `PaymentServiceImpl.createPayment` và `applySuccess`.

| Trước khi sửa | Sau khi sửa |
|---|---|
| Khách có thể gửi loại thanh toán `FULL` với số tiền tự đặt, hệ thống tự tạo yêu cầu hoàn đúng số đó | Chỉ nhận `DEPOSIT` và `REMAINING`; số tiền luôn do server tính từ đơn |
| Trả cọc được sau giờ nhận xe | Chặn. Nếu tiền MoMo về trễ thì đóng đơn và tạo yêu cầu hoàn toàn bộ |
| Khách trả cọc hai lần thì lúc hủy báo lỗi 500 | Khoản trả thừa tự thành yêu cầu hoàn riêng, không ảnh hưởng khoản cọc chính |
| Admin ghi cọc tay thì chủ xe không được báo, đơn bị tự hủy sau 4 giờ | Chủ xe nhận thông báo như khi khách trả qua cổng |

### Bước 2: Chủ xe duyệt

Code chính: `BookingServiceImpl.approveBooking`, `BookingScheduler`.

- Chủ xe có 4 giờ để duyệt. Lịch hủy lưu trong Redis; mỗi 5 phút hệ thống quét thêm CSDL, nên Redis dừng thì đơn vẫn được hủy đúng.
- Qua giờ nhận xe thì chủ xe không duyệt được nữa, đơn chờ hệ thống tự hủy ở mốc 4 giờ và hoàn 100%. Trước đây duyệt trễ làm khách từ mức hoàn 100% rơi xuống 0%.

### Bước 3: Phân công tài xế (đơn có tài xế)

Code chính: `DriverAssignmentServiceImpl`, `DriverTripService`.

- Tài xế có 3 giờ để trả lời qua đường link có token. Hết hạn hoặc từ chối thì hệ thống tìm người khác.
- Một đơn chỉ có một lượt phân công còn hiệu lực. Trước đây hai tài xế có thể cùng nhận một đơn.
- Chỉ tài xế đang hoạt động mới nhận được chuyến. Trước đây người chưa duyệt, bị từ chối hoặc bị khóa bấm nhận là thành hoạt động.
- Chuyến xong hoặc bị hủy thì tài xế được trả về trạng thái rảnh và được báo.
- Chưa có tài xế nào nhận mà đã tới giờ, khách hủy được hoàn 100%.

### Bước 4: Biên bản giao và trả xe

Code chính: `HandoverServiceImpl`.

- Biên bản cần đủ chữ ký hai bên. Ký xong biên bản giao, đơn sang `RENTED`; ký xong biên bản trả, đơn sang `RETURNED`.
- Biên bản đã ký đủ hai bên thì không sửa hay hủy được, giữ như luồng cũ.
- Không cho bắt đầu hoặc kết thúc chuyến khi còn biên bản chưa ký.
- Phí vượt km chỉ tính từ số km trên biên bản giao **đã ký**.
- Phí phát sinh không được âm.

### Bước 5: Trả nốt và hoàn tất

Code chính: `BookingCompletionService.complete`, dùng chung cho mọi đường hoàn tất đơn.

- Đơn chỉ hoàn tất khi đã trả xe và thu đủ tiền. Trước đây chủ xe tự hoàn tất đơn chưa thu đủ rồi rút tiền được.
- Khách trả nốt qua trang thanh toán như luồng cũ, không có hình thức tiền mặt.
- Tỷ lệ hoa hồng được chốt vào đơn ngay lúc hoàn tất. Admin đổi hoa hồng sau đó không làm đổi thu nhập cũ.

## 3. Luồng hoàn cọc

```mermaid
flowchart TD
    A[Khách bấm hủy] --> B{Đã trả cọc?}
    B -- Chưa --> C[Hủy, không có khoản hoàn]
    B -- Rồi --> D{Tới giờ nhận xe mà chủ xe chưa duyệt<br/>hoặc chưa có tài xế nhận?}
    D -- Đúng --> E[Hoàn 100%]
    D -- Không --> F[Tính theo thời gian còn lại]
    E --> G[Tạo yêu cầu hoàn PENDING]
    F --> G
    G --> H{Admin xử lý}
    H -- Duyệt --> I[Đã hoàn]
    H -- Từ chối --> J[Khách có thể gửi lại]
    J --> G
```

Mức hoàn mặc định, Admin đổi được trong trang cấu hình:

| Thời điểm hủy | Hoàn |
|---|---|
| Trước giờ nhận xe từ 24 giờ | 100% |
| Từ 4 đến dưới 24 giờ | 70% |
| Dưới 4 giờ | 50% |
| Sau giờ nhận xe | 0% |

Code chính: `BookingServiceImpl.quoteRefund` tính mức hoàn, `DepositRefundService` tạo yêu cầu hoàn, `RefundServiceImpl` duyệt.

Những gì đã đổi:

- **Một công thức duy nhất.** Số khách xem trước khi hủy và số thực hoàn đều lấy từ `quoteRefund`. Trước đây giao diện ghi cứng phần trăm.
- **Sửa lệch 7 tiếng.** Server chạy giờ UTC còn giờ thuê là giờ Việt Nam, nên trước đây mức hoàn bị tính sai mốc.
- **Không hoàn quá số đã trả.** Mọi đường hoàn (khách hủy, chủ xe từ chối, Admin hoàn tay) đều trừ các yêu cầu đang chờ và đã hoàn.
- **Bấm hủy nhiều lần cùng lúc chỉ tạo một khoản hoàn**, vì đơn được khóa trong lúc xử lý.
- **Không hoàn cọc khi đơn còn hiệu lực**, phải hủy đơn trước.

## 4. Luồng rút tiền của chủ xe

```
Số dư khả dụng = Thu nhập − (đã rút + đang chờ rút)
Thu nhập       = Σ đơn COMPLETED: (tổng tiền − tiền đã hoàn cho khách) × (100% − hoa hồng đã chốt)
```

1. Chủ xe tạo yêu cầu. Hệ thống khóa theo chủ xe, nên gửi nhiều yêu cầu cùng lúc cũng không vượt số dư.
2. Phí rút và số thực nhận được chốt ngay lúc tạo, Admin đổi phí sau đó không ảnh hưởng.
3. Khi Admin duyệt, hệ thống **tính lại thu nhập**. Nếu trong lúc chờ có đơn bị hoàn tiền làm thiếu số dư thì không duyệt được.
4. Admin từ chối thì tiền quay lại số dư khả dụng.

Code chính: `OwnerWithdrawalServiceImpl`, `AdminWithdrawalServiceImpl`, `BookingRevenueService`. Dashboard Admin và số dư chủ xe dùng chung `BookingRevenueService` nên hai bên luôn khớp số.

## 5. Phân quyền và bảo mật

- Người ngoài đơn không xem hoặc sửa được đơn và thanh toán của người khác.
- Tài xế nhận hoặc từ chối chuyến phải có token; duyệt tài xế phải là Admin.
- Khách không còn xem được CCCD, bằng lái và số điện thoại của mọi tài xế.
- Khóa tài xế:

| Ai làm | Kết quả |
|---|---|
| Admin khóa tài xế | Chỉ Admin mở được. Bị chặn nếu tài xế còn chuyến đã cọc |
| Chủ xe cho tài xế nghỉ | Chủ xe tự mở lại được. Bị chặn nếu còn đơn chưa xong |
| Admin khóa hoặc xóa tài khoản | Luôn khóa được tài khoản. Hồ sơ tài xế trùng số chỉ bị khóa theo nếu đang rảnh |
| Khóa tài xế | Không ảnh hưởng tài khoản đăng nhập trùng số điện thoại |

- Tài khoản bị khóa không gia hạn được phiên. Phiên đang mở còn dùng được tối đa 1 giờ, tới khi token hết hạn.

## 6. Chatbot

- Phần trăm hoàn cọc và mức rút tối thiểu lấy từ cấu hình thật, không ghi cứng trong prompt.
- Hiểu đúng các cách viết giá: "1tr5", "1 triệu 5", "1tr500k", "1.500k", "từ 500 đến 1 triệu", "1.500.000 đến 2.000.000".
- Không nhầm số chỗ hoặc ngày tháng thành giá tiền ("1 triệu 7 chỗ", "28.12.2026 - 2 triệu").
- Gọi Gemini và tra tài liệu chạy ở luồng riêng, không chặn các khách khác.

Code chính: `ai-service/app/services/car_query.py`, `llm_service.py`, `backend_client.py`.

## 7. Danh sách lỗi theo từng vòng

Cột mức độ: **I** là Important, **C** là có sẵn từ trước. Dấu 🔒 là lỗi bảo mật.

### Vòng 1

| # | Mức | Lỗi |
|---|---|---|
| 1 | I | 🔒 Đã nối MoMo thật vẫn xác nhận giả lập được bằng phương thức khác |
| 2 | I | Khách trả cọc hai lần thì hủy đơn hoặc hoàn tiền báo lỗi 500 |
| 3 | I | Gọi MoMo trong lúc giữ kết nối CSDL, có thể làm treo hệ thống |
| 4 | I | Lịch tài xế lệch 7 tiếng |
| 5 | I | Chatbot hiểu "1 triệu 7 chỗ" thành 1,7 triệu |
| 6 | C | Chủ xe hoàn tất đơn chưa thu đủ tiền rồi rút hết |
| 7 | C | Đã hoàn cọc vẫn xin hoàn lại được |
| 8 | C | Mức hoàn cọc tính lệch 7 tiếng |
| 9 | C | Tự hủy đơn có thể ghi đè đơn vừa trả tiền |
| 10 | C | 🔒 Người lạ xem hoặc sửa được đơn vì nhầm mã tài xế với mã người dùng |
| 11 | C | 🔒 Ai đăng nhập cũng xem được thanh toán của người khác |
| 12 | C | 🔒 Nhận hoặc từ chối chuyến không cần token; duyệt tài xế không cần quyền Admin |
| 13 | C | Chọn hình thức "cả hai" thì bỏ qua được kiểm tra bằng lái |
| 14 | C | Hoàn thủ công cộng với yêu cầu đang chờ vượt quá tiền cọc |
| 15 | C | Hủy ở mức 0% vẫn xin hoàn 100% được |
| 16 | C | 🔒 Xác nhận giả lập làm sống lại giao dịch đã hoàn |
| 17 | C | Gán được xe của chủ khác hoặc tài xế đang bận |
| 18 | C | Phí rút tiền bị tính lại lúc duyệt |
| 19 | C | Redis dừng thì mất lịch tự hủy sau 4 giờ |
| 20 | C | Tài xế kẹt trạng thái bận sau khi xong chuyến |
| 21 | C | Hộp thoại hủy đơn ghi cứng phần trăm hoàn |
| 22 | C | Hủy trong giờ cuối trước khi nhận xe bị tính 0% |

### Vòng 2

| # | Mức | Lỗi |
|---|---|---|
| 1 | I | Chatbot hiểu "1 triệu 5" thành 1 triệu |
| 2 | I | Đã nối MoMo thật nhưng trang thanh toán vẫn hiện ZaloPay, VNPAY và thẻ |
| 3 | I | Xe nhập từ Excel bị gán cứng "tự lái", không có chỗ đổi |
| 4 | C | Ký biên bản khi đơn sai trạng thái |
| 5 | C | Một đơn có thể có hai tài xế cùng nhận |
| 6 | C | Đổi hoa hồng làm đổi cả thu nhập cũ của chủ xe |
| 7 | C | Trả cọc được sau giờ nhận xe |
| 8 | C | Duyệt hoàn tiền thật mà không cần mã giao dịch |
| 9 | C | Đơn cọc 100% bị kẹt ở "Đã trả xe" |
| 10 | C | Đổi sang xe rẻ hơn hoặc sai hình thức thuê |
| 11 | C | Hộp thoại hủy dùng trạng thái đơn cũ |
| 12 | C | Trang hoàn tiền luôn hiện 100% |
| 13 | C | Dashboard tính dư tiền cọc đã hoàn |
| 14 | C | Lý do từ chối rút tiền dài quá 255 ký tự thì lỗi |
| 15 | C | Nút mở đơn trong thông báo không hiện |

### Vòng 3

| # | Mức | Lỗi |
|---|---|---|
| 1 | I | Cọc về trễ qua MoMo nhưng khách thấy báo thất bại |
| 2 | I | Admin ghi cọc thủ công thì hủy đơn không hoàn được |
| 3 | I | Duyệt rút tiền không kiểm tra lại số dư |
| 4 | I | Dashboard tính dư doanh thu sau khi hoàn tiền |
| 5 | I | Chatbot hiểu sai khoảng giá khi câu có thêm số tiền khác |
| 6 | C | Admin hoàn trực tiếp không cần mã giao dịch |
| 7 | C | Đổi xe khi đã có biên bản giao xe |
| 8 | C | Đổi xe làm tăng phí trả muộn của khách |
| 9 | C | Chữ ký của Admin bị ghi thành của khách |
| 10 | C | Tài xế không được báo khi chuyến bị hủy |
| 11 | C | Admin chuyển trả xe bằng tay làm kẹt đơn đã trả đủ |
| 12 | C | Tìm kiếm hiện xe không đặt được |

### Vòng 4

| # | Mức | Lỗi |
|---|---|---|
| 1 | I | Đổi tài xế trước khi ký giao xe làm kẹt đơn |
| 2 | I | Có nhiều yêu cầu rút cùng chờ thì không duyệt được khoản hợp lệ |
| 3 | I | Khoản trả thừa bị từ chối hoàn thì khách không gửi lại được |
| 4 | I | Hoa hồng nhập sai (ví dụ 150%) làm âm thu nhập |
| 5 | I | Chỉ đổi xe mà tài xế bị báo hủy chuyến |
| 6 | C | 🔒 Khách xem được CCCD, bằng lái và số điện thoại của mọi tài xế |
| 7 | C | Hoàn tiền và duyệt rút cùng lúc có thể chi dư |
| 8 | C | Hoàn cọc được khi đơn vẫn còn hiệu lực |
| 9 | C | Khách không được báo khi bị đổi xe |
| 10 | C | Lịch xe thiếu các ngày chưa đặt được |
| 11 | C | Trang chi tiết đơn không báo số cọc sẽ mất |
| 12 | C | Chatbot không hiểu "1tr500k" |

### Vòng 5

| # | Mức | Lỗi |
|---|---|---|
| 1 | I | Chủ xe chưa duyệt mà khách hủy sau giờ nhận xe thì mất hết cọc |
| 2 | I | Phí trả muộn xem trước khác phí thật |
| 3 | I | Hoàn khoản cọc trùng làm giảm thu nhập chủ xe ở đơn cũ |
| 4 | I | Admin chuyển trả xe bằng tay làm mất phí phát sinh |
| 5 | I | Dòng hotline tài xế bị trống |
| 6 | I | Thông báo hoàn tiền cũ mở nhầm đơn |
| 7 | I | Đổi được sang xe rẻ hơn vào cuối tuần |
| 8 | C | Đặt tỷ lệ cọc 0% làm đơn không thanh toán được |
| 9 | C | Tạo được hai biên bản giao xe cho một đơn |
| 10 | C | Khóa được tài xế còn chuyến sắp chạy |
| 11 | C | Đơn cũ hiện sai phần trăm cọc |
| 12 | C | Chatbot không hiểu "1.500k" |

### Vòng 6

| # | Mức | Lỗi |
|---|---|---|
| 1 | I | Một bên không ký biên bản trả xe thì đơn kẹt ở "Đang thuê". **Chưa sửa, xem mục 9** |
| 2 | C | Chủ xe duyệt trễ sau giờ nhận xe làm khách mất cọc |
| 3 | C | 🔒 Tài xế chưa duyệt, bị từ chối hoặc bị khóa nhận chuyến là thành hoạt động |
| 4 | C | Chủ xe khóa được tài xế đang gắn với đơn chờ cọc |
| 5 | C | Khách trả nốt bằng tiền mặt thì không ghi nhận được. **Không sửa, hệ thống không nhận tiền mặt** |
| 6 | C | Khách sau khi thành chủ xe không trả tiền hoặc hủy được đơn mình đi thuê |
| 7 | C | Chatbot ghi cứng phần trăm hoàn cọc |
| 8 | C | Mức rút tối thiểu ghi cứng 100.000đ |
| 9 | C | Chatbot hiểu sai "từ 500 đến 1 triệu" |
| 10 | C | Số ngày thuê ước tính trên trang đặt xe khác với server |

### Vòng 7

| # | Mức | Lỗi |
|---|---|---|
| 1 | I | 🔒 Admin không khóa được tài khoản nếu có tài xế trùng số đang có chuyến |
| 2 | I | Khách bị tính phí vượt km theo số km trên biên bản chưa ký |
| 3 | I | Admin ghi cọc tay thì chủ xe không được báo, đơn bị tự hủy |
| 4 | I | Tài xế bị Admin khóa từ trước không được đánh dấu khi nâng cấp CSDL |
| 5 | C | Không tài xế nào nhận mà khách hủy sau giờ nhận xe thì mất hết cọc |
| 6 | C | 🔒 Khóa hoặc mở tài xế làm khóa hoặc mở tài khoản của người khác trùng số |
| 7 | C | Tạo được biên bản có phí phát sinh âm, khách ký một số nhưng bị thu số khác |
| 8 | C | Cọc khách mất khi hủy muộn không cộng cho ai. **Chưa sửa, xem mục 9** |
| 9 | C | Tài xế chủ xe cho nghỉ bị bật lại khi Admin khóa rồi mở tài khoản |
| 10 | C | Chatbot tìm sai giá thấp nhất với "1.500.000 đến 2.000.000đ" |

### Vòng 8

| # | Mức | Lỗi |
|---|---|---|
| 1 | I | 🔒 Khách tạo được yêu cầu hoàn với số tiền tùy ý qua loại thanh toán `FULL` |
| 2 | I | Chatbot báo lỗi 500 khi câu có ngày viết dấu chấm đứng trước giá |
| 3 | C | Khách đã thành chủ xe không khiếu nại được đơn mình đi thuê |

### Lỗi phát hiện thêm trong lúc sửa

Các lỗi này không nằm trong kết quả review nên không tính vào bảng tổng. Tất cả đã sửa.

- 🔒 Chủ xe tự mở khóa được tài xế mà Admin đã khóa.
- 🔒 Tài khoản bị khóa vẫn gia hạn được phiên đăng nhập.
- Mở khóa tài khoản làm tài xế chưa duyệt thành đã duyệt.
- Form trả xe chặn nhầm số km dựa trên biên bản giao chưa ký.
- Backend không khởi động được trên CSDL mới, do cột khóa tài xế vừa thêm ở vòng 6.

## 8. Thay đổi trong CSDL

Flyway tự chạy khi khởi động backend.

| Migration | Nội dung |
|---|---|
| V41 | Lưu hoa hồng theo từng đơn; lý do từ chối rút tiền không giới hạn 255 ký tự; sửa liên kết đơn trong thông báo hoàn tiền cũ; xe nghi là nhập từ Excel chuyển sang nhận cả tự lái và có tài xế |
| V43 | Đánh dấu tài xế bị Admin khóa (không có V42) |

Các class mới, tách ra để nhiều luồng dùng chung một quy tắc:

| Class | Việc |
|---|---|
| `DepositRefundService` | Tìm khoản cọc, tính số còn hoàn được, tạo yêu cầu hoàn |
| `BookingCompletionService` | Hoàn tất đơn và chốt hoa hồng |
| `BookingRevenueService` | Tính doanh thu và thu nhập chủ xe |
| `DriverTripService` | Kết thúc chuyến và báo cho tài xế |

## 9. Cần lưu ý

- **Một bên không chịu ký biên bản trả xe thì đơn vẫn ở "Đang thuê".** Đây là cách chạy của luồng cũ, nhóm chọn giữ nguyên. Hai bên phải ký thì đơn mới sang "Đã trả xe".
- **Không có thanh toán tiền mặt.** Phần còn lại phải trả qua trang thanh toán.
- **Cọc khách mất khi hủy muộn đang không thuộc về ai.** Ví dụ khách cọc 1.000.000đ, hủy trước 2 giờ, được hoàn 500.000đ. 500.000đ còn lại không vào số dư chủ xe và cũng không vào doanh thu sàn. Code đang đúng với SRS (FR-OW-02 chỉ tính đơn `COMPLETED`), nên nhóm cần chốt chính sách trước khi sửa.
- **Xe chuyển hình thức thuê (V41):** hệ thống không phân biệt được xe nhập từ Excel với xe chủ cố ý chọn chỉ tự lái mà để phí mặc định. Chủ xe nên xem lại; form sửa xe đã có ô chọn.
- **Sửa hồ sơ tài xế:** chủ xe không sửa được hồ sơ tài xế đang hoạt động khi còn đơn chưa xong, vì sửa là phải duyệt lại.
- **Thanh toán chạy giả lập** như luồng cũ. Phần chuyển khách sang trang MoMo đã gỡ ngày 29/12/2026, nên các lỗi về "MoMo thật" ở mục nhật ký bên trên không còn áp dụng.
- **Xe đang có người đặt hoặc đang thuê thì khách khác không đặt được**, kể cả ngày không trùng. Quy tắc này được trả về như luồng cũ ngày 29/12/2026.
- **Chatbot:** phí trả muộn và phí vượt km trong prompt và tài liệu tra cứu đã khớp với mức mặc định trong code nhưng vẫn ghi cứng. Nếu Admin đổi các mức này thì phải sửa tay, rồi gọi `POST /ai/rag/reindex` để chatbot nạp lại tài liệu.
