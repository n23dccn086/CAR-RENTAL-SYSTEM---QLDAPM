# Frontend Verification Specification

Module: 09-reviews-notifications

Reference: frontend/src/App.jsx

Status: Executed on 2026-12-28 (automated browser run).

Method, environment and defects found: [ket-qua-thuc-thi.md](ket-qua-thuc-thi.md).

Expected results describe acceptance criteria.

Mark scenarios as not applicable where the relevant feature does not exist.

---

## ReviewPage

| Attribute | Value |
|---|---|
| Route | /review/:bookingId |
| Component | ReviewPage |
| Allowed roles | CUSTOMER ADMIN |
| Purpose | Create review |

### 09-reviews-notifications-001 - Direct route navigation

**Target:** ReviewPage (/review/:bookingId)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /review/6; nội dung "Chương Đánh Giá Đánh giá chuyến đi. Chia sẻ trải nghiệm của bạn để giú"

### 09-reviews-notifications-002 - Authorized access

**Target:** ReviewPage (/review/:bookingId)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, ADMIN

### 09-reviews-notifications-003 - Unauthenticated access

**Target:** ReviewPage (/review/:bookingId)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 2 lời gọi

### 09-reviews-notifications-004 - Unauthorized role

**Target:** ReviewPage (/review/:bookingId)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** OWNER nhận màn hình 403; backend từ chối 0 lời gọi API theo vai trò

### 09-reviews-notifications-005 - Browser refresh

**Target:** ReviewPage (/review/:bookingId)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /review/6, nội dung giữ nguyên

### 09-reviews-notifications-006 - Slow network

**Target:** ReviewPage (/review/:bookingId)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Đang tải..."; tải xong hiện "Chương Đánh Giá Đánh giá chuyến đi. Chia sẻ t"

### 09-reviews-notifications-007 - Network failure

**Target:** ReviewPage (/review/:bookingId)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 09-reviews-notifications-008 - Responsive layout

**Target:** ReviewPage (/review/:bookingId)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 09-reviews-notifications-009 - Keyboard navigation

**Target:** ReviewPage (/review/:bookingId)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 13 điều khiển

### 09-reviews-notifications-010 - Invalid input or identifier

**Target:** ReviewPage (/review/:bookingId)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** id=999999: "Không tìm thấy đơn đặt xe"; id=abc: "Tham số id không hợp lệ"

### 09-reviews-notifications-011 - Repeated interaction

**Target:** ReviewPage (/review/:bookingId)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1; gửi đồng thời 5 đánh giá cùng đơn: 1/5 lời gọi thành công, số bản ghi tăng 1, cho phép 1

### 09-reviews-notifications-012 - State consistency

**Target:** ReviewPage (/review/:bookingId)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## ReviewPage

| Attribute | Value |
|---|---|
| Route | /my-reviews/:reviewId |
| Component | ReviewPage |
| Allowed roles | CUSTOMER ADMIN |
| Purpose | Review conversation |

### 09-reviews-notifications-013 - Direct route navigation

**Target:** ReviewPage (/my-reviews/:reviewId)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /my-reviews/1; nội dung "Chương Đánh Giá Đã đánh giá. BẠN ĐÃ ĐÁNH GIÁ ĐƠN #8 Xe sạch Xe: ★★★★★C"

### 09-reviews-notifications-014 - Authorized access

**Target:** ReviewPage (/my-reviews/:reviewId)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, ADMIN

### 09-reviews-notifications-015 - Unauthenticated access

**Target:** ReviewPage (/my-reviews/:reviewId)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 2 lời gọi

### 09-reviews-notifications-016 - Unauthorized role

**Target:** ReviewPage (/my-reviews/:reviewId)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** OWNER nhận màn hình 403; backend từ chối 0 lời gọi API theo vai trò

### 09-reviews-notifications-017 - Browser refresh

**Target:** ReviewPage (/my-reviews/:reviewId)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /my-reviews/1, nội dung giữ nguyên

### 09-reviews-notifications-018 - Slow network

**Target:** ReviewPage (/my-reviews/:reviewId)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Đang tải..."; tải xong hiện "Chương Đánh Giá Đã đánh giá. BẠN ĐÃ ĐÁNH GIÁ "

### 09-reviews-notifications-019 - Network failure

**Target:** ReviewPage (/my-reviews/:reviewId)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 09-reviews-notifications-020 - Responsive layout

**Target:** ReviewPage (/my-reviews/:reviewId)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 09-reviews-notifications-021 - Keyboard navigation

