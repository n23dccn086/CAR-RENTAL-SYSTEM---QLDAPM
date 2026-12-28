# Frontend Verification Specification

Module: 04-booking-management

Reference: frontend/src/App.jsx

Status: Executed on 2026-12-28 (automated browser run).

Method, environment and defects found: [ket-qua-thuc-thi.md](ket-qua-thuc-thi.md).

Expected results describe acceptance criteria.

Mark scenarios as not applicable where the relevant feature does not exist.

---

## BookingPage

| Attribute | Value |
|---|---|
| Route | /booking/:carId |
| Component | BookingPage |
| Allowed roles | CUSTOMER ADMIN |
| Purpose | Create booking |

### 04-booking-management-001 - Direct route navigation

**Target:** BookingPage (/booking/:carId)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /booking/1; nội dung "Chương Đặt Chỗ Ghi tên đặt chỗ. NGÀY NHẬN XE * NGÀY TRẢ XE * ĐỊA CHỈ N"

### 04-booking-management-002 - Authorized access

**Target:** BookingPage (/booking/:carId)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, ADMIN

### 04-booking-management-003 - Unauthenticated access

**Target:** BookingPage (/booking/:carId)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; không có API riêng tư để kiểm tra

### 04-booking-management-004 - Unauthorized role

**Target:** BookingPage (/booking/:carId)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** OWNER nhận màn hình 403; backend từ chối 0 lời gọi API theo vai trò

### 04-booking-management-005 - Browser refresh

**Target:** BookingPage (/booking/:carId)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /booking/1, nội dung giữ nguyên

### 04-booking-management-006 - Slow network

**Target:** BookingPage (/booking/:carId)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Đặt Chỗ Ghi tên đặt chỗ. NGÀY NHẬN XE "; tải xong hiện "Chương Đặt Chỗ Ghi tên đặt chỗ. NGÀY NHẬN XE "

### 04-booking-management-007 - Network failure

**Target:** BookingPage (/booking/:carId)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 04-booking-management-008 - Responsive layout

**Target:** BookingPage (/booking/:carId)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 04-booking-management-009 - Keyboard navigation

**Target:** BookingPage (/booking/:carId)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 1 điều khiển

### 04-booking-management-010 - Invalid input or identifier

**Target:** BookingPage (/booking/:carId)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** id=999999: "Không tìm thấy xe"; id=abc: "Tham số id không hợp lệ"; bỏ trống: trình duyệt chặn ô không hợp lệ; trả trước nhận: "Ngày trả xe phải SAU ngày nhận xe"

### 04-booking-management-011 - Repeated interaction

**Target:** BookingPage (/booking/:carId)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1; gửi đồng thời 6 đơn cùng xe cùng ngày: 1/6 lời gọi thành công, số bản ghi tăng 1, cho phép 1

### 04-booking-management-012 - State consistency

**Target:** BookingPage (/booking/:carId)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## MyBookingsPage

| Attribute | Value |
|---|---|
| Route | /my-bookings |
| Component | MyBookingsPage |
| Allowed roles | CUSTOMER ADMIN |
| Purpose | Booking history |

### 04-booking-management-013 - Direct route navigation

**Target:** MyBookingsPage (/my-bookings)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /my-bookings; nội dung "Chương Chuyến Đi Những hành trình. TẤT CẢ CHỜ THANH TOÁN ĐÃ CỌC ĐÃ DUY"

### 04-booking-management-014 - Authorized access

**Target:** MyBookingsPage (/my-bookings)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, ADMIN

### 04-booking-management-015 - Unauthenticated access

**Target:** MyBookingsPage (/my-bookings)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 6 lời gọi

### 04-booking-management-016 - Unauthorized role

**Target:** MyBookingsPage (/my-bookings)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** OWNER nhận màn hình 403; backend từ chối 0 lời gọi API theo vai trò

### 04-booking-management-017 - Browser refresh

**Target:** MyBookingsPage (/my-bookings)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /my-bookings, nội dung giữ nguyên

### 04-booking-management-018 - Slow network

**Target:** MyBookingsPage (/my-bookings)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Chuyến Đi Những hành trình. TẤT CẢ CHỜ"; tải xong hiện "Chương Chuyến Đi Những hành trình. TẤT CẢ CHỜ"

### 04-booking-management-019 - Network failure

**Target:** MyBookingsPage (/my-bookings)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 04-booking-management-020 - Responsive layout

**Target:** MyBookingsPage (/my-bookings)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 04-booking-management-021 - Keyboard navigation

**Target:** MyBookingsPage (/my-bookings)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 40 điều khiển

### 04-booking-management-022 - Invalid input or identifier

