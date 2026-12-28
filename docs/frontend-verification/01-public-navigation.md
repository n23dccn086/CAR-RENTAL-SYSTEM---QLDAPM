# Frontend Verification Specification

Module: 01-public-navigation

Reference: frontend/src/App.jsx

Status: Executed on 2026-12-28 (automated browser run).

Method, environment and defects found: [ket-qua-thuc-thi.md](ket-qua-thuc-thi.md).

Expected results describe acceptance criteria.

Mark scenarios as not applicable where the relevant feature does not exist.

---

## HomePage

| Attribute | Value |
|---|---|
| Route | / |
| Component | HomePage |
| Allowed roles | PUBLIC |
| Purpose | Homepage navigation |

### 01-public-navigation-001 - Direct route navigation

**Target:** HomePage (/)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /; nội dung "automobile Chương Khởi — Hành Trình Thuê xe tựa như thi nhân. 01 Chẳng"

### 01-public-navigation-002 - Authorized access

**Target:** HomePage (/)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, OWNER, ADMIN

### 01-public-navigation-003 - Unauthenticated access

**Target:** HomePage (/)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trang công khai, khách vãng lai vào được /

### 01-public-navigation-004 - Unauthorized role

**Target:** HomePage (/)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trang công khai: mọi vai trò đều vào được (xem kịch bản Authorized access)

### 01-public-navigation-005 - Browser refresh

**Target:** HomePage (/)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /, nội dung giữ nguyên

### 01-public-navigation-006 - Slow network

**Target:** HomePage (/)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "automobile Chương Khởi — Hành Trình Thuê xe t"; tải xong hiện "automobile Chương Khởi — Hành Trình Thuê xe t"

### 01-public-navigation-007 - Network failure

**Target:** HomePage (/)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 01-public-navigation-008 - Responsive layout

**Target:** HomePage (/)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 01-public-navigation-009 - Keyboard navigation

**Target:** HomePage (/)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 5 điều khiển

### 01-public-navigation-010 - Invalid input or identifier

**Target:** HomePage (/)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Trang chủ không có ô nhập và không có tham số trên URL

### 01-public-navigation-011 - Repeated interaction

**Target:** HomePage (/)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp liên kết xe: tới /cars/2, 0 lời gọi ghi

### 01-public-navigation-012 - State consistency

**Target:** HomePage (/)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## SearchPage

| Attribute | Value |
|---|---|
| Route | /search |
| Component | SearchPage |
| Allowed roles | PUBLIC |
| Purpose | Vehicle search |

### 01-public-navigation-013 - Direct route navigation

**Target:** SearchPage (/search)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /search; nội dung "Chương Bộ Sưu Tập Dạo bộ sưu tập. ĐỊA ĐIỂM SỐ CHỖ 4 chỗ 5 chỗ 7 chỗ MẪ"

### 01-public-navigation-014 - Authorized access

**Target:** SearchPage (/search)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, OWNER, ADMIN

### 01-public-navigation-015 - Unauthenticated access

**Target:** SearchPage (/search)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trang công khai, khách vãng lai vào được /search

### 01-public-navigation-016 - Unauthorized role

**Target:** SearchPage (/search)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trang công khai: mọi vai trò đều vào được (xem kịch bản Authorized access)

### 01-public-navigation-017 - Browser refresh

**Target:** SearchPage (/search)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /search, nội dung giữ nguyên

### 01-public-navigation-018 - Slow network

**Target:** SearchPage (/search)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Bộ Sưu Tập Dạo bộ sưu tập. ĐỊA ĐIỂM SỐ"; tải xong hiện "Chương Bộ Sưu Tập Dạo bộ sưu tập. ĐỊA ĐIỂM SỐ"

### 01-public-navigation-019 - Network failure

**Target:** SearchPage (/search)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 01-public-navigation-020 - Responsive layout

**Target:** SearchPage (/search)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 01-public-navigation-021 - Keyboard navigation

**Target:** SearchPage (/search)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 21 điều khiển

### 01-public-navigation-022 - Invalid input or identifier

**Target:** SearchPage (/search)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tìm chuỗi vô nghĩa có ký tự SQL/HTML: "Không tìm thấy cỗ xe phù hợp.", không lỗi máy chủ

### 01-public-navigation-023 - Repeated interaction

**Target:** SearchPage (/search)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi sắp xếp giá liên tục khi mạng trả lời không theo thứ tự: danh sách khớp lựa chọn cuối

### 01-public-navigation-024 - State consistency

**Target:** SearchPage (/search)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## SearchPage