**Target:** ReviewPage (/my-reviews/:reviewId)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 2 điều khiển

### 09-reviews-notifications-022 - Invalid input or identifier

**Target:** ReviewPage (/my-reviews/:reviewId)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** id=999999: "Không tìm thấy đánh giá"; id=abc: "Không tìm thấy đánh giá"

### 09-reviews-notifications-023 - Repeated interaction

**Target:** ReviewPage (/my-reviews/:reviewId)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1

### 09-reviews-notifications-024 - State consistency

**Target:** ReviewPage (/my-reviews/:reviewId)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## OwnerReviewsPage

| Attribute | Value |
|---|---|
| Route | /owner/reviews |
| Component | OwnerReviewsPage |
| Allowed roles | OWNER ADMIN |
| Purpose | Owner review management |

### 09-reviews-notifications-025 - Direct route navigation

**Target:** OwnerReviewsPage (/owner/reviews)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /owner/reviews; nội dung "Chương Chủ Xe — Đánh Giá Khách nhận xét. Xem nhận xét của khách hàng v"

### 09-reviews-notifications-026 - Authorized access

**Target:** OwnerReviewsPage (/owner/reviews)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với OWNER, ADMIN

### 09-reviews-notifications-027 - Unauthenticated access

**Target:** OwnerReviewsPage (/owner/reviews)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; không có API riêng tư để kiểm tra

### 09-reviews-notifications-028 - Unauthorized role

**Target:** OwnerReviewsPage (/owner/reviews)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Passed (2026-12-28).

**Evidence:** CUSTOMER nhận màn hình 403; backend từ chối 0 lời gọi API theo vai trò

### 09-reviews-notifications-029 - Browser refresh

**Target:** OwnerReviewsPage (/owner/reviews)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /owner/reviews, nội dung giữ nguyên

### 09-reviews-notifications-030 - Slow network

**Target:** OwnerReviewsPage (/owner/reviews)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Chủ Xe — Đánh Giá Khách nhận xét. Xem "; tải xong hiện "Chương Chủ Xe — Đánh Giá Khách nhận xét. Xem "

### 09-reviews-notifications-031 - Network failure

**Target:** OwnerReviewsPage (/owner/reviews)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 09-reviews-notifications-032 - Responsive layout

**Target:** OwnerReviewsPage (/owner/reviews)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 09-reviews-notifications-033 - Keyboard navigation

**Target:** OwnerReviewsPage (/owner/reviews)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 8 điều khiển

### 09-reviews-notifications-034 - Invalid input or identifier

**Target:** OwnerReviewsPage (/owner/reviews)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** phản hồi trống: nút gửi bị khóa

### 09-reviews-notifications-035 - Repeated interaction

**Target:** OwnerReviewsPage (/owner/reviews)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp trên giao diện: 1 lời gọi ghi (1 thành công), số bản ghi tăng 1, cho phép 1

### 09-reviews-notifications-036 - State consistency

**Target:** OwnerReviewsPage (/owner/reviews)

**Preconditions:** Prepare a screen with backend-dependent information.

**Action:** Refresh data after a relevant backend state change.

**Expected result:** Displayed information reflects authoritative server state.

**Verification:** Compare the displayed values with the API response.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đổi dữ liệu ở CSDL thành "QX7": trước khi tải lại chưa có, sau khi tải lại hiện đúng; API trả cùng giá trị

---

## NotificationsPage

| Attribute | Value |
|---|---|
| Route | /notifications |
| Component | NotificationsPage |
| Allowed roles | CUSTOMER OWNER DRIVER ADMIN |
| Purpose | Notification history |

### 09-reviews-notifications-037 - Direct route navigation

**Target:** NotificationsPage (/notifications)

**Preconditions:** Prepare a valid URL and required route parameters.

**Action:** Enter the URL directly in the browser.

**Expected result:** The matching screen or configured redirect is displayed for an authorized visitor.

**Verification:** Inspect the browser URL and rendered component.

**Execution status:** Passed (2026-12-28).

**Evidence:** URL /notifications; nội dung "Chương Thông Báo Tin nhắn. 27 CHƯA ĐỌC ĐỌC TẤT CẢ 🗑 XÓA TẤT CẢ TẤT CẢ"

### 09-reviews-notifications-038 - Authorized access

**Target:** NotificationsPage (/notifications)

**Preconditions:** Prepare an account belonging to an allowed role.

**Action:** Navigate to the target screen.

**Expected result:** The route permits access without an unexpected authorization error.

