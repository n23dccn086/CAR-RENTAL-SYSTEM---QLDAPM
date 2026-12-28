import { Routes, Route, Navigate } from "react-router-dom";
import Cursor from "./components/Cursor";
import Header from "./components/Header";
import Footer from "./components/Footer";
import Ticker from "./components/Ticker";
import Concierge from "./components/Concierge";
import CarDecor from "./components/CarDecor";
import NetworkBanner from "./components/NetworkBanner";
import ProtectedRoute from "./components/ProtectedRoute";

import HomePage from "./pages/HomePage";
import LoginPage from "./pages/LoginPage";
import RegisterPage from "./pages/RegisterPage";
import SearchPage from "./pages/SearchPage";
import CarDetailPage from "./pages/CarDetailPage";
import BookingPage from "./pages/BookingPage";
import PaymentPage from "./pages/PaymentPage";
import MyBookingsPage from "./pages/MyBookingsPage";
import OwnerDashboard from "./pages/OwnerDashboard";
import AdminDashboard from "./pages/AdminDashboard";
import ProfilePage from "./pages/ProfilePage";
import CreateCarPage from "./pages/CreateCarPage";
import AdminUsersPage from "./pages/AdminUsersPage";
import AdminRefundsPage from "./pages/AdminRefundsPage";
import DriverAssignmentPage from "./pages/DriverAssignmentPage";
import OwnerBookingsPage from "./pages/OwnerBookingsPage";
import OwnerDriversPage from "./pages/OwnerDriversPage";
import NotificationsPage from "./pages/NotificationsPage";
import ReviewPage from "./pages/ReviewPage";
import OwnerReviewsPage from "./pages/OwnerReviewsPage";
import AdminApprovalsPage from "./pages/AdminApprovalsPage";
import AdminReviewsPage from "./pages/AdminReviewsPage";
import VerificationPage from "./pages/VerificationPage";
import HandoverPage from "./pages/HandoverPage";
import OwnerWithdrawalsPage from "./pages/OwnerWithdrawalsPage";
import AdminWithdrawalsPage from "./pages/AdminWithdrawalsPage";
import AdminConfigPage from "./pages/AdminConfigPage"; // ★ MỚI: UC-AD03
import BookingDetailPage from "./pages/BookingDetailPage";
import PaymentFinalPage from "./pages/PaymentFinalPage";
import PaymentResultPage from "./pages/PaymentResultPage";
import OwnerRegisterPage from "./pages/OwnerRegisterPage";
import AdminOwnerRequestsPage from "./pages/AdminOwnerRequestsPage";
import OwnerCarsPage from "./pages/OwnerCarsPage";
import CarEditPage from "./pages/CarEditPage";
import AdminDriversPage from "./pages/AdminDriversPage";
import ForgotPasswordPage from "./pages/ForgotPasswordPage";
import ResetPasswordPage from "./pages/ResetPasswordPage";