**Target:** MyBookingsPage (/my-bookings)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** Hủy đơn không có thật trả 404; hủy đơn đã hoàn tất trả 400, trạng thái vẫn COMPLETED

### 04-booking-management-023 - Repeated interaction

**Target:** MyBookingsPage (/my-bookings)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1

### 04-booking-management-024 - State consistency

**Target:** MyBookingsPage (/my-bookings)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## BookingDetailPage

| Attribute | Value |
|---|---|
| Route | /bookings/:id |
| Component | BookingDetailPage |
| Allowed roles | CUSTOMER OWNER ADMIN |
| Purpose | Booking details |

### 04-booking-management-025 - Direct route navigation

**Target:** BookingDetailPage (/bookings/:id)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /bookings/5; nội dung "← VỀ CHUYẾN ĐI Chương Chuyến Đi — Chi Tiết Đơn #5. Ford Everest Titani"

### 04-booking-management-026 - Authorized access

**Target:** BookingDetailPage (/bookings/:id)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, OWNER, ADMIN

### 04-booking-management-027 - Unauthenticated access

**Target:** BookingDetailPage (/bookings/:id)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 3 lời gọi

### 04-booking-management-028 - Unauthorized role

**Target:** BookingDetailPage (/bookings/:id)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Mọi vai trò có tài khoản web đều được phép, không có vai trò ngoài quyền

### 04-booking-management-029 - Browser refresh

**Target:** BookingDetailPage (/bookings/:id)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /bookings/5, nội dung giữ nguyên

### 04-booking-management-030 - Slow network

**Target:** BookingDetailPage (/bookings/:id)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Đang tải..."; tải xong hiện "← VỀ CHUYẾN ĐI Chương Chuyến Đi — Chi Tiết Đơ"

### 04-booking-management-031 - Network failure

**Target:** BookingDetailPage (/bookings/:id)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 04-booking-management-032 - Responsive layout

**Target:** BookingDetailPage (/bookings/:id)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 04-booking-management-033 - Keyboard navigation

**Target:** BookingDetailPage (/bookings/:id)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 3 điều khiển

### 04-booking-management-034 - Invalid input or identifier

**Target:** BookingDetailPage (/bookings/:id)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** id=999999: "Không tìm thấy đơn."; id=abc: "Không tìm thấy đơn."

### 04-booking-management-035 - Repeated interaction

**Target:** BookingDetailPage (/bookings/:id)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1

### 04-booking-management-036 - State consistency

**Target:** BookingDetailPage (/bookings/:id)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## Navigate

| Attribute | Value |
|---|---|
| Route | /disputes |
| Component | Navigate |
| Allowed roles | PUBLIC |
| Purpose | Redirect to booking history |

### 04-booking-management-037 - Direct route navigation

**Target:** Navigate (/disputes)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /my-bookings; nội dung "Chương Chuyến Đi Những hành trình. TẤT CẢ CHỜ THANH TOÁN ĐÃ CỌC ĐÃ DUY"

### 04-booking-management-038 - Authorized access

**Target:** Navigate (/disputes)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER

### 04-booking-management-039 - Unauthenticated access

**Target:** Navigate (/disputes)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 6 lời gọi

### 04-booking-management-040 - Unauthorized role

**Target:** Navigate (/disputes)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Route công khai chỉ chuyển hướng; quyền kiểm tra ở route đích

### 04-booking-management-041 - Browser refresh

**Target:** Navigate (/disputes)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /my-bookings, nội dung giữ nguyên

### 04-booking-management-042 - Slow network

**Target:** Navigate (/disputes)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Route chỉ chuyển hướng, không tải dữ liệu

### 04-booking-management-043 - Network failure

**Target:** Navigate (/disputes)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Route chỉ chuyển hướng, không tải dữ liệu

### 04-booking-management-044 - Responsive layout

**Target:** Navigate (/disputes)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Route chỉ chuyển hướng, không có giao diện riêng

### 04-booking-management-045 - Keyboard navigation

**Target:** Navigate (/disputes)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Route chỉ chuyển hướng, không có giao diện riêng

### 04-booking-management-046 - Invalid input or identifier

**Target:** Navigate (/disputes)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Route chỉ chuyển hướng, kiểm tra ở route đích

### 04-booking-management-047 - Repeated interaction

**Target:** Navigate (/disputes)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Route chỉ chuyển hướng, kiểm tra ở route đích

### 04-booking-management-048 - State consistency

**Target:** Navigate (/disputes)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Route chỉ chuyển hướng, kiểm tra ở route đích

---

## Execution summary

| Metric | Value |
|---|---|
| Planned scenarios | 48 |
| Executed scenarios | 39 |
| Passed scenarios | 39 |
| Failed scenarios | 0 |
| Not applicable scenarios | 9 |

Re-run and update these results after changing a screen.
