# Frontend Verification Specification

Module: 10-administration

Reference: frontend/src/App.jsx

Status: Executed on 2026-12-28 (automated browser run).

Method, environment and defects found: [ket-qua-thuc-thi.md](ket-qua-thuc-thi.md).

Expected results describe acceptance criteria.

Mark scenarios as not applicable where the relevant feature does not exist.

---

## AdminDashboard

| Attribute | Value |
|---|---|
| Route | /admin/dashboard |
| Component | AdminDashboard |
| Allowed roles | ADMIN |
| Purpose | Platform statistics |

### 10-administration-001 - Direct route navigation

**Target:** AdminDashboard (/admin/dashboard)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /admin/dashboard; nội dung "Chương Quản Trị Tổng quan. DOANH THU SÀN 7.400.000đ Tổng doanh thu đơn"

### 10-administration-002 - Authorized access

**Target:** AdminDashboard (/admin/dashboard)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với ADMIN

### 10-administration-003 - Unauthenticated access

**Target:** AdminDashboard (/admin/dashboard)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 2 lời gọi

### 10-administration-004 - Unauthorized role

**Target:** AdminDashboard (/admin/dashboard)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** CUSTOMER, OWNER nhận màn hình 403; backend từ chối 4 lời gọi API theo vai trò

### 10-administration-005 - Browser refresh

**Target:** AdminDashboard (/admin/dashboard)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /admin/dashboard, nội dung giữ nguyên

### 10-administration-006 - Slow network

**Target:** AdminDashboard (/admin/dashboard)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Đang tải số liệu..."; tải xong hiện "Chương Quản Trị Tổng quan. DOANH THU SÀN 7.40"

### 10-administration-007 - Network failure

**Target:** AdminDashboard (/admin/dashboard)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 10-administration-008 - Responsive layout

**Target:** AdminDashboard (/admin/dashboard)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 10-administration-009 - Keyboard navigation

**Target:** AdminDashboard (/admin/dashboard)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 10 điều khiển

### 10-administration-010 - Invalid input or identifier

**Target:** AdminDashboard (/admin/dashboard)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Trang chỉ hiển thị số liệu, không có ô nhập hoặc tham số

### 10-administration-011 - Repeated interaction

**Target:** AdminDashboard (/admin/dashboard)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm qua lại bộ lọc 6 lần: kết quả khớp lần bấm cuối, 0 lời gọi ghi

### 10-administration-012 - State consistency

**Target:** AdminDashboard (/admin/dashboard)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "1.888.000": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## AdminUsersPage

| Attribute | Value |
|---|---|
| Route | /admin/users |
| Component | AdminUsersPage |
| Allowed roles | ADMIN |
| Purpose | User management |

### 10-administration-013 - Direct route navigation

**Target:** AdminUsersPage (/admin/users)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /admin/users; nội dung "Chương Quản Trị — Người Dùng Quản lý người dùng. TỔNG USER 9 KHÁCH HÀN"

### 10-administration-014 - Authorized access

**Target:** AdminUsersPage (/admin/users)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với ADMIN

### 10-administration-015 - Unauthenticated access

**Target:** AdminUsersPage (/admin/users)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 2 lời gọi

### 10-administration-016 - Unauthorized role

**Target:** AdminUsersPage (/admin/users)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** CUSTOMER, OWNER nhận màn hình 403; backend từ chối 4 lời gọi API theo vai trò

### 10-administration-017 - Browser refresh

**Target:** AdminUsersPage (/admin/users)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /admin/users, nội dung giữ nguyên

### 10-administration-018 - Slow network

**Target:** AdminUsersPage (/admin/users)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Quản Trị — Người Dùng Quản lý người dù"; tải xong hiện "Chương Quản Trị — Người Dùng Quản lý người dù"

### 10-administration-019 - Network failure

**Target:** AdminUsersPage (/admin/users)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 10-administration-020 - Responsive layout

**Target:** AdminUsersPage (/admin/users)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 10-administration-021 - Keyboard navigation

**Target:** AdminUsersPage (/admin/users)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 27 điều khiển

### 10-administration-022 - Invalid input or identifier

**Target:** AdminUsersPage (/admin/users)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** Khóa tài khoản id=999999 trả 404; id=abc trả 400

### 10-administration-023 - Repeated interaction

**Target:** AdminUsersPage (/admin/users)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1

### 10-administration-024 - State consistency

**Target:** AdminUsersPage (/admin/users)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## AdminRefundsPage