function App() {
  return (
    <>
      <Cursor />
      <NetworkBanner />
      <CarDecor />
      <Ticker />
      <Header />
      <main style={{ minHeight: "60vh" }}>
        <Routes>
          {/* ===== PUBLIC ===== */}
          <Route path="/" element={<HomePage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/search" element={<SearchPage />} />
          <Route path="/cars" element={<SearchPage />} />
          <Route path="/cars/:id" element={<CarDetailPage />} />

          {/* ===== DRIVER MAGIC LINK — PUBLIC ===== */}
          <Route
            path="/driver/assignment/:id"
            element={<DriverAssignmentPage />}
          />

          {/* ===== CẦN ĐĂNG NHẬP ===== */}
          <Route
            path="/profile"
            element={
              <ProtectedRoute
                allowedRoles={["CUSTOMER", "OWNER", "DRIVER", "ADMIN"]}
              >
                <ProfilePage />
              </ProtectedRoute>
            }
          />

          {/* ===== XÁC THỰC TÀI KHOẢN (UC-C03) ===== */}
          <Route
            path="/verification"
            element={
              <ProtectedRoute allowedRoles={["CUSTOMER", "OWNER", "DRIVER"]}>
                <VerificationPage />
              </ProtectedRoute>
            }
          />

          {/* Các trang của khách thuê mở cho cả OWNER: khách đã lên chủ xe vẫn phải xử lý được đơn mình đang thuê */}
          <Route
            path="/my-bookings"
            element={
              <ProtectedRoute allowedRoles={["CUSTOMER", "OWNER", "ADMIN"]}>
                <MyBookingsPage />
              </ProtectedRoute>
            }
          />

          <Route path="/forgot-password" element={<ForgotPasswordPage />} />
          <Route path="/reset-password" element={<ResetPasswordPage />} />

          {/* ===== CUSTOMER ĐĂNG KÝ CHỦ XE ===== */}
          <Route
            path="/owner-register"
            element={
              <ProtectedRoute allowedRoles={["CUSTOMER"]}>
                <OwnerRegisterPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/notifications"
            element={
              <ProtectedRoute
                allowedRoles={["CUSTOMER", "OWNER", "DRIVER", "ADMIN"]}
              >
                <NotificationsPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/disputes"
            element={<Navigate to="/my-bookings" replace />}
          />

          <Route
            path="/handover/:id"
            element={
              <ProtectedRoute allowedRoles={["CUSTOMER", "OWNER", "ADMIN"]}>
                <HandoverPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/booking/:carId"
            element={
              <ProtectedRoute allowedRoles={["CUSTOMER", "ADMIN"]}>
                <BookingPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/payment/result"
            element={
              <ProtectedRoute allowedRoles={["CUSTOMER", "OWNER", "ADMIN"]}>
                <PaymentResultPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/payment/:bookingId"
            element={
              <ProtectedRoute allowedRoles={["CUSTOMER", "OWNER", "ADMIN"]}>
                <PaymentPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/review/:bookingId"
            element={
              <ProtectedRoute allowedRoles={["CUSTOMER", "OWNER", "ADMIN"]}>
                <ReviewPage />
              </ProtectedRoute>
            }
          />

          {/* Mở đánh giá theo reviewId (link từ thông báo "Chủ xe đã phản hồi đánh giá") */}
          <Route
            path="/my-reviews/:reviewId"
            element={
              <ProtectedRoute allowedRoles={["CUSTOMER", "OWNER", "ADMIN"]}>
                <ReviewPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/bookings/:id"
            element={
              <ProtectedRoute allowedRoles={["CUSTOMER", "OWNER", "ADMIN"]}>
                <BookingDetailPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/payment-final/:bookingId"
            element={
              <ProtectedRoute allowedRoles={["CUSTOMER", "OWNER", "ADMIN"]}>
                <PaymentFinalPage />
              </ProtectedRoute>
            }
          />

          {/* ===== OWNER ===== */}
          <Route
            path="/cars/create"
            element={
              <ProtectedRoute allowedRoles={["OWNER", "ADMIN"]}>
                <CreateCarPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/cars/edit/:id"
            element={
              <ProtectedRoute allowedRoles={["OWNER", "ADMIN"]}>
                <CarEditPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/owner/dashboard"
            element={
              <ProtectedRoute allowedRoles={["OWNER"]}>
                <OwnerDashboard />
              </ProtectedRoute>
            }
          />

          <Route
            path="/owner/bookings"
            element={
              <ProtectedRoute allowedRoles={["OWNER", "ADMIN"]}>
                <OwnerBookingsPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/owner/drivers"
            element={
              <ProtectedRoute allowedRoles={["OWNER", "ADMIN"]}>
                <OwnerDriversPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/owner/reviews"
            element={
              <ProtectedRoute allowedRoles={["OWNER", "ADMIN"]}>
                <OwnerReviewsPage />
              </ProtectedRoute>
            }
          />

          {/* ★ Owner Withdrawals (UC-O08) */}
          <Route
            path="/owner/withdrawals"
            element={
              <ProtectedRoute allowedRoles={["OWNER"]}>
                <OwnerWithdrawalsPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/owner/cars"
            element={
              <ProtectedRoute allowedRoles={["OWNER", "ADMIN"]}>
                <OwnerCarsPage />
              </ProtectedRoute>
            }
          />

          {/* ===== ADMIN ===== */}
          <Route
            path="/admin/dashboard"
            element={
              <ProtectedRoute allowedRoles={["ADMIN"]}>
                <AdminDashboard />
              </ProtectedRoute>
            }
          />

          <Route
            path="/admin/users"
            element={
              <ProtectedRoute allowedRoles={["ADMIN"]}>
                <AdminUsersPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/admin/refunds"
            element={
              <ProtectedRoute allowedRoles={["ADMIN"]}>
                <AdminRefundsPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/admin/approvals"
            element={
              <ProtectedRoute allowedRoles={["ADMIN"]}>
                <AdminApprovalsPage />
              </ProtectedRoute>
            }
          />

          {/* ★ MỚI: Duyệt tài xế */}
          <Route
            path="/admin/drivers"
            element={
              <ProtectedRoute allowedRoles={["ADMIN"]}>
                <AdminDriversPage />
              </ProtectedRoute>
            }
          />

          {/* ★ Admin Reviews */}
          <Route
            path="/admin/reviews"
            element={
              <ProtectedRoute allowedRoles={["ADMIN"]}>
                <AdminReviewsPage />
              </ProtectedRoute>
            }
          />

          <Route
            path="/admin/disputes"
            element={<Navigate to="/admin/dashboard" replace />}
          />

          {/* ★ Admin Withdrawals (UC-AD05) */}
          <Route
            path="/admin/withdrawals"
            element={
              <ProtectedRoute allowedRoles={["ADMIN"]}>
                <AdminWithdrawalsPage />
              </ProtectedRoute>
            }
          />

          {/* ★ MỚI: Admin Config (UC-AD03) */}
          <Route
            path="/admin/config"
            element={
              <ProtectedRoute allowedRoles={["ADMIN"]}>
                <AdminConfigPage />
              </ProtectedRoute>
            }
          />

          {/* ★ MỚI: Admin duyệt chủ xe */}
          <Route
            path="/admin/owner-requests"
            element={
              <ProtectedRoute allowedRoles={["ADMIN"]}>
                <AdminOwnerRequestsPage />
              </ProtectedRoute>
            }
          />

          {/* ===== 404 ===== */}
          <Route
            path="*"
            element={
              <div style={{ textAlign: "center", padding: "120px 48px" }}>
                <h1
                  style={{
                    fontFamily: "var(--serif)",
                    fontSize: "96px",
                    fontWeight: 900,
                    color: "var(--do)",
                  }}
                >
                  404
                </h1>
                <p
                  style={{
                    fontFamily: "var(--serif-2)",
                    fontStyle: "italic",
                    fontSize: "24px",
                    color: "var(--muc-mo)",
                  }}
                >
                  Trang này không tồn tại.
                </p>
              </div>
            }
          />
        </Routes>
      </main>
      <Footer />
      <Concierge />
    </>
  );
}

export default App;
