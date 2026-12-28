# Frontend Verification Specification

Module: 02-authentication

Reference: frontend/src/App.jsx

Status: Executed on 2026-12-28 (automated browser run).

Method, environment and defects found: [ket-qua-thuc-thi.md](ket-qua-thuc-thi.md).

Expected results describe acceptance criteria.

Mark scenarios as not applicable where the relevant feature does not exist.

---

## LoginPage

| Attribute | Value |
|---|---|
| Route | /login |
| Component | LoginPage |
| Allowed roles | PUBLIC |
| Purpose | User login |

### 02-authentication-001 - Direct route navigation

**Target:** LoginPage (/login)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /login; nội dung "Chương Đăng Nhập Chào trở lại. SỐ ĐIỆN THOẠI * MẬT KHẨU * Quên mật khẩ"

### 02-authentication-002 - Authorized access

**Target:** LoginPage (/login)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, OWNER, ADMIN

### 02-authentication-003 - Unauthenticated access

**Target:** LoginPage (/login)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trang công khai, khách vãng lai vào được /login

### 02-authentication-004 - Unauthorized role

**Target:** LoginPage (/login)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trang công khai: mọi vai trò đều vào được (xem kịch bản Authorized access)

### 02-authentication-005 - Browser refresh

**Target:** LoginPage (/login)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /login, nội dung giữ nguyên

### 02-authentication-006 - Slow network

**Target:** LoginPage (/login)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trong lúc chờ, nút gửi bị khóa, chữ trên nút "ĐANG XỬ LÝ..."

### 02-authentication-007 - Network failure

**Target:** LoginPage (/login)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 02-authentication-008 - Responsive layout

**Target:** LoginPage (/login)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 02-authentication-009 - Keyboard navigation

**Target:** LoginPage (/login)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 6 điều khiển

### 02-authentication-010 - Invalid input or identifier

**Target:** LoginPage (/login)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** bỏ trống: "Vui lòng nhập số điện thoại"; sai mật khẩu: "Sai số điện thoại hoặc mật khẩu"

### 02-authentication-011 - Repeated interaction

**Target:** LoginPage (/login)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 0, cho phép 0

### 02-authentication-012 - State consistency

**Target:** LoginPage (/login)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Màn hình không hiển thị dữ liệu từ backend

---

## RegisterPage

| Attribute | Value |
|---|---|
| Route | /register |
| Component | RegisterPage |
| Allowed roles | PUBLIC |
| Purpose | Account registration |

### 02-authentication-013 - Direct route navigation

**Target:** RegisterPage (/register)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /register; nội dung "Chương Khai Sinh Ghi tên. HỌ TÊN * SỐ ĐIỆN THOẠI * EMAIL MẬT KHẨU * XÁ"

### 02-authentication-014 - Authorized access

**Target:** RegisterPage (/register)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, OWNER, ADMIN

### 02-authentication-015 - Unauthenticated access

**Target:** RegisterPage (/register)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trang công khai, khách vãng lai vào được /register

### 02-authentication-016 - Unauthorized role

**Target:** RegisterPage (/register)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trang công khai: mọi vai trò đều vào được (xem kịch bản Authorized access)

### 02-authentication-017 - Browser refresh

**Target:** RegisterPage (/register)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /register, nội dung giữ nguyên

### 02-authentication-018 - Slow network

**Target:** RegisterPage (/register)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trong lúc chờ, nút gửi bị khóa, chữ trên nút "ĐANG XỬ LÝ..."

### 02-authentication-019 - Network failure

**Target:** RegisterPage (/register)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 02-authentication-020 - Responsive layout

**Target:** RegisterPage (/register)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 02-authentication-021 - Keyboard navigation

**Target:** RegisterPage (/register)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 9 điều khiển

### 02-authentication-022 - Invalid input or identifier

**Target:** RegisterPage (/register)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** bỏ trống: "Họ tên phải có ít nhất 2 ký tự"; SĐT đã có: "Số điện thoại đã được sử dụng"; mật khẩu nhập lại khác: "Mật khẩu xác nhận không khớp"

### 02-authentication-023 - Repeated interaction

**Target:** RegisterPage (/register)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1; gửi đồng thời 5 lần đăng ký cùng SĐT: 1/5 lời gọi thành công, số bản ghi tăng 1, cho phép 1

### 02-authentication-024 - State consistency

**Target:** RegisterPage (/register)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Màn hình không hiển thị dữ liệu từ backend

---

## ForgotPasswordPage

| Attribute | Value |
|---|---|
| Route | /forgot-password |
| Component | ForgotPasswordPage |
| Allowed roles | PUBLIC |
| Purpose | Password recovery |

### 02-authentication-025 - Direct route navigation

**Target:** ForgotPasswordPage (/forgot-password)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /forgot-password; nội dung "Chương Quên Mật Khẩu Quên mật khẩu. Nhập số điện thoại để nhận mã OTP "

### 02-authentication-026 - Authorized access

**Target:** ForgotPasswordPage (/forgot-password)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, OWNER, ADMIN

### 02-authentication-027 - Unauthenticated access

**Target:** ForgotPasswordPage (/forgot-password)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trang công khai, khách vãng lai vào được /forgot-password

### 02-authentication-028 - Unauthorized role

**Target:** ForgotPasswordPage (/forgot-password)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trang công khai: mọi vai trò đều vào được (xem kịch bản Authorized access)

### 02-authentication-029 - Browser refresh