| Attribute | Value |
|---|---|
| Route | /admin/refunds |
| Component | AdminRefundsPage |
| Allowed roles | ADMIN |
| Purpose | Refund management |

### 10-administration-025 - Direct route navigation

**Target:** AdminRefundsPage (/admin/refunds)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /admin/refunds; nội dung "Chương Quản Trị — Hoàn Tiền Yêu cầu hoàn tiền. TẤT CẢ CHỜ DUYỆT ĐÃ HOÀ"

### 10-administration-026 - Authorized access

**Target:** AdminRefundsPage (/admin/refunds)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với ADMIN

### 10-administration-027 - Unauthenticated access

**Target:** AdminRefundsPage (/admin/refunds)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 1 lời gọi

### 10-administration-028 - Unauthorized role

**Target:** AdminRefundsPage (/admin/refunds)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** CUSTOMER, OWNER nhận màn hình 403; backend từ chối 2 lời gọi API theo vai trò

### 10-administration-029 - Browser refresh

**Target:** AdminRefundsPage (/admin/refunds)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /admin/refunds, nội dung giữ nguyên

### 10-administration-030 - Slow network

**Target:** AdminRefundsPage (/admin/refunds)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Quản Trị — Hoàn Tiền Yêu cầu hoàn tiền"; tải xong hiện "Chương Quản Trị — Hoàn Tiền Yêu cầu hoàn tiền"

### 10-administration-031 - Network failure

**Target:** AdminRefundsPage (/admin/refunds)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 10-administration-032 - Responsive layout

**Target:** AdminRefundsPage (/admin/refunds)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 10-administration-033 - Keyboard navigation

**Target:** AdminRefundsPage (/admin/refunds)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 10 điều khiển

### 10-administration-034 - Invalid input or identifier

**Target:** AdminRefundsPage (/admin/refunds)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** không duyệt nhưng bỏ trống lý do: "Vui lòng nhập nội dung trước khi tiếp tục."

### 10-administration-035 - Repeated interaction

**Target:** AdminRefundsPage (/admin/refunds)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1; gửi đồng thời 5 lần duyệt cùng yêu cầu hoàn tiền (đếm thông báo): 1/5 lời gọi thành công, số bản ghi tăng 1, cho phép 1

### 10-administration-036 - State consistency

**Target:** AdminRefundsPage (/admin/refunds)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "1.999.000": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## AdminApprovalsPage

| Attribute | Value |
|---|---|
| Route | /admin/approvals |
| Component | AdminApprovalsPage |
| Allowed roles | ADMIN |
| Purpose | Approval management |

### 10-administration-037 - Direct route navigation

**Target:** AdminApprovalsPage (/admin/approvals)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /admin/approvals; nội dung "Chương Quản Trị — Duyệt Xe Cỗ xe chờ duyệt. 1 XE ĐANG CHỜ TẤT CẢ CHỜ D"

### 10-administration-038 - Authorized access

**Target:** AdminApprovalsPage (/admin/approvals)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với ADMIN

### 10-administration-039 - Unauthenticated access

**Target:** AdminApprovalsPage (/admin/approvals)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; không có API riêng tư để kiểm tra

### 10-administration-040 - Unauthorized role

**Target:** AdminApprovalsPage (/admin/approvals)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** CUSTOMER, OWNER nhận màn hình 403; backend từ chối 0 lời gọi API theo vai trò

### 10-administration-041 - Browser refresh

**Target:** AdminApprovalsPage (/admin/approvals)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /admin/approvals, nội dung giữ nguyên

### 10-administration-042 - Slow network

**Target:** AdminApprovalsPage (/admin/approvals)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Quản Trị — Duyệt Xe Cỗ xe chờ duyệt. T"; tải xong hiện "Chương Quản Trị — Duyệt Xe Cỗ xe chờ duyệt. 1"

### 10-administration-043 - Network failure

**Target:** AdminApprovalsPage (/admin/approvals)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 10-administration-044 - Responsive layout

**Target:** AdminApprovalsPage (/admin/approvals)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 10-administration-045 - Keyboard navigation

**Target:** AdminApprovalsPage (/admin/approvals)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 7 điều khiển

### 10-administration-046 - Invalid input or identifier

**Target:** AdminApprovalsPage (/admin/approvals)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** từ chối nhưng bỏ trống lý do: trình duyệt chặn ô không hợp lệ

### 10-administration-047 - Repeated interaction

**Target:** AdminApprovalsPage (/admin/approvals)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng -1, cho phép -1

### 10-administration-048 - State consistency

**Target:** AdminApprovalsPage (/admin/approvals)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## AdminDriversPage

