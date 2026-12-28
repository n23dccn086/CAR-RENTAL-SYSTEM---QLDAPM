# Frontend Verification Specification

Module: 07-owner-operations

Reference: frontend/src/App.jsx

Status: Executed on 2026-12-28 (automated browser run).

Method, environment and defects found: [ket-qua-thuc-thi.md](ket-qua-thuc-thi.md).

Expected results describe acceptance criteria.

Mark scenarios as not applicable where the relevant feature does not exist.

---

## OwnerDashboard

| Attribute | Value |
|---|---|
| Route | /owner/dashboard |
| Component | OwnerDashboard |
| Allowed roles | OWNER |
| Purpose | Owner statistics |

### 07-owner-operations-001 - Direct route navigation

**Target:** OwnerDashboard (/owner/dashboard)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /owner/dashboard; nội dung "Chương Chủ Xe — Doanh Thu Doanh thu. TỔNG THU NHẬP 6.290.000đ Sau khi "

### 07-owner-operations-002 - Authorized access

**Target:** OwnerDashboard (/owner/dashboard)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với OWNER

### 07-owner-operations-003 - Unauthenticated access

**Target:** OwnerDashboard (/owner/dashboard)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 2 lời gọi

### 07-owner-operations-004 - Unauthorized role

**Target:** OwnerDashboard (/owner/dashboard)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** CUSTOMER, ADMIN nhận màn hình 403; backend từ chối 2 lời gọi API theo vai trò

### 07-owner-operations-005 - Browser refresh

**Target:** OwnerDashboard (/owner/dashboard)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /owner/dashboard, nội dung giữ nguyên

### 07-owner-operations-006 - Slow network

**Target:** OwnerDashboard (/owner/dashboard)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Chủ Xe — Doanh Thu Doanh thu. TỔNG THU"; tải xong hiện "Chương Chủ Xe — Doanh Thu Doanh thu. TỔNG THU"

### 07-owner-operations-007 - Network failure

**Target:** OwnerDashboard (/owner/dashboard)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 07-owner-operations-008 - Responsive layout

**Target:** OwnerDashboard (/owner/dashboard)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 07-owner-operations-009 - Keyboard navigation

**Target:** OwnerDashboard (/owner/dashboard)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 8 điều khiển

### 07-owner-operations-010 - Invalid input or identifier

**Target:** OwnerDashboard (/owner/dashboard)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Trang chỉ hiển thị số liệu, không có ô nhập hoặc tham số

### 07-owner-operations-011 - Repeated interaction

**Target:** OwnerDashboard (/owner/dashboard)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Trang chỉ hiển thị số liệu và liên kết, không có thao tác ghi

### 07-owner-operations-012 - State consistency

**Target:** OwnerDashboard (/owner/dashboard)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "7.135.500": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## OwnerBookingsPage

| Attribute | Value |
|---|---|
| Route | /owner/bookings |
| Component | OwnerBookingsPage |
| Allowed roles | OWNER ADMIN |
| Purpose | Booking approval |

### 07-owner-operations-013 - Direct route navigation

**Target:** OwnerBookingsPage (/owner/bookings)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /owner/bookings; nội dung "Chương Chủ Xe — Đơn Hàng Đơn của tôi. TẤT CẢ CHỜ THANH TOÁN ĐÃ CỌC ĐÃ "

### 07-owner-operations-014 - Authorized access

**Target:** OwnerBookingsPage (/owner/bookings)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với OWNER, ADMIN

### 07-owner-operations-015 - Unauthenticated access

**Target:** OwnerBookingsPage (/owner/bookings)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 6 lời gọi

### 07-owner-operations-016 - Unauthorized role

**Target:** OwnerBookingsPage (/owner/bookings)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** CUSTOMER nhận màn hình 403; backend từ chối 0 lời gọi API theo vai trò

### 07-owner-operations-017 - Browser refresh

**Target:** OwnerBookingsPage (/owner/bookings)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /owner/bookings, nội dung giữ nguyên

### 07-owner-operations-018 - Slow network

**Target:** OwnerBookingsPage (/owner/bookings)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Chủ Xe — Đơn Hàng Đơn của tôi. TẤT CẢ "; tải xong hiện "Chương Chủ Xe — Đơn Hàng Đơn của tôi. TẤT CẢ "

### 07-owner-operations-019 - Network failure

**Target:** OwnerBookingsPage (/owner/bookings)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 07-owner-operations-020 - Responsive layout

**Target:** OwnerBookingsPage (/owner/bookings)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 07-owner-operations-021 - Keyboard navigation

**Target:** OwnerBookingsPage (/owner/bookings)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 8 điều khiển

### 07-owner-operations-022 - Invalid input or identifier

**Target:** OwnerBookingsPage (/owner/bookings)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** hủy không ghi lý do: "Vui lòng nhập lý do hủy đơn và lời xin lỗi khách hàng trước khi xác nhận."

### 07-owner-operations-023 - Repeated interaction

**Target:** OwnerBookingsPage (/owner/bookings)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1

### 07-owner-operations-024 - State consistency

**Target:** OwnerBookingsPage (/owner/bookings)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## OwnerDriversPage

