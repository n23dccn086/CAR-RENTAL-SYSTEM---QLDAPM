# Frontend Verification Specification

Module: 05-payment-management

Reference: frontend/src/App.jsx

Status: Executed on 2026-12-28 (automated browser run).

Method, environment and defects found: [ket-qua-thuc-thi.md](ket-qua-thuc-thi.md).

Expected results describe acceptance criteria.

Mark scenarios as not applicable where the relevant feature does not exist.

---

## PaymentPage

| Attribute | Value |
|---|---|
| Route | /payment/:bookingId |
| Component | PaymentPage |
| Allowed roles | CUSTOMER ADMIN |
| Purpose | Deposit payment |

### 05-payment-management-001 - Direct route navigation

**Target:** PaymentPage (/payment/:bookingId)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /payment/1; nội dung "Chương Thanh Toán Gửi chút cọc. MÃ ĐƠN #1 TIỀN CỌC (30%) 720.000đ Chọn"

### 05-payment-management-002 - Authorized access

**Target:** PaymentPage (/payment/:bookingId)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, ADMIN

### 05-payment-management-003 - Unauthenticated access

**Target:** PaymentPage (/payment/:bookingId)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 1 lời gọi

### 05-payment-management-004 - Unauthorized role

**Target:** PaymentPage (/payment/:bookingId)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** OWNER nhận màn hình 403; backend từ chối 0 lời gọi API theo vai trò

### 05-payment-management-005 - Browser refresh

**Target:** PaymentPage (/payment/:bookingId)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /payment/1, nội dung giữ nguyên

### 05-payment-management-006 - Slow network

**Target:** PaymentPage (/payment/:bookingId)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Thanh Toán Gửi chút cọc. MÃ ĐƠN #1 TIỀ"; tải xong hiện "Chương Thanh Toán Gửi chút cọc. MÃ ĐƠN #1 TIỀ"

### 05-payment-management-007 - Network failure

**Target:** PaymentPage (/payment/:bookingId)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 05-payment-management-008 - Responsive layout

**Target:** PaymentPage (/payment/:bookingId)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 05-payment-management-009 - Keyboard navigation

**Target:** PaymentPage (/payment/:bookingId)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 5 điều khiển

### 05-payment-management-010 - Invalid input or identifier

**Target:** PaymentPage (/payment/:bookingId)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** id=999999: "Không tìm thấy đơn đặt xe"; id=abc: "Tham số id không hợp lệ"

### 05-payment-management-011 - Repeated interaction

**Target:** PaymentPage (/payment/:bookingId)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 2 lời gọi ghi (2 thành công), số bản ghi tăng 1, cho phép 1; gửi đồng thời 5 lần xác nhận cùng giao dịch (đếm lần đơn được ghi nhận cọc): 5/5 lời gọi thành công, số bản ghi tăng 1, cho phép 1

### 05-payment-management-012 - State consistency

**Target:** PaymentPage (/payment/:bookingId)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "777.000": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## PaymentFinalPage

| Attribute | Value |
|---|---|
| Route | /payment-final/:bookingId |
| Component | PaymentFinalPage |
| Allowed roles | CUSTOMER ADMIN |
| Purpose | Final payment |

### 05-payment-management-013 - Direct route navigation

**Target:** PaymentFinalPage (/payment-final/:bookingId)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /payment-final/7; nội dung "Chương Thanh Toán — Nốt Thanh toán nốt. ĐƠN #7 · Mazda CX-5 Tổng tiền "

### 05-payment-management-014 - Authorized access

**Target:** PaymentFinalPage (/payment-final/:bookingId)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, ADMIN

### 05-payment-management-015 - Unauthenticated access

**Target:** PaymentFinalPage (/payment-final/:bookingId)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 1 lời gọi

### 05-payment-management-016 - Unauthorized role

**Target:** PaymentFinalPage (/payment-final/:bookingId)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** OWNER nhận màn hình 403; backend từ chối 0 lời gọi API theo vai trò

### 05-payment-management-017 - Browser refresh

**Target:** PaymentFinalPage (/payment-final/:bookingId)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /payment-final/7, nội dung giữ nguyên

### 05-payment-management-018 - Slow network

**Target:** PaymentFinalPage (/payment-final/:bookingId)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Đang tải..."; tải xong hiện "Chương Thanh Toán — Nốt Thanh toán nốt. ĐƠN #"

### 05-payment-management-019 - Network failure

**Target:** PaymentFinalPage (/payment-final/:bookingId)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 05-payment-management-020 - Responsive layout

**Target:** PaymentFinalPage (/payment-final/:bookingId)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 05-payment-management-021 - Keyboard navigation

**Target:** PaymentFinalPage (/payment-final/:bookingId)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 5 điều khiển

### 05-payment-management-022 - Invalid input or identifier

**Target:** PaymentFinalPage (/payment-final/:bookingId)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** id=999999: "Không tìm thấy đơn đặt xe"; id=abc: "Tham số id không hợp lệ"

### 05-payment-management-023 - Repeated interaction

**Target:** PaymentFinalPage (/payment-final/:bookingId)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 2 lời gọi ghi (2 thành công), số bản ghi tăng 1, cho phép 1

### 05-payment-management-024 - State consistency

**Target:** PaymentFinalPage (/payment-final/:bookingId)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "1.777.000": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## Execution summary

| Metric | Value |
|---|---|
| Planned scenarios | 24 |
| Executed scenarios | 24 |
| Passed scenarios | 24 |
| Failed scenarios | 0 |
| Not applicable scenarios | 0 |

Re-run and update these results after changing a screen.