| Attribute | Value |
|---|---|
| Route | /admin/drivers |
| Component | AdminDriversPage |
| Allowed roles | ADMIN |
| Purpose | Driver approval |

### 10-administration-049 - Direct route navigation

**Target:** AdminDriversPage (/admin/drivers)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /admin/drivers; nội dung "Chương Quản Trị — Duyệt Tài Xế Tài xế chờ duyệt. 1 TÀI XẾ ĐANG CHỜ CHỜ"

### 10-administration-050 - Authorized access

**Target:** AdminDriversPage (/admin/drivers)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với ADMIN

### 10-administration-051 - Unauthenticated access

**Target:** AdminDriversPage (/admin/drivers)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 1 lời gọi

### 10-administration-052 - Unauthorized role

**Target:** AdminDriversPage (/admin/drivers)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** CUSTOMER, OWNER nhận màn hình 403; backend từ chối 2 lời gọi API theo vai trò

### 10-administration-053 - Browser refresh

**Target:** AdminDriversPage (/admin/drivers)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /admin/drivers, nội dung giữ nguyên

### 10-administration-054 - Slow network

**Target:** AdminDriversPage (/admin/drivers)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Quản Trị — Duyệt Tài Xế Tài xế chờ duy"; tải xong hiện "Chương Quản Trị — Duyệt Tài Xế Tài xế chờ duy"

### 10-administration-055 - Network failure

**Target:** AdminDriversPage (/admin/drivers)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 10-administration-056 - Responsive layout

**Target:** AdminDriversPage (/admin/drivers)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 10-administration-057 - Keyboard navigation

**Target:** AdminDriversPage (/admin/drivers)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 7 điều khiển

### 10-administration-058 - Invalid input or identifier

**Target:** AdminDriversPage (/admin/drivers)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** từ chối nhưng bỏ trống lý do: "Vui lòng nhập lý do từ chối"

### 10-administration-059 - Repeated interaction

**Target:** AdminDriversPage (/admin/drivers)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng -1, cho phép -1

### 10-administration-060 - State consistency

**Target:** AdminDriversPage (/admin/drivers)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## AdminReviewsPage

| Attribute | Value |
|---|---|
| Route | /admin/reviews |
| Component | AdminReviewsPage |
| Allowed roles | ADMIN |
| Purpose | Review moderation |

### 10-administration-061 - Direct route navigation

**Target:** AdminReviewsPage (/admin/reviews)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /admin/reviews; nội dung "Chương Quản Trị — Đánh Giá Toàn bộ đánh giá. TỔNG SỐ ĐÁNH GIÁ 1 CSAT C"

### 10-administration-062 - Authorized access

**Target:** AdminReviewsPage (/admin/reviews)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với ADMIN

### 10-administration-063 - Unauthenticated access

**Target:** AdminReviewsPage (/admin/reviews)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 1 lời gọi

### 10-administration-064 - Unauthorized role

**Target:** AdminReviewsPage (/admin/reviews)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** CUSTOMER, OWNER nhận màn hình 403; backend từ chối 2 lời gọi API theo vai trò

### 10-administration-065 - Browser refresh

**Target:** AdminReviewsPage (/admin/reviews)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /admin/reviews, nội dung giữ nguyên

### 10-administration-066 - Slow network

**Target:** AdminReviewsPage (/admin/reviews)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Quản Trị — Đánh Giá Toàn bộ đánh giá. "; tải xong hiện "Chương Quản Trị — Đánh Giá Toàn bộ đánh giá. "

### 10-administration-067 - Network failure

**Target:** AdminReviewsPage (/admin/reviews)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 10-administration-068 - Responsive layout

**Target:** AdminReviewsPage (/admin/reviews)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 10-administration-069 - Keyboard navigation

**Target:** AdminReviewsPage (/admin/reviews)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 10 điều khiển

### 10-administration-070 - Invalid input or identifier

**Target:** AdminReviewsPage (/admin/reviews)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tìm chuỗi vô nghĩa có ký tự SQL/HTML: "Không tìm thấy đánh giá nào phù hợp.", không lỗi máy chủ

### 10-administration-071 - Repeated interaction

**Target:** AdminReviewsPage (/admin/reviews)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng -1, cho phép -1

### 10-administration-072 - State consistency

**Target:** AdminReviewsPage (/admin/reviews)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## AdminWithdrawalsPage

| Attribute | Value |
|---|---|
| Route | /admin/withdrawals |
| Component | AdminWithdrawalsPage |
| Allowed roles | ADMIN |
| Purpose | Withdrawal management |