**Verification:** Confirm that the displayed operations match the user permissions.

**Execution status:** Passed (2026-12-28).

**Evidence:** Vào được với CUSTOMER, OWNER, ADMIN (DRIVER không có tài khoản web)

### 09-reviews-notifications-039 - Unauthenticated access

**Target:** NotificationsPage (/notifications)

**Preconditions:** Clear the authenticated browser session.

**Action:** Navigate directly to the target route.

**Expected result:** Public routes remain accessible; protected routes require authentication.

**Verification:** Verify that private information is not exposed.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bị đưa về /login; API không token: từ chối cả 1 lời gọi

### 09-reviews-notifications-040 - Unauthorized role

**Target:** NotificationsPage (/notifications)

**Preconditions:** Prepare an account outside the allowed roles.

**Action:** Attempt to access the target route.

**Expected result:** Protected operations are restricted; public routes remain accessible.

**Verification:** Verify both frontend restrictions and backend authorization.

**Execution status:** Not applicable (2026-12-28).

**Evidence:** Mọi vai trò có tài khoản web đều được phép, không có vai trò ngoài quyền

### 09-reviews-notifications-041 - Browser refresh

**Target:** NotificationsPage (/notifications)

**Preconditions:** Open the target route successfully.

**Action:** Refresh the browser.

**Expected result:** The route is restored or redirected according to the current session.

**Verification:** Inspect application state and browser console.

**Execution status:** Passed (2026-12-28).

**Evidence:** Sau khi tải lại: /notifications, nội dung giữ nguyên

### 09-reviews-notifications-042 - Slow network

**Target:** NotificationsPage (/notifications)

**Preconditions:** Enable browser network throttling.

**Action:** Open the screen and perform a relevant operation.

**Expected result:** Network-dependent operations provide appropriate feedback without freezing the interface.

**Verification:** Observe loading behavior and repeated requests.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đang tải hiện "Chương Thông Báo Tin nhắn. TẤT CẢ ĐƠN DUYỆT Đ"; tải xong hiện "Chương Thông Báo Tin nhắn. 27 CHƯA ĐỌC ĐỌC TẤ"

### 09-reviews-notifications-043 - Network failure

**Target:** NotificationsPage (/notifications)

**Preconditions:** Simulate a failed network request.

**Action:** Trigger an operation that depends on the backend.

**Expected result:** The application communicates the failure without displaying false success.

**Verification:** Inspect request status and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Báo: "Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang."

### 09-reviews-notifications-044 - Responsive layout

**Target:** NotificationsPage (/notifications)

**Preconditions:** Open browser responsive design tools.

**Action:** Inspect desktop, tablet and mobile viewport widths.

**Expected result:** Important content and relevant controls remain accessible.

**Verification:** Inspect horizontal overflow, dialogs and navigation.

**Execution status:** Passed (2026-12-28).

**Evidence:** Không tràn ngang ở 1280, 768, 375px

### 09-reviews-notifications-045 - Keyboard navigation

**Target:** NotificationsPage (/notifications)

**Preconditions:** Open the target screen using a desktop browser.

**Action:** Navigate interactive elements using the keyboard.

**Expected result:** Relevant controls can receive focus and operate where applicable.

**Verification:** Inspect focus order and visible focus indicators.

**Execution status:** Passed (2026-12-28).

**Evidence:** Tab tới được 48 điều khiển

### 09-reviews-notifications-046 - Invalid input or identifier

**Target:** NotificationsPage (/notifications)

**Preconditions:** Prepare invalid input or an invalid route identifier where applicable.

**Action:** Submit the input or navigate using the invalid identifier.

**Expected result:** Invalid operations are rejected without unintended state changes.

**Verification:** Inspect validation messages and backend responses.

**Execution status:** Passed (2026-12-28).

**Evidence:** Đọc thông báo không có thật trả 404; xóa thông báo của người khác trả 403, bản ghi còn nguyên

### 09-reviews-notifications-047 - Repeated interaction

**Target:** NotificationsPage (/notifications)

**Preconditions:** Prepare an available interactive operation.

**Action:** Repeat the interaction rapidly.

**Expected result:** State-changing operations do not produce unintended duplicate effects.

**Verification:** Inspect requests, records and displayed feedback.

**Execution status:** Passed (2026-12-28).

**Evidence:** Bấm đúp "Đọc tất cả": 2 lời gọi, còn 0 thông báo chưa đọc

### 09-reviews-notifications-048 - State consistency

**Target:** NotificationsPage (/notifications)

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