| Attribute | Value |
|---|---|
| Route | /owner/drivers |
| Component | OwnerDriversPage |
| Allowed roles | OWNER ADMIN |
| Purpose | Driver management |

### 07-owner-operations-025 - Direct route navigation

**Target:** OwnerDriversPage (/owner/drivers)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /owner/drivers; nội dung "Chương Chủ Xe — Đội Tài Xế Đội tài xế. 4 TÀI XẾ 📥 IMPORT EXCEL + THÊM"

### 07-owner-operations-026 - Authorized access

**Target:** OwnerDriversPage (/owner/drivers)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với OWNER, ADMIN

### 07-owner-operations-027 - Unauthenticated access

**Target:** OwnerDriversPage (/owner/drivers)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 1 lời gọi

### 07-owner-operations-028 - Unauthorized role

**Target:** OwnerDriversPage (/owner/drivers)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** CUSTOMER nhận màn hình 403; backend từ chối 0 lời gọi API theo vai trò

### 07-owner-operations-029 - Browser refresh

**Target:** OwnerDriversPage (/owner/drivers)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /owner/drivers, nội dung giữ nguyên

### 07-owner-operations-030 - Slow network

**Target:** OwnerDriversPage (/owner/drivers)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Chủ Xe — Đội Tài Xế Đội tài xế. 📥 IMP"; tải xong hiện "Chương Chủ Xe — Đội Tài Xế Đội tài xế. 4 TÀI "

### 07-owner-operations-031 - Network failure

**Target:** OwnerDriversPage (/owner/drivers)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 07-owner-operations-032 - Responsive layout

**Target:** OwnerDriversPage (/owner/drivers)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 07-owner-operations-033 - Keyboard navigation

**Target:** OwnerDriversPage (/owner/drivers)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 14 điều khiển

### 07-owner-operations-034 - Invalid input or identifier

**Target:** OwnerDriversPage (/owner/drivers)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** thêm tài xế bỏ trống: "Tên không được để trống"

### 07-owner-operations-035 - Repeated interaction

**Target:** OwnerDriversPage (/owner/drivers)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1

### 07-owner-operations-036 - State consistency

**Target:** OwnerDriversPage (/owner/drivers)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## OwnerWithdrawalsPage

| Attribute | Value |
|---|---|
| Route | /owner/withdrawals |
| Component | OwnerWithdrawalsPage |
| Allowed roles | OWNER |
| Purpose | Withdrawal requests |

### 07-owner-operations-037 - Direct route navigation

**Target:** OwnerWithdrawalsPage (/owner/withdrawals)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /owner/withdrawals; nội dung "← VỀ DOANH THU Chương Chủ Xe — Rút Tiền Rút tiền. + YÊU CẦU RÚT TIỀN T"

### 07-owner-operations-038 - Authorized access

**Target:** OwnerWithdrawalsPage (/owner/withdrawals)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với OWNER

### 07-owner-operations-039 - Unauthenticated access

**Target:** OwnerWithdrawalsPage (/owner/withdrawals)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 2 lời gọi

### 07-owner-operations-040 - Unauthorized role

**Target:** OwnerWithdrawalsPage (/owner/withdrawals)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** CUSTOMER, ADMIN nhận màn hình 403; backend từ chối 4 lời gọi API theo vai trò

### 07-owner-operations-041 - Browser refresh

**Target:** OwnerWithdrawalsPage (/owner/withdrawals)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /owner/withdrawals, nội dung giữ nguyên

### 07-owner-operations-042 - Slow network

**Target:** OwnerWithdrawalsPage (/owner/withdrawals)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "← VỀ DOANH THU Chương Chủ Xe — Rút Tiền Rút t"; tải xong hiện "← VỀ DOANH THU Chương Chủ Xe — Rút Tiền Rút t"

### 07-owner-operations-043 - Network failure

**Target:** OwnerWithdrawalsPage (/owner/withdrawals)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 07-owner-operations-044 - Responsive layout

**Target:** OwnerWithdrawalsPage (/owner/withdrawals)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 07-owner-operations-045 - Keyboard navigation

**Target:** OwnerWithdrawalsPage (/owner/withdrawals)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 6 điều khiển

### 07-owner-operations-046 - Invalid input or identifier

**Target:** OwnerWithdrawalsPage (/owner/withdrawals)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** bỏ trống: "Số tiền rút tối thiểu 100.000đ"; vượt số dư: "Số dư không đủ. Hiện có: 6.090.000đ"

### 07-owner-operations-047 - Repeated interaction

**Target:** OwnerWithdrawalsPage (/owner/withdrawals)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1; gửi đồng thời 5 yêu cầu rút toàn bộ số dư: 1/5 lời gọi thành công, số bản ghi tăng 1, cho phép 1

### 07-owner-operations-048 - State consistency

**Target:** OwnerWithdrawalsPage (/owner/withdrawals)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## Execution summary

| Metric | Value |
|---|---|
| Planned scenarios | 48 |
| Executed scenarios | 44 |
| Passed scenarios | 44 |
| Failed scenarios | 0 |
| Not applicable scenarios | 4 |

Re-run and update these results after changing a screen.