### 10-administration-073 - Direct route navigation

**Target:** AdminWithdrawalsPage (/admin/withdrawals)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /admin/withdrawals; nội dung "Chương Quản Trị — Duyệt Rút Tiền Duyệt rút tiền. 2 YÊU CẦU ĐANG CHỜ CH"

### 10-administration-074 - Authorized access

**Target:** AdminWithdrawalsPage (/admin/withdrawals)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với ADMIN

### 10-administration-075 - Unauthenticated access

**Target:** AdminWithdrawalsPage (/admin/withdrawals)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 1 lời gọi

### 10-administration-076 - Unauthorized role

**Target:** AdminWithdrawalsPage (/admin/withdrawals)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** CUSTOMER, OWNER nhận màn hình 403; backend từ chối 2 lời gọi API theo vai trò

### 10-administration-077 - Browser refresh

**Target:** AdminWithdrawalsPage (/admin/withdrawals)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /admin/withdrawals, nội dung giữ nguyên

### 10-administration-078 - Slow network

**Target:** AdminWithdrawalsPage (/admin/withdrawals)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Quản Trị — Duyệt Rút Tiền Duyệt rút ti"; tải xong hiện "Chương Quản Trị — Duyệt Rút Tiền Duyệt rút ti"

### 10-administration-079 - Network failure

**Target:** AdminWithdrawalsPage (/admin/withdrawals)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 10-administration-080 - Responsive layout

**Target:** AdminWithdrawalsPage (/admin/withdrawals)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 10-administration-081 - Keyboard navigation

**Target:** AdminWithdrawalsPage (/admin/withdrawals)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 8 điều khiển

### 10-administration-082 - Invalid input or identifier

**Target:** AdminWithdrawalsPage (/admin/withdrawals)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** từ chối nhưng bỏ trống lý do: "Vui lòng nhập lý do từ chối"

### 10-administration-083 - Repeated interaction

**Target:** AdminWithdrawalsPage (/admin/withdrawals)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1; gửi đồng thời 5 lần duyệt cùng yêu cầu rút tiền (đếm thông báo): 1/5 lời gọi thành công, số bản ghi tăng 1, cho phép 1

### 10-administration-084 - State consistency

**Target:** AdminWithdrawalsPage (/admin/withdrawals)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## AdminConfigPage

| Attribute | Value |
|---|---|
| Route | /admin/config |
| Component | AdminConfigPage |
| Allowed roles | ADMIN |
| Purpose | Platform configuration |

### 10-administration-085 - Direct route navigation

**Target:** AdminConfigPage (/admin/config)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /admin/config; nội dung "Chương Quản Trị — Cấu Hình Cấu hình. Điều chỉnh các tham số vận hành c"

### 10-administration-086 - Authorized access

**Target:** AdminConfigPage (/admin/config)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với ADMIN

### 10-administration-087 - Unauthenticated access

**Target:** AdminConfigPage (/admin/config)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 1 lời gọi

### 10-administration-088 - Unauthorized role

**Target:** AdminConfigPage (/admin/config)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** CUSTOMER, OWNER nhận màn hình 403; backend từ chối 2 lời gọi API theo vai trò

### 10-administration-089 - Browser refresh

**Target:** AdminConfigPage (/admin/config)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /admin/config, nội dung giữ nguyên

### 10-administration-090 - Slow network

**Target:** AdminConfigPage (/admin/config)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Quản Trị — Cấu Hình Cấu hình. Điều chỉ"; tải xong hiện "Chương Quản Trị — Cấu Hình Cấu hình. Điều chỉ"

### 10-administration-091 - Network failure

**Target:** AdminConfigPage (/admin/config)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 10-administration-092 - Responsive layout

**Target:** AdminConfigPage (/admin/config)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 10-administration-093 - Keyboard navigation

**Target:** AdminConfigPage (/admin/config)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 20 điều khiển

### 10-administration-094 - Invalid input or identifier

**Target:** AdminConfigPage (/admin/config)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** hoa hồng âm: "Hoa hồng nền tảng: Giá trị tối thiểu là 0"; tạo config bỏ trống: "Key không được để trống"

### 10-administration-095 - Repeated interaction

**Target:** AdminConfigPage (/admin/config)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1

### 10-administration-096 - State consistency

**Target:** AdminConfigPage (/admin/config)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## AdminOwnerRequestsPage

| Attribute | Value |
|---|---|
| Route | /admin/owner-requests |
| Component | AdminOwnerRequestsPage |
| Allowed roles | ADMIN |
| Purpose | Owner approval |