**Target:** ForgotPasswordPage (/forgot-password)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /forgot-password, nội dung giữ nguyên

### 02-authentication-030 - Slow network

**Target:** ForgotPasswordPage (/forgot-password)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trong lúc chờ, nút gửi bị khóa, chữ trên nút "ĐANG GỬI..."

### 02-authentication-031 - Network failure

**Target:** ForgotPasswordPage (/forgot-password)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 02-authentication-032 - Responsive layout

**Target:** ForgotPasswordPage (/forgot-password)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 02-authentication-033 - Keyboard navigation

**Target:** ForgotPasswordPage (/forgot-password)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 3 điều khiển

### 02-authentication-034 - Invalid input or identifier

**Target:** ForgotPasswordPage (/forgot-password)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** bỏ trống: "Số điện thoại phải 10-11 chữ số"; SĐT sai dạng: "Số điện thoại phải 10-11 chữ số"

### 02-authentication-035 - Repeated interaction

**Target:** ForgotPasswordPage (/forgot-password)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1

### 02-authentication-036 - State consistency

**Target:** ForgotPasswordPage (/forgot-password)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Màn hình không hiển thị dữ liệu từ backend

---

## ResetPasswordPage

| Attribute | Value |
|---|---|
| Route | /reset-password |
| Component | ResetPasswordPage |
| Allowed roles | PUBLIC |
| Purpose | Password reset |

### 02-authentication-037 - Direct route navigation

**Target:** ResetPasswordPage (/reset-password)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /reset-password; nội dung "Chương Đặt Lại Mật Khẩu Đặt lại mật khẩu. Nhập mã OTP từ console backe"

### 02-authentication-038 - Authorized access

**Target:** ResetPasswordPage (/reset-password)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, OWNER, ADMIN

### 02-authentication-039 - Unauthenticated access

**Target:** ResetPasswordPage (/reset-password)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trang công khai, khách vãng lai vào được /reset-password

### 02-authentication-040 - Unauthorized role

**Target:** ResetPasswordPage (/reset-password)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trang công khai: mọi vai trò đều vào được (xem kịch bản Authorized access)

### 02-authentication-041 - Browser refresh

**Target:** ResetPasswordPage (/reset-password)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /reset-password, nội dung giữ nguyên

### 02-authentication-042 - Slow network

**Target:** ResetPasswordPage (/reset-password)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Trong lúc chờ, nút gửi bị khóa, chữ trên nút "ĐANG XỬ LÝ..."

### 02-authentication-043 - Network failure

**Target:** ResetPasswordPage (/reset-password)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 02-authentication-044 - Responsive layout

**Target:** ResetPasswordPage (/reset-password)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 02-authentication-045 - Keyboard navigation

**Target:** ResetPasswordPage (/reset-password)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 8 điều khiển

### 02-authentication-046 - Invalid input or identifier

**Target:** ResetPasswordPage (/reset-password)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** bỏ trống: "OTP phải 6 chữ số"; OTP sai: "Mã OTP không đúng"

### 02-authentication-047 - Repeated interaction

**Target:** ResetPasswordPage (/reset-password)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1; đăng nhập được bằng mật khẩu mới

### 02-authentication-048 - State consistency

**Target:** ResetPasswordPage (/reset-password)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Màn hình không hiển thị dữ liệu từ backend

---

## ProfilePage

| Attribute | Value |
|---|---|
| Route | /profile |
| Component | ProfilePage |
| Allowed roles | CUSTOMER OWNER DRIVER ADMIN |
| Purpose | Account profile |

### 02-authentication-049 - Direct route navigation

**Target:** ProfilePage (/profile)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /profile; nội dung "Chương Hồ Sơ Trang cá nhân. T Trần Thị Khách 0900000003 THÔNG TIN CÁ N"

### 02-authentication-050 - Authorized access

**Target:** ProfilePage (/profile)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, OWNER, ADMIN (DRIVER không có tài khoản web)

### 02-authentication-051 - Unauthenticated access

**Target:** ProfilePage (/profile)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 1 lời gọi

### 02-authentication-052 - Unauthorized role

**Target:** ProfilePage (/profile)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Mọi vai trò có tài khoản web đều được phép, không có vai trò ngoài quyền

### 02-authentication-053 - Browser refresh

**Target:** ProfilePage (/profile)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /profile, nội dung giữ nguyên

### 02-authentication-054 - Slow network

**Target:** ProfilePage (/profile)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Hồ Sơ Trang cá nhân. ? Chưa đặt tên TH"; tải xong hiện "Chương Hồ Sơ Trang cá nhân. T Trần Thị Khách "

### 02-authentication-055 - Network failure

**Target:** ProfilePage (/profile)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 02-authentication-056 - Responsive layout

**Target:** ProfilePage (/profile)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 02-authentication-057 - Keyboard navigation

**Target:** ProfilePage (/profile)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 7 điều khiển

### 02-authentication-058 - Invalid input or identifier

**Target:** ProfilePage (/profile)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** tên trống: trình duyệt chặn ô không hợp lệ; email sai: trình duyệt chặn ô không hợp lệ

### 02-authentication-059 - Repeated interaction

**Target:** ProfilePage (/profile)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 0, cho phép 0

### 02-authentication-060 - State consistency

**Target:** ProfilePage (/profile)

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
| Planned scenarios | 60 |
| Executed scenarios | 55 |
| Passed scenarios | 55 |
| Failed scenarios | 0 |
| Not applicable scenarios | 5 |

Re-run and update these results after changing a screen.