| Attribute | Value |
|---|---|
| Route | /cars |
| Component | SearchPage |
| Allowed roles | PUBLIC |
| Purpose | Vehicle collection |

### 01-public-navigation-025 - Direct route navigation

**Target:** SearchPage (/cars)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /cars; nội dung "Chương Bộ Sưu Tập Dạo bộ sưu tập. ĐỊA ĐIỂM SỐ CHỖ 4 chỗ 5 chỗ 7 chỗ MẪ"

### 01-public-navigation-026 - Authorized access

**Target:** SearchPage (/cars)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, OWNER, ADMIN

### 01-public-navigation-027 - Unauthenticated access

**Target:** SearchPage (/cars)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trang công khai, khách vãng lai vào được /cars

### 01-public-navigation-028 - Unauthorized role

**Target:** SearchPage (/cars)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trang công khai: mọi vai trò đều vào được (xem kịch bản Authorized access)

### 01-public-navigation-029 - Browser refresh

**Target:** SearchPage (/cars)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /cars, nội dung giữ nguyên

### 01-public-navigation-030 - Slow network

**Target:** SearchPage (/cars)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Bộ Sưu Tập Dạo bộ sưu tập. ĐỊA ĐIỂM SỐ"; tải xong hiện "Chương Bộ Sưu Tập Dạo bộ sưu tập. ĐỊA ĐIỂM SỐ"

### 01-public-navigation-031 - Network failure

**Target:** SearchPage (/cars)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 01-public-navigation-032 - Responsive layout

**Target:** SearchPage (/cars)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 01-public-navigation-033 - Keyboard navigation

**Target:** SearchPage (/cars)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 21 điều khiển

### 01-public-navigation-034 - Invalid input or identifier

**Target:** SearchPage (/cars)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tìm chuỗi vô nghĩa có ký tự SQL/HTML: "Không tìm thấy cỗ xe phù hợp.", không lỗi máy chủ

### 01-public-navigation-035 - Repeated interaction

**Target:** SearchPage (/cars)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi sắp xếp giá liên tục khi mạng trả lời không theo thứ tự: danh sách khớp lựa chọn cuối

### 01-public-navigation-036 - State consistency

**Target:** SearchPage (/cars)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## CarDetailPage

| Attribute | Value |
|---|---|
| Route | /cars/:id |
| Component | CarDetailPage |
| Allowed roles | PUBLIC |
| Purpose | Vehicle details |

### 01-public-navigation-037 - Direct route navigation

**Target:** CarDetailPage (/cars/:id)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /cars/1; nội dung "← VỀ BỘ SƯU TẬP 🚗 Chi tiết Toyota Camry 2.5Q ★★★★★ Chưa có điểm (0 lư"

### 01-public-navigation-038 - Authorized access

**Target:** CarDetailPage (/cars/:id)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, OWNER, ADMIN

### 01-public-navigation-039 - Unauthenticated access

**Target:** CarDetailPage (/cars/:id)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trang công khai, khách vãng lai vào được /cars/1

### 01-public-navigation-040 - Unauthorized role

**Target:** CarDetailPage (/cars/:id)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trang công khai: mọi vai trò đều vào được (xem kịch bản Authorized access)

### 01-public-navigation-041 - Browser refresh

**Target:** CarDetailPage (/cars/:id)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /cars/1, nội dung giữ nguyên

### 01-public-navigation-042 - Slow network

**Target:** CarDetailPage (/cars/:id)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Đang tải..."; tải xong hiện "← VỀ BỘ SƯU TẬP 🚗 Chi tiết Toyota Camry 2.5Q"

### 01-public-navigation-043 - Network failure

**Target:** CarDetailPage (/cars/:id)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 01-public-navigation-044 - Responsive layout

**Target:** CarDetailPage (/cars/:id)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 01-public-navigation-045 - Keyboard navigation

**Target:** CarDetailPage (/cars/:id)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 2 điều khiển

### 01-public-navigation-046 - Invalid input or identifier

**Target:** CarDetailPage (/cars/:id)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** id=999999: "Không tìm thấy cỗ xe."; id=abc: "Không tìm thấy cỗ xe."

### 01-public-navigation-047 - Repeated interaction

**Target:** CarDetailPage (/cars/:id)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp nút đặt xe: tới /booking/1, chưa tạo đơn nào

### 01-public-navigation-048 - State consistency

**Target:** CarDetailPage (/cars/:id)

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
| Executed scenarios | 47 |
| Passed scenarios | 47 |
| Failed scenarios | 0 |
| Not applicable scenarios | 1 |

Re-run and update these results after changing a screen.