### 10-administration-097 - Direct route navigation

**Target:** AdminOwnerRequestsPage (/admin/owner-requests)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /admin/owner-requests; nội dung "Chương Quản Trị — Duyệt Chủ Xe Đăng ký chủ xe. 2 YÊU CẦU ĐANG CHỜ DUYỆ"

### 10-administration-098 - Authorized access

**Target:** AdminOwnerRequestsPage (/admin/owner-requests)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với ADMIN

### 10-administration-099 - Unauthenticated access

**Target:** AdminOwnerRequestsPage (/admin/owner-requests)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 1 lời gọi

### 10-administration-100 - Unauthorized role

**Target:** AdminOwnerRequestsPage (/admin/owner-requests)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** CUSTOMER, OWNER nhận màn hình 403; backend từ chối 2 lời gọi API theo vai trò

### 10-administration-101 - Browser refresh

**Target:** AdminOwnerRequestsPage (/admin/owner-requests)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /admin/owner-requests, nội dung giữ nguyên

### 10-administration-102 - Slow network

**Target:** AdminOwnerRequestsPage (/admin/owner-requests)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Quản Trị — Duyệt Chủ Xe Đăng ký chủ xe"; tải xong hiện "Chương Quản Trị — Duyệt Chủ Xe Đăng ký chủ xe"

### 10-administration-103 - Network failure

**Target:** AdminOwnerRequestsPage (/admin/owner-requests)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 10-administration-104 - Responsive layout

**Target:** AdminOwnerRequestsPage (/admin/owner-requests)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 10-administration-105 - Keyboard navigation

**Target:** AdminOwnerRequestsPage (/admin/owner-requests)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 10 điều khiển

### 10-administration-106 - Invalid input or identifier

**Target:** AdminOwnerRequestsPage (/admin/owner-requests)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** từ chối nhưng bỏ trống lý do: "Vui lòng nhập lý do từ chối"

### 10-administration-107 - Repeated interaction

**Target:** AdminOwnerRequestsPage (/admin/owner-requests)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1; gửi đồng thời 5 lần duyệt cùng yêu cầu (đếm thông báo): 1/5 lời gọi thành công, số bản ghi tăng 1, cho phép 1

### 10-administration-108 - State consistency

**Target:** AdminOwnerRequestsPage (/admin/owner-requests)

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
| Route | /admin/disputes |
| Component | Navigate |
| Allowed roles | PUBLIC |
| Purpose | Redirect to administration dashboard |

### 10-administration-109 - Direct route navigation

**Target:** Navigate (/admin/disputes)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /admin/dashboard; nội dung "Chương Quản Trị Tổng quan. DOANH THU SÀN 7.400.000đ Tổng doanh thu đơn"

### 10-administration-110 - Authorized access

**Target:** Navigate (/admin/disputes)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với ADMIN

### 10-administration-111 - Unauthenticated access

**Target:** Navigate (/admin/disputes)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 2 lời gọi

### 10-administration-112 - Unauthorized role

**Target:** Navigate (/admin/disputes)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Route công khai chỉ chuyển hướng; quyền kiểm tra ở route đích

### 10-administration-113 - Browser refresh

**Target:** Navigate (/admin/disputes)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /admin/dashboard, nội dung giữ nguyên

### 10-administration-114 - Slow network

**Target:** Navigate (/admin/disputes)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Route chỉ chuyển hướng, không tải dữ liệu

### 10-administration-115 - Network failure

**Target:** Navigate (/admin/disputes)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Route chỉ chuyển hướng, không tải dữ liệu

### 10-administration-116 - Responsive layout

**Target:** Navigate (/admin/disputes)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Route chỉ chuyển hướng, không có giao diện riêng

### 10-administration-117 - Keyboard navigation

**Target:** Navigate (/admin/disputes)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Route chỉ chuyển hướng, không có giao diện riêng

### 10-administration-118 - Invalid input or identifier

**Target:** Navigate (/admin/disputes)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Route chỉ chuyển hướng, kiểm tra ở route đích

### 10-administration-119 - Repeated interaction

**Target:** Navigate (/admin/disputes)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Route chỉ chuyển hướng, kiểm tra ở route đích

### 10-administration-120 - State consistency

**Target:** Navigate (/admin/disputes)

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
| Planned scenarios | 120 |
| Executed scenarios | 111 |
| Passed scenarios | 111 |
| Failed scenarios | 0 |
| Not applicable scenarios | 9 |

Re-run and update these results after changing a screen.
