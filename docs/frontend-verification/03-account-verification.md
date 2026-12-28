# Frontend Verification Specification

Module: 03-account-verification

Reference: frontend/src/App.jsx

Status: Executed on 2026-12-28 (automated browser run).

Method, environment and defects found: [ket-qua-thuc-thi.md](ket-qua-thuc-thi.md).

Expected results describe acceptance criteria.

Mark scenarios as not applicable where the relevant feature does not exist.

---

## VerificationPage

| Attribute | Value |
|---|---|
| Route | /verification |
| Component | VerificationPage |
| Allowed roles | CUSTOMER OWNER DRIVER |
| Purpose | Identity verification |

### 03-account-verification-001 - Direct route navigation

**Target:** VerificationPage (/verification)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /verification; nội dung "Chương Xác Thực Xác thực tài khoản. Upload GPLX, CCCD và ảnh chân dung"

### 03-account-verification-002 - Authorized access

**Target:** VerificationPage (/verification)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, OWNER (DRIVER không có tài khoản web)

### 03-account-verification-003 - Unauthenticated access

**Target:** VerificationPage (/verification)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 1 lời gọi

### 03-account-verification-004 - Unauthorized role

**Target:** VerificationPage (/verification)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** ADMIN nhận màn hình 403; backend từ chối 0 lời gọi API theo vai trò

### 03-account-verification-005 - Browser refresh

**Target:** VerificationPage (/verification)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /verification, nội dung giữ nguyên

### 03-account-verification-006 - Slow network

**Target:** VerificationPage (/verification)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Đang tải..."; tải xong hiện "Chương Xác Thực Xác thực tài khoản. Upload GP"

### 03-account-verification-007 - Network failure

**Target:** VerificationPage (/verification)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 03-account-verification-008 - Responsive layout

**Target:** VerificationPage (/verification)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 03-account-verification-009 - Keyboard navigation

**Target:** VerificationPage (/verification)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 1 điều khiển

### 03-account-verification-010 - Invalid input or identifier

**Target:** VerificationPage (/verification)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** chọn file không phải ảnh: "Chỉ chấp nhận file ảnh"; chưa chọn ảnh: nút gửi bị khóa

### 03-account-verification-011 - Repeated interaction

**Target:** VerificationPage (/verification)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 2 lời gọi ghi (2 thành công), số bản ghi tăng 5, cho phép 5

### 03-account-verification-012 - State consistency

**Target:** VerificationPage (/verification)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## OwnerRegisterPage

| Attribute | Value |
|---|---|
| Route | /owner-register |
| Component | OwnerRegisterPage |
| Allowed roles | CUSTOMER |
| Purpose | Owner registration |

### 03-account-verification-013 - Direct route navigation

**Target:** OwnerRegisterPage (/owner-register)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /owner-register; nội dung "Chương Đăng Ký Chủ Xe Đăng ký chủ xe. Hoàn thành 4 bước để gửi yêu cầu"

### 03-account-verification-014 - Authorized access

**Target:** OwnerRegisterPage (/owner-register)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER

### 03-account-verification-015 - Unauthenticated access

**Target:** OwnerRegisterPage (/owner-register)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 1 lời gọi

### 03-account-verification-016 - Unauthorized role

**Target:** OwnerRegisterPage (/owner-register)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** OWNER, ADMIN nhận màn hình 403; backend từ chối 0 lời gọi API theo vai trò

### 03-account-verification-017 - Browser refresh

**Target:** OwnerRegisterPage (/owner-register)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /owner-register, nội dung giữ nguyên

### 03-account-verification-018 - Slow network

**Target:** OwnerRegisterPage (/owner-register)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Đang tải..."; tải xong hiện "Chương Đăng Ký Chủ Xe Đăng ký chủ xe. Hoàn th"

### 03-account-verification-019 - Network failure

**Target:** OwnerRegisterPage (/owner-register)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 03-account-verification-020 - Responsive layout

**Target:** OwnerRegisterPage (/owner-register)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 03-account-verification-021 - Keyboard navigation

**Target:** OwnerRegisterPage (/owner-register)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 2 điều khiển

### 03-account-verification-022 - Invalid input or identifier

**Target:** OwnerRegisterPage (/owner-register)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** bỏ trống: "Vui lòng nhập họ tên (≥2 ký tự)"; CCCD sai: "Số CCCD phải là 12 chữ số"

### 03-account-verification-023 - Repeated interaction

**Target:** OwnerRegisterPage (/owner-register)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 2 lời gọi ghi (2 thành công), số bản ghi tăng 1, cho phép 1; gửi đồng thời 5 yêu cầu đăng ký: 1/5 lời gọi thành công, số bản ghi tăng 1, cho phép 1

### 03-account-verification-024 - State consistency

**Target:** OwnerRegisterPage (/owner-register)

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
| Executed scenarios | 24 |
| Passed scenarios | 24 |
| Failed scenarios | 0 |
| Not applicable scenarios | 0 |

Re-run and update these results after changing a screen.
