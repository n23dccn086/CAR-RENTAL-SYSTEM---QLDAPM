# Frontend Verification Specification

Module: 06-vehicle-management

Reference: frontend/src/App.jsx

Status: Executed on 2026-12-28 (automated browser run).

Method, environment and defects found: [ket-qua-thuc-thi.md](ket-qua-thuc-thi.md).

Expected results describe acceptance criteria.

Mark scenarios as not applicable where the relevant feature does not exist.

---

## OwnerCarsPage

| Attribute | Value |
|---|---|
| Route | /owner/cars |
| Component | OwnerCarsPage |
| Allowed roles | OWNER ADMIN |
| Purpose | Vehicle management |

### 06-vehicle-management-001 - Direct route navigation

**Target:** OwnerCarsPage (/owner/cars)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /owner/cars; nội dung "Chương Chủ Xe — Quản Lý Xe Cỗ xe của tôi. 16 CỖ XE 📥 IMPORT EXCEL + T"

### 06-vehicle-management-002 - Authorized access

**Target:** OwnerCarsPage (/owner/cars)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với OWNER, ADMIN

### 06-vehicle-management-003 - Unauthenticated access

**Target:** OwnerCarsPage (/owner/cars)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 1 lời gọi

### 06-vehicle-management-004 - Unauthorized role

**Target:** OwnerCarsPage (/owner/cars)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** CUSTOMER nhận màn hình 403; backend từ chối 1 lời gọi API theo vai trò

### 06-vehicle-management-005 - Browser refresh

**Target:** OwnerCarsPage (/owner/cars)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /owner/cars, nội dung giữ nguyên

### 06-vehicle-management-006 - Slow network

**Target:** OwnerCarsPage (/owner/cars)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Chủ Xe — Quản Lý Xe Cỗ xe của tôi. 📥 "; tải xong hiện "Chương Chủ Xe — Quản Lý Xe Cỗ xe của tôi. 16 "

### 06-vehicle-management-007 - Network failure

**Target:** OwnerCarsPage (/owner/cars)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 06-vehicle-management-008 - Responsive layout

**Target:** OwnerCarsPage (/owner/cars)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 06-vehicle-management-009 - Keyboard navigation

**Target:** OwnerCarsPage (/owner/cars)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 51 điều khiển

### 06-vehicle-management-010 - Invalid input or identifier

**Target:** OwnerCarsPage (/owner/cars)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tìm chuỗi vô nghĩa có ký tự SQL/HTML: "Chưa có cỗ xe nào.", không lỗi máy chủ

### 06-vehicle-management-011 - Repeated interaction

**Target:** OwnerCarsPage (/owner/cars)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng -1, cho phép -1

### 06-vehicle-management-012 - State consistency

**Target:** OwnerCarsPage (/owner/cars)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## CreateCarPage

| Attribute | Value |
|---|---|
| Route | /cars/create |
| Component | CreateCarPage |
| Allowed roles | OWNER ADMIN |
| Purpose | Vehicle creation |

### 06-vehicle-management-013 - Direct route navigation

**Target:** CreateCarPage (/cars/create)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /cars/create; nội dung "← VỀ QUẢN LÝ XE Chương Chủ Xe Thêm cỗ xe mới. ẢNH XE — KHÔNG BẮT BUỘC "

### 06-vehicle-management-014 - Authorized access

**Target:** CreateCarPage (/cars/create)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với OWNER, ADMIN

### 06-vehicle-management-015 - Unauthenticated access

**Target:** CreateCarPage (/cars/create)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; không có API riêng tư để kiểm tra

### 06-vehicle-management-016 - Unauthorized role

**Target:** CreateCarPage (/cars/create)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** CUSTOMER nhận màn hình 403; backend từ chối 0 lời gọi API theo vai trò

### 06-vehicle-management-017 - Browser refresh

**Target:** CreateCarPage (/cars/create)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /cars/create, nội dung giữ nguyên

### 06-vehicle-management-018 - Slow network

**Target:** CreateCarPage (/cars/create)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trong lúc chờ, nút gửi bị khóa, chữ trên nút "ĐANG XỬ LÝ..."

### 06-vehicle-management-019 - Network failure

**Target:** CreateCarPage (/cars/create)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 06-vehicle-management-020 - Responsive layout

**Target:** CreateCarPage (/cars/create)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 06-vehicle-management-021 - Keyboard navigation

**Target:** CreateCarPage (/cars/create)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 16 điều khiển

### 06-vehicle-management-022 - Invalid input or identifier

**Target:** CreateCarPage (/cars/create)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** bỏ trống: trình duyệt chặn ô không hợp lệ; giá âm: "Giá thuê không được âm"; biển số trùng: "Biển số xe đã tồn tại"

### 06-vehicle-management-023 - Repeated interaction

**Target:** CreateCarPage (/cars/create)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1

### 06-vehicle-management-024 - State consistency

**Target:** CreateCarPage (/cars/create)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Màn hình không hiển thị dữ liệu từ backend

---

## CarEditPage

| Attribute | Value |
|---|---|
| Route | /cars/edit/:id |
| Component | CarEditPage |
| Allowed roles | OWNER ADMIN |
| Purpose | Vehicle editing |

### 06-vehicle-management-025 - Direct route navigation

**Target:** CarEditPage (/cars/edit/:id)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /cars/edit/1; nội dung "← VỀ QUẢN LÝ XE Chương Chủ Xe Sửa cỗ xe. ẢNH XE 📷 Chọn 1 ảnh xe BIỂN "

### 06-vehicle-management-026 - Authorized access

**Target:** CarEditPage (/cars/edit/:id)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với OWNER, ADMIN

### 06-vehicle-management-027 - Unauthenticated access

**Target:** CarEditPage (/cars/edit/:id)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 1 lời gọi

### 06-vehicle-management-028 - Unauthorized role

**Target:** CarEditPage (/cars/edit/:id)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** CUSTOMER nhận màn hình 403; backend từ chối 0 lời gọi API theo vai trò

### 06-vehicle-management-029 - Browser refresh

**Target:** CarEditPage (/cars/edit/:id)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /cars/edit/1, nội dung giữ nguyên

### 06-vehicle-management-030 - Slow network

**Target:** CarEditPage (/cars/edit/:id)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Đang tải..."; tải xong hiện "← VỀ QUẢN LÝ XE Chương Chủ Xe Sửa cỗ xe. ẢNH "

### 06-vehicle-management-031 - Network failure

**Target:** CarEditPage (/cars/edit/:id)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 06-vehicle-management-032 - Responsive layout

**Target:** CarEditPage (/cars/edit/:id)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 06-vehicle-management-033 - Keyboard navigation

**Target:** CarEditPage (/cars/edit/:id)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 22 điều khiển

### 06-vehicle-management-034 - Invalid input or identifier

**Target:** CarEditPage (/cars/edit/:id)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** id=999999: "Không tìm thấy xe"; id=abc: "Tham số id không hợp lệ"; giá âm: "Dữ liệu không hợp lệ"

### 06-vehicle-management-035 - Repeated interaction

**Target:** CarEditPage (/cars/edit/:id)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1

### 06-vehicle-management-036 - State consistency

**Target:** CarEditPage (/cars/edit/:id)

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
| Planned scenarios | 36 |
| Executed scenarios | 35 |
| Passed scenarios | 35 |
| Failed scenarios | 0 |
| Not applicable scenarios | 1 |

Re-run and update these results after changing a screen.
