# Frontend Verification Specification

Module: 08-handover-and-driver

Reference: frontend/src/App.jsx

Status: Executed on 2026-12-28 (automated browser run).

Method, environment and defects found: [ket-qua-thuc-thi.md](ket-qua-thuc-thi.md).

Expected results describe acceptance criteria.

Mark scenarios as not applicable where the relevant feature does not exist.

---

## HandoverPage

| Attribute | Value |
|---|---|
| Route | /handover/:id |
| Component | HandoverPage |
| Allowed roles | CUSTOMER OWNER ADMIN |
| Purpose | Vehicle handover |

### 08-handover-and-driver-001 - Direct route navigation

**Target:** HandoverPage (/handover/:id)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /handover/1; nội dung "← VỀ CHUYẾN ĐI Chương Biên Bản — Giao Xe Biên bản giao xe Đơn #5 · SIG"

### 08-handover-and-driver-002 - Authorized access

**Target:** HandoverPage (/handover/:id)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, OWNER, ADMIN

### 08-handover-and-driver-003 - Unauthenticated access

**Target:** HandoverPage (/handover/:id)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 3 lời gọi

### 08-handover-and-driver-004 - Unauthorized role

**Target:** HandoverPage (/handover/:id)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Mọi vai trò có tài khoản web đều được phép, không có vai trò ngoài quyền

### 08-handover-and-driver-005 - Browser refresh

**Target:** HandoverPage (/handover/:id)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /handover/1, nội dung giữ nguyên

### 08-handover-and-driver-006 - Slow network

**Target:** HandoverPage (/handover/:id)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Đang tải biên bản..."; tải xong hiện "← VỀ CHUYẾN ĐI Chương Biên Bản — Giao Xe Biên"

### 08-handover-and-driver-007 - Network failure

**Target:** HandoverPage (/handover/:id)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 08-handover-and-driver-008 - Responsive layout

**Target:** HandoverPage (/handover/:id)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 08-handover-and-driver-009 - Keyboard navigation

**Target:** HandoverPage (/handover/:id)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 1 điều khiển

### 08-handover-and-driver-010 - Invalid input or identifier

**Target:** HandoverPage (/handover/:id)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** id=999999: "Không tìm thấy biên bản"; id=abc: "Tham số id không hợp lệ"

### 08-handover-and-driver-011 - Repeated interaction

**Target:** HandoverPage (/handover/:id)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 2 lời gọi ghi (2 thành công), số bản ghi tăng 1, cho phép 1

### 08-handover-and-driver-012 - State consistency

**Target:** HandoverPage (/handover/:id)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "77777": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## DriverAssignmentPage

| Attribute | Value |
|---|---|
| Route | /driver/assignment/:id |
| Component | DriverAssignmentPage |
| Allowed roles | PUBLIC |
| Purpose | Driver assignment link |

### 08-handover-and-driver-013 - Direct route navigation

**Target:** DriverAssignmentPage (/driver/assignment/:id)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /driver/assignment/1; nội dung "Chương Phân Công — Chuyến Xe Chuyến được giao. Vui lòng xác nhận trong"

### 08-handover-and-driver-014 - Authorized access

**Target:** DriverAssignmentPage (/driver/assignment/:id)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, OWNER, ADMIN

### 08-handover-and-driver-015 - Unauthenticated access

**Target:** DriverAssignmentPage (/driver/assignment/:id)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trang công khai, khách vãng lai vào được /driver/assignment/1

### 08-handover-and-driver-016 - Unauthorized role

**Target:** DriverAssignmentPage (/driver/assignment/:id)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trang công khai: mọi vai trò đều vào được (xem kịch bản Authorized access)

### 08-handover-and-driver-017 - Browser refresh

**Target:** DriverAssignmentPage (/driver/assignment/:id)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /driver/assignment/1, nội dung giữ nguyên

### 08-handover-and-driver-018 - Slow network

**Target:** DriverAssignmentPage (/driver/assignment/:id)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Đang tải thông tin chuyến..."; tải xong hiện "Chương Phân Công — Chuyến Xe Chuyến được giao"

### 08-handover-and-driver-019 - Network failure

**Target:** DriverAssignmentPage (/driver/assignment/:id)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 08-handover-and-driver-020 - Responsive layout

**Target:** DriverAssignmentPage (/driver/assignment/:id)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 08-handover-and-driver-021 - Keyboard navigation

**Target:** DriverAssignmentPage (/driver/assignment/:id)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 2 điều khiển

### 08-handover-and-driver-022 - Invalid input or identifier

**Target:** DriverAssignmentPage (/driver/assignment/:id)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** id=999999: "Dữ liệu không hợp lệ"; id=abc: "Tham số id không hợp lệ"; token sai: "Token không hợp lệ"

### 08-handover-and-driver-023 - Repeated interaction

**Target:** DriverAssignmentPage (/driver/assignment/:id)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1

### 08-handover-and-driver-024 - State consistency

**Target:** DriverAssignmentPage (/driver/assignment/:id)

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
| Planned scenarios | 24 |
| Executed scenarios | 23 |
| Passed scenarios | 23 |
| Failed scenarios | 0 |
| Not applicable scenarios | 1 |

Re-run and update these results after changing a screen.
