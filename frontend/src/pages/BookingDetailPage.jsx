import { useState, useEffect, useCallback } from "react";
import { useParams, Link, useNavigate } from "react-router-dom";
import { getBookingById } from "../services/bookingService";
import { activeHandovers } from "../services/handoverService";
import api from "../services/api";
import { useAuth } from "../hooks/useAuth";
import { useDialog } from "../context/dialogCore";
import IncidentPanel from "../components/IncidentPanel";
import { canCancelBooking, isNoDriverBooking } from "../utils/constants";

export default function BookingDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();
  const { prompt, confirm, alert: dialogAlert } = useDialog();
  const [booking, setBooking] = useState(null);
  const [handovers, setHandovers] = useState([]);
  const [loading, setLoading] = useState(true);

  const loadBookingDetails = useCallback(() => {
    Promise.all([
      getBookingById(id),
      api.get(`/handovers/booking/${id}`).catch(() => ({ data: { data: [] } })),
    ])
      .then(([bookingRes, handoverRes]) => {
        setBooking(bookingRes.data);
        setHandovers(handoverRes.data.data || []);
      })
      .catch(console.error)
      .finally(() => setLoading(false));
  }, [id]);

  useEffect(() => {
    loadBookingDetails();
  }, [loadBookingDetails]);

  const handleCancelBooking = async () => {
    if (!booking) return;
    const isNoDriver = isNoDriverBooking(booking);
    // Mức hoàn do server tính theo cấu hình của Admin, trang này chỉ hiển thị
    let quote;
    try {
      quote = (await api.get(`/bookings/${booking.id}/refund-quote`)).data.data;
    } catch (err) {
      dialogAlert({
        title: "Không tính được tiền hoàn cọc",
        message: err.response?.data?.message || err.message,
        variant: "danger",
      });
      return;
    }
    const deposit = quote.deposit;
    const fullRefund = isNoDriver && quote.depositPaid && deposit > 0;

    let title = `Hủy đơn #${booking.id}`;
    let subtitle = "Xác nhận hủy chuyến";
    let message = `Bạn có chắc chắn muốn hủy đơn hàng #${booking.id}?\n\n• Quy chế áp dụng: ${quote.policy}\n• Dự kiến hoàn: ${quote.percent}% (${formatPrice(quote.amount)}đ)\n• Phần cọc không được hoàn: ${formatPrice(deposit - quote.amount)}đ`;
    let details = null;
    if (fullRefund) {
      subtitle = "Không có tài xế nhận chuyến · Hoàn 100% cọc";
      message =
        `⚠️ Tất cả tài xế của chủ xe đều bận hoặc không thể nhận chuyến.\n\n` +
        `• Đơn hàng #${booking.id} sẽ được hủy ngay lập tức.\n` +
        `• Bạn sẽ được HOÀN 100% TIỀN CỌC (${formatPrice(deposit)}đ).`;
      details =
        "📌 Lưu ý: Yêu cầu hoàn cọc sẽ được gửi tới Ban Quản Trị để duyệt. " +
        "Bạn có thể theo dõi trạng thái hoàn tiền ngay trên trang chi tiết đơn này. " +
        "Sau khi hủy, đơn không thể khôi phục — nếu vẫn muốn thuê, vui lòng đặt lại xe khác trong Bộ sưu tập.";
    } else if (!quote.depositPaid) {
      message = `Đơn #${booking.id} chưa thanh toán cọc. Đơn sẽ được hủy trực tiếp và không phát sinh phí.`;
    }

    const ok = await confirm({
      title,
      subtitle,
      message,
      details,
      confirmText: fullRefund ? "Hủy đơn & hoàn 100% cọc" : "Xác nhận hủy",
      cancelText: "Quay lại",
      variant: "danger",
    });
    if (!ok) return;

    try {
      setLoading(true);
      const reason = isNoDriver ? "Không có tài xế nhận chuyến" : "Khách hủy đơn";
      const cancelled = await api.put(`/bookings/${booking.id}/cancel?reason=${encodeURIComponent(reason)}`);
      const refunded = cancelled.data.data?.refund_amount || 0;
      const res = await api.get(`/bookings/${booking.id}`);
      setBooking(res.data.data || res.data);
      dialogAlert({
        title: "Đã hủy đơn thành công",
        subtitle: `Đơn #${booking.id}`,
        message: fullRefund
          ? `Đơn #${booking.id} đã được hủy.\n\nYêu cầu hoàn 100% cọc (${formatPrice(deposit)}đ) đã được gửi tới Admin. Bạn sẽ nhận được thông báo khi tiền cọc được hoàn.`
          : refunded > 0
            ? `Đơn #${booking.id} đã được hủy. Yêu cầu hoàn cọc ${formatPrice(refunded)}đ đã gửi tới Admin.`
            : `Đơn #${booking.id} đã được hủy.${quote.depositPaid ? " Theo chính sách, đơn này không được hoàn cọc." : ""}`,
        variant: "success",
      });
    } catch (err) {
      dialogAlert({
        title: "Hủy đơn thất bại",
        message: err.response?.data?.message || err.message,
        variant: "danger",
      });
    } finally {
      setLoading(false);
    }
  };

  const handleReRequestRefund = async () => {
    if (!booking) return;
    const reason = await prompt({
      title: `Yêu cầu hoàn cọc lại · Đơn #${booking.id}`,
      subtitle: "Gửi khiếu nại / giải trình tới Ban Quản Trị",
      message: `Đơn hàng #${booking.id} đã bị Admin từ chối hoàn cọc.\n` +
        (booking.refund_reason ? `• Lý do từ chối: "${booking.refund_reason}"\n\n` : "\n") +
        `Vui lòng nhập lý do giải trình để Admin xem xét lại việc hoàn cọc:`,
      inputLabel: "Lý do / Giải trình khiếu nại",
      placeholder: "VD: Tôi đã liên hệ và thống nhất với chủ xe, kính mong xem xét hoàn cọc...",
      defaultValue: "",
      required: true,
      confirmText: "Gửi yêu cầu",
      variant: "warning",
    });
    if (reason === null) return;

    try {
      await api.post(`/bookings/${booking.id}/re-request-refund`, {
        reason: reason.trim(),
      });
      loadBookingDetails();
    } catch (err) {
      dialogAlert({
        title: "Gửi yêu cầu thất bại",
        message: err.response?.data?.message || err.message,
        variant: "danger",
      });
    }
  };

  const handleMarkCashReceived = async () => {
    const ok = await confirm({
      title: `Ghi nhận đã thu tiền mặt · Đơn #${booking.id}`,
      subtitle: "Đối soát thủ công",
      message:
        `Xác nhận khách đã trả ${formatPrice(booking.remainingAmount)}đ còn lại bằng tiền mặt?\n\n` +
        `Đơn sẽ chuyển sang Hoàn tất và không thể hoàn tác.`,
      confirmText: "Đã thu tiền",
      cancelText: "Quay lại",
      variant: "danger",
    });
    if (!ok) return;

    setLoading(true);
    try {
      await api.put(`/bookings/${booking.id}/paid`);
      dialogAlert({
        title: "Đã ghi nhận thanh toán",
        message: `Đơn #${booking.id} đã hoàn tất.`,
        variant: "success",
      });
    } catch (err) {
      dialogAlert({
        title: "Ghi nhận thất bại",
        message: err.response?.data?.message || err.message,
        variant: "danger",
      });
    } finally {
      // Tải lại cả khi lỗi: khách có thể vừa tự thanh toán xong
      loadBookingDetails();
    }
  };

  const handleForceReturn = async () => {
    const note = await prompt({
      title: `Xác nhận đã trả xe · Đơn #${booking.id}`,
      subtitle: "Đóng chuyến không cần biên bản",
      message:
        "Chỉ dùng khi một bên không chịu ký biên bản trả xe. Đơn chuyển sang Đã trả xe, không cộng phí trễ hay phí phát sinh.\n\n" +
        "Nếu còn biên bản trả xe chưa ký, hãy hủy biên bản đó trước.",
      inputLabel: "Lý do *",
      required: true,
      confirmText: "Đã trả xe",
      variant: "danger",
    });
    if (!note) return;

    try {
      await api.put(`/bookings/${booking.id}/status`, { status: "RETURNED", note });
    } catch (err) {
      dialogAlert({
        title: "Chưa đóng được chuyến",
        message: err.response?.data?.message || err.message,
        variant: "danger",
      });
    }
    loadBookingDetails();
  };

  const formatPrice = (p) => new Intl.NumberFormat("vi-VN").format(p || 0);
  const formatDate = (d) =>
    d
      ? new Date(d).toLocaleString("vi-VN", {
          day: "2-digit",
          month: "2-digit",
          year: "numeric",
          hour: "2-digit",
          minute: "2-digit",
        })
      : "—";

  const statusMap = {
    PENDING: { label: "Chờ thanh toán", color: "var(--do)" },
    PAID: { label: "Đã cọc", color: "var(--dong)" },
    APPROVED: { label: "Đã duyệt", color: "var(--xanh-reu)" },
    RENTED: { label: "Đang thuê", color: "var(--xanh-ngoc)" },
    RETURNED: { label: "Đã trả xe", color: "var(--tim)" },
    COMPLETED: { label: "Hoàn tất", color: "var(--muc-mo)" },
    CANCELLED: { label: "Đã hủy", color: "var(--do)" },
  };

  if (loading) {
    return (
      <div
        style={{
          padding: "120px",
          textAlign: "center",
          fontFamily: "var(--serif-2)",
          fontStyle: "italic",
        }}
      >
        Đang tải...
      </div>
    );
  }

  if (!booking) {
    return (
      <div style={{ padding: "120px", textAlign: "center" }}>
        <h1
          style={{
            fontFamily: "var(--serif)",
            fontSize: "96px",
            color: "var(--do)",
          }}
        >
          404
        </h1>
        <p style={{ fontFamily: "var(--serif-2)", fontStyle: "italic" }}>
          Không tìm thấy đơn.
        </p>
        <Link to="/my-bookings" style={{ color: "var(--do)" }}>
          ← Về chuyến đi
        </Link>
      </div>
    );
  }

  const validHandovers = activeHandovers(handovers);
  const pickupHandover = validHandovers.find((h) => h.handoverType === "PICKUP");
  const returnHandover = validHandovers.find((h) => h.handoverType === "RETURN");

  const isCancelled = booking.status === "CANCELLED";
  const isNoDriver = isNoDriverBooking(booking);

  const needsSignPickup =
    !isCancelled &&
    !isNoDriver &&
    pickupHandover &&
    pickupHandover.status === "PENDING" &&
    !pickupHandover.customerSignature;

  const needsSignReturn =
    !isCancelled &&
    !isNoDriver &&
    returnHandover &&
    returnHandover.status === "PENDING" &&
    !returnHandover.customerSignature;

  // Xét theo đơn chứ không theo vai trò tài khoản: khách đã lên chủ xe vẫn là khách của đơn mình thuê
  const isMe = (userId) => userId != null && String(user?.id) === String(userId);
  const isAdmin = user?.role === 'ADMIN';
  const isOwner = isMe(booking.ownerId);
  const isCustomer = isMe(booking.customerId) && !isOwner && !isAdmin;

  const canCancelStatus = canCancelBooking(booking);
  // Cùng điều kiện backend dùng để hoàn 100% cọc → banner không hứa hoàn 100% sai
  const showNoDriverBanner = canCancelStatus && isNoDriver;

  const canPayDeposit = isCustomer && booking.status === "PENDING";

  const canPayFinal =
    isCustomer &&
    booking.status === "RETURNED" &&
    (booking.remainingAmount > 0 || booking.totalExtraFees > 0);

  const canMarkCashReceived =
    isAdmin && booking.status === "RETURNED" && booking.remainingAmount > 0;

  return (
    <div style={{ maxWidth: "900px", margin: "0 auto", padding: "60px 48px" }}>
      <button
        type="button"
        onClick={() => {
          if (window.history.length > 1) {
            navigate(-1);
          } else {
            navigate(isAdmin ? '/admin/dashboard' : isOwner ? '/owner/bookings' : '/my-bookings');
          }
        }}
        style={{
          background: 'none',
          border: 'none',
          padding: 0,
          fontFamily: "var(--mono)",
          fontSize: "11px",
          letterSpacing: "2px",
          textTransform: "uppercase",
          color: "var(--muc-mo)",
          display: "inline-flex",
          alignItems: "center",
          gap: "6px",
          cursor: "pointer",
          marginBottom: "24px",
        }}
      >
        ← {isAdmin ? 'Quay lại' : isOwner ? 'Về đơn của tôi' : 'Về chuyến đi'}
      </button>

      <div className="chapter-num" style={{ marginBottom: "24px" }}>
        Chương Chuyến Đi — Chi Tiết
      </div>

      <div
        style={{
          display: "flex",
          justifyContent: "space-between",
          alignItems: "flex-start",
          marginBottom: "40px",
          flexWrap: "wrap",
          gap: "16px",
        }}
      >
        <div>
          <h1
            style={{
              fontFamily: "var(--serif)",
              fontSize: "clamp(36px, 5vw, 56px)",
              fontWeight: 900,
              letterSpacing: "-2px",
              margin: 0,
            }}
          >
            Đơn{" "}
            <em style={{ fontStyle: "italic", color: "var(--do)" }}>
              #{booking.id}.
            </em>
          </h1>
          <p
            style={{
              fontFamily: "var(--serif-2)",
              fontStyle: "italic",
              fontSize: "16px",
              color: "var(--muc-mo)",
              marginTop: "8px",
            }}
          >
            {booking.carName} {booking.carPlate && `— ${booking.carPlate}`}
          </p>
        </div>
        <div
          style={{
            padding: "10px 20px",
            border: `2px solid ${statusMap[booking.status]?.color}`,
            color: statusMap[booking.status]?.color,
            fontFamily: "var(--mono)",
            fontSize: "12px",
            letterSpacing: "2px",
            textTransform: "uppercase",
            whiteSpace: "nowrap",
          }}
        >
          {statusMap[booking.status]?.label || booking.status}
        </div>
      </div>

      {/* ★ Banner thông báo đơn đã hủy + Trạng thái hoàn cọc */}
      {isCancelled && (
        <div
          style={{
            background: "rgba(139,44,44,0.08)",
            border: "2px solid var(--do)",
            padding: "24px",
            marginBottom: "32px",
          }}
        >
          <div
            style={{
              fontFamily: "var(--serif)",
              fontSize: "20px",
              fontWeight: 700,
              color: "var(--do)",
              marginBottom: "8px",
            }}
          >
            🚫 Đơn hàng này đã bị hủy
          </div>
          <div
            style={{
              fontFamily: "var(--serif-2)",
              fontSize: "15px",
              color: "var(--muc)",
              marginBottom: "16px",
              lineHeight: 1.6,
            }}
          >
            Đơn hàng đã kết thúc vào lúc {formatDate(booking.cancelledAt)}.
            {booking.cancelReason && (
              <span> Lý do hủy: <strong>{booking.cancelReason}</strong>.</span>
            )}
          </div>

          {/* Refund Status Section */}
          {booking.refund_status === "SUCCESS" && (
            <div
              style={{
                padding: "12px 16px",
                background: "rgba(40, 116, 68, 0.12)",
                borderLeft: "4px solid #287444",
                fontFamily: "var(--serif-2)",
                fontSize: "14px",
                color: "#287444",
              }}
            >
              ✅ <strong>Đã hoàn tiền cọc thành công:</strong> Số tiền {formatPrice(booking.refund_amount)}đ đã được hoàn lại theo chính sách sàn.
            </div>
          )}

          {booking.refund_status === "PENDING" && (
            <div
              style={{
                padding: "12px 16px",
                background: "rgba(201,169,97,0.15)",
                borderLeft: "4px solid var(--dong)",
                fontFamily: "var(--serif-2)",
                fontSize: "14px",
                color: "var(--muc)",
              }}
            >
              ⏳ <strong>Đang chờ Admin duyệt hoàn tiền:</strong> Yêu cầu hoàn cọc {formatPrice(booking.refund_amount)}đ đang được ban quản trị xét duyệt.
            </div>
          )}

          {booking.refund_status === "CANCELLED" && (
            <div
              style={{
                padding: "14px 18px",
                background: "rgba(139,44,44,0.12)",
                borderLeft: "4px solid var(--do)",
                fontFamily: "var(--serif-2)",
                fontSize: "14px",
                color: "var(--do)",
                lineHeight: 1.6,
              }}
            >
              <div style={{ fontWeight: 700, marginBottom: "4px" }}>
                ❌ Yêu cầu hoàn cọc đã bị Admin từ chối
              </div>
              <div style={{ color: "var(--muc)", marginBottom: "10px" }}>
                Lý do từ chối: <em>{booking.refund_reason || "Không đủ điều kiện hoàn cọc theo quy chế."}</em>
              </div>
              <button
                type="button"
                onClick={handleReRequestRefund}
                style={{
                  padding: "8px 16px",
                  background: "var(--do)",
                  color: "var(--kem)",
                  border: "none",
                  fontFamily: "var(--mono)",
                  fontSize: "11px",
                  letterSpacing: "1px",
                  textTransform: "uppercase",
                  cursor: "pointer",
                  fontWeight: "bold",
                  borderRadius: "4px",
                  display: "inline-flex",
                  alignItems: "center",
                  gap: "6px",
                }}
              >
                🔄 Yêu cầu hoàn cọc lại
              </button>
            </div>
          )}
        </div>
      )}

      {/* ★ Banner thông báo trạng thái ĐÃ CỌC — Chờ chủ xe duyệt trong 4 tiếng */}
      {booking.status === "PAID" && (
        <div
          style={{
            background: "rgba(184, 134, 11, 0.08)",
            border: "2px solid var(--dong)",
            borderLeft: "6px solid var(--dong)",
            padding: "20px 24px",
            marginBottom: "32px",
          }}
        >
          <div
            style={{
              fontFamily: "var(--serif)",
              fontSize: "18px",
              fontWeight: 700,
              color: "var(--dong)",
              marginBottom: "8px",
              display: "flex",
              alignItems: "center",
              gap: "8px",
            }}
          >
            ⏱️ Đã thanh toán cọc — Chờ chủ xe xác nhận (Thời hạn: 4 tiếng)
          </div>
          <div
            style={{
              fontFamily: "var(--serif-2)",
              fontSize: "15px",
              color: "var(--muc)",
              lineHeight: 1.6,
            }}
          >
            {isOwner ? (
              <>
                Khách hàng đã thanh toán tiền cọc <strong>{formatPrice(booking.depositAmount)}đ</strong>.
                Vui lòng xác nhận duyệt đơn trong vòng <strong>4 tiếng</strong> kể từ lúc khách cọc.
                Nếu quá 4 tiếng không duyệt, hệ thống sẽ tự động hủy đơn và hoàn 100% tiền cọc lại cho khách hàng.
              </>
            ) : (
              <>
                Bạn đã thanh toán cọc thành công số tiền <strong>{formatPrice(booking.depositAmount)}đ</strong>.
                Chủ xe có tối đa <strong>4 tiếng</strong> để duyệt đơn.
                Nếu quá 4 tiếng chủ xe không duyệt, hệ thống sẽ tự động hủy đơn và tạo yêu cầu hoàn 100% tiền cọc cho bạn.
              </>
            )}
          </div>
        </div>
      )}

      {/* ★ Banner khi tất cả tài xế đều bận hoặc không thể nhận chuyến (chỉ khi đơn còn hủy được) */}
      {showNoDriverBanner && (
        <div
          style={{
            background: "rgba(139,44,44,0.08)",
            border: "2px solid var(--do)",
            padding: "24px",
            marginBottom: "32px",
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            gap: "20px",
            flexWrap: "wrap",
          }}
        >
          <div style={{ flex: 1, minWidth: "240px" }}>
            <div
              style={{
                fontFamily: "var(--serif)",
                fontSize: "20px",
                fontWeight: 700,
                color: "var(--do)",
                marginBottom: "6px",
              }}
            >
              ⚠️ Tất cả tài xế của chủ xe đều đã bận hoặc không nhận chuyến
            </div>
            <div
              style={{
                fontFamily: "var(--serif-2)",
                fontSize: "15px",
                color: "var(--muc)",
                lineHeight: 1.6,
              }}
            >
              {isCustomer ? (
                <>
                  Hệ thống đã tự động tìm kiếm tài xế nhưng toàn bộ tài xế của chủ xe đều đang bận lịch hoặc từ chối đơn.
                  Quý khách có thể <strong>hủy đơn để được hoàn 100% tiền cọc</strong>
                  {booking.status !== "PENDING" && booking.depositAmount > 0 && <> ({formatPrice(booking.depositAmount)}đ)</>}.
                </>
              ) : (
                <>
                  Hiện chưa có tài xế nào nhận chuyến cho đơn này. Khách hàng có thể hủy đơn và sẽ được
                  <strong> hoàn 100% tiền cọc</strong>. Vui lòng sắp xếp tài xế nếu có thể để giữ đơn.
                </>
              )}
            </div>
          </div>
          {isCustomer && (
            <button
              type="button"
              onClick={handleCancelBooking}
              style={{
                padding: "14px 28px",
                background: "var(--do)",
                color: "var(--kem)",
                border: "none",
                fontFamily: "var(--mono)",
                fontSize: "11px",
                letterSpacing: "2px",
                textTransform: "uppercase",
                fontWeight: "bold",
                cursor: "pointer",
                whiteSpace: "nowrap",
              }}
            >
              🛑 Hủy đơn & hoàn 100% cọc
            </button>
          )}
        </div>
      )}

      {/* ★ Banner nhắc ký biên bản giao xe */}
      {needsSignPickup && (
        <div
          style={{
            background: "rgba(139,44,44,0.08)",
            border: "2px solid var(--do)",
            padding: "24px",
            marginBottom: "32px",
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            gap: "20px",
            flexWrap: "wrap",
          }}
        >
          <div>
            <div
              style={{
                fontFamily: "var(--serif)",
                fontSize: "20px",
                fontWeight: 700,
                color: "var(--do)",
                marginBottom: "6px",
              }}
            >
              ✍️ Chủ xe đã lập biên bản giao xe
            </div>
            <div
              style={{
                fontFamily: "var(--serif-2)",
                fontSize: "15px",
                color: "var(--muc)",
              }}
            >
              Vui lòng kiểm tra thông tin xe, số km, mức xăng và ký xác nhận để hoàn tất thủ tục nhận xe.
            </div>
          </div>
          <Link
            to={`/handover/${pickupHandover.id}`}
            style={{
              padding: "14px 28px",
              background: "var(--do)",
              color: "var(--kem)",
              textDecoration: "none",
              fontFamily: "var(--mono)",
              fontSize: "11px",
              letterSpacing: "2px",
              textTransform: "uppercase",
              fontWeight: "bold",
              whiteSpace: "nowrap",
            }}
          >
            Ký biên bản giao xe →
          </Link>
        </div>
      )}

      {/* ★ Banner nhắc ký biên bản trả xe */}
      {needsSignReturn && (
        <div
          style={{
            background: "rgba(201,169,97,0.15)",
            border: "2px solid var(--dong)",
            padding: "24px",
            marginBottom: "32px",
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            gap: "20px",
            flexWrap: "wrap",
          }}
        >
          <div>
            <div
              style={{
                fontFamily: "var(--serif)",
                fontSize: "20px",
                fontWeight: 700,
                color: "var(--muc)",
                marginBottom: "6px",
              }}
            >
              ✍️ Chủ xe đã lập biên bản trả xe
            </div>
            <div
              style={{
                fontFamily: "var(--serif-2)",
                fontSize: "15px",
                color: "var(--muc)",
              }}
            >
              Vui lòng kiểm tra số km thực tế, tình trạng xe và ký xác nhận hoàn thành trả xe.
            </div>
          </div>
          <Link
            to={`/handover/${returnHandover.id}`}
            style={{
              padding: "14px 28px",
              background: "var(--muc)",
              color: "var(--kem)",
              textDecoration: "none",
              fontFamily: "var(--mono)",
              fontSize: "11px",
              letterSpacing: "2px",
              textTransform: "uppercase",
              fontWeight: "bold",
              whiteSpace: "nowrap",
            }}
          >
            Ký biên bản trả xe →
          </Link>
        </div>
      )}

      {/* Info */}
      <div
        style={{
          background: "var(--kem-dam)",
          border: "1px solid rgba(15,14,12,0.15)",
          padding: "32px",
          marginBottom: "32px",
        }}
      >
        <h3
          style={{
            fontFamily: "var(--serif)",
            fontSize: "20px",
            fontWeight: 700,
            marginBottom: "20px",
          }}
        >
          Thông tin đơn
        </h3>
        <div
          style={{
            display: "grid",
            gridTemplateColumns: "1fr 1fr",
            gap: "20px",
          }}
        >
          <InfoRow label="Ngày nhận xe" value={formatDate(booking.startDate)} />
          <InfoRow label="Ngày trả xe" value={formatDate(booking.endDate)} />
          <InfoRow label="Địa chỉ nhận" value={booking.pickupAddress} />
          <InfoRow
            label="Hình thức thuê"
            value={booking.rentalMode === "SELF_DRIVE" ? "Tự lái" : "Có tài xế"}
          />
          {booking.rentalMode === "WITH_DRIVER" && (
            <>
              <InfoRow
                label="Tài xế"
                value={
                  booking.driverName || booking.driver?.name
                    ? `${booking.driverName || booking.driver?.name} ${booking.driverPhone || booking.driver?.phone ? `(${booking.driverPhone || booking.driver?.phone})` : ''}`
                    : "Chưa có tài xế"
                }
              />
              {booking.status !== "CANCELLED" && <InfoRow
                label="Trạng thái tài xế"
                value={
                  booking.driver_assignment_status === "ACCEPTED"
                    ? "✅ Đã nhận chuyến"
                    : booking.driver_assignment_status === "PENDING"
                    ? "⏳ Chờ xác nhận"
                    : booking.driver_assignment_status === "NO_DRIVER_AVAILABLE"
                    ? "❌ Tất cả tài xế đều bận"
                    : booking.driver_assignment_status === "REJECTED"
                    ? "❌ Đã từ chối"
                    : booking.driver_assignment_status === "EXPIRED"
                    ? "⏰ Quá hạn phản hồi"
                    : (booking.driverName ? "Đã gán" : "Chưa gán")
                }
              />}
            </>
          )}
          <InfoRow label="Khách hàng" value={booking.customerName} />
          <InfoRow label="Chủ xe" value={booking.ownerName} />
        </div>

        {(booking.customerNote || booking.ownerNote) && (
          <div style={{ marginTop: '24px', paddingTop: '20px', borderTop: '1px solid rgba(15,14,12,0.1)' }}>
            {booking.customerNote && (
              <div style={{ marginBottom: '14px' }}>
                <div style={{ fontFamily: 'var(--mono)', fontSize: '10px', letterSpacing: '1.5px', textTransform: 'uppercase', color: 'var(--muc-mo)', marginBottom: '4px' }}>
                  Ghi chú của khách hàng:
                </div>
                <div style={{ fontFamily: 'var(--serif-2)', fontSize: '15px', color: 'var(--muc)', background: 'rgba(15,14,12,0.03)', padding: '10px 14px', borderLeft: '3px solid var(--dong)' }}>
                  "{booking.customerNote}"
                </div>
              </div>
            )}
            {booking.ownerNote && (
              <div>
                <div style={{ fontFamily: 'var(--mono)', fontSize: '10px', letterSpacing: '1.5px', textTransform: 'uppercase', color: 'var(--xanh-reu)', marginBottom: '4px' }}>
                  Ghi chú của chủ xe:
                </div>
                <div style={{ fontFamily: 'var(--serif-2)', fontSize: '15px', color: 'var(--xanh-reu)', background: 'rgba(74,93,63,0.05)', padding: '10px 14px', borderLeft: '3px solid var(--xanh-reu)', fontWeight: 600 }}>
                  "{booking.ownerNote}"
                </div>
              </div>
            )}
          </div>
        )}
      </div>

      <IncidentPanel
        listUrl={`/incidents/booking/${booking.id}`}
        reportUrl="/incidents"
        bookingId={booking.id}
        canReport={isCustomer && ["APPROVED", "RENTED"].includes(booking.status)}
        canResolve={isOwner || isAdmin}
      />

      {/* Tiền */}
      <div
        style={{
          background: "var(--kem-dam)",
          border: "1px solid rgba(15,14,12,0.15)",
          padding: "32px",
          marginBottom: "32px",
        }}
      >
        <h3
          style={{
            fontFamily: "var(--serif)",
            fontSize: "20px",
            fontWeight: 700,
            marginBottom: "20px",
          }}
        >
          Chi tiết tiền
        </h3>
        <div
          style={{
            display: "flex",
            justifyContent: "space-between",
            marginBottom: "12px",
            fontFamily: "var(--serif-2)",
            fontSize: "16px",
          }}
        >
          <span>Tổng tiền thuê</span>
          <span style={{ fontFamily: "var(--mono)" }}>
            {formatPrice(booking.totalPrice)}đ
          </span>
        </div>
        <div
          style={{
            display: "flex",
            justifyContent: "space-between",
            marginBottom: "12px",
            fontFamily: "var(--serif-2)",
            fontSize: "16px",
          }}
        >
          <span>Tiền cọc ({booking.depositPercent || 30}%)</span>
          <span style={{ fontFamily: "var(--mono)" }}>
            {formatPrice(booking.depositAmount)}đ
          </span>
        </div>
        {booking.totalExtraFees > 0 && (
          <div
            style={{
              display: "flex",
              justifyContent: "space-between",
              marginBottom: "12px",
              fontFamily: "var(--serif-2)",
              fontSize: "16px",
              color: "var(--do)",
            }}
          >
            <span>Phí phát sinh</span>
            <span style={{ fontFamily: "var(--mono)" }}>
              +{formatPrice(booking.totalExtraFees)}đ
            </span>
          </div>
        )}
        <div
          style={{
            height: "1px",
            background: "rgba(15,14,12,0.15)",
            margin: "16px 0",
          }}
        />
        <div
          style={{
            display: "flex",
            justifyContent: "space-between",
            alignItems: "flex-end",
          }}
        >
          <div>
            <span
              style={{
                fontFamily: "var(--mono)",
                fontSize: "11px",
                letterSpacing: "2px",
                textTransform: "uppercase",
                color: booking.status === "CANCELLED" ? "var(--muc-mo)" : booking.status === "PENDING" ? "var(--do)" : "inherit",
              }}
            >
              {booking.status === "PENDING"
                ? "Cần thanh toán cọc (Đợt 1)"
                : booking.status === "CANCELLED"
                ? "Còn lại phải trả"
                : booking.status === "COMPLETED"
                ? "Còn lại phải trả"
                : "Còn lại phải trả (khi trả xe)"}
            </span>
            <div
              style={{
                fontFamily: "var(--serif-2)",
                fontSize: "12px",
                color: "var(--muc-mo)",
                marginTop: "4px",
                fontStyle: "italic",
              }}
            >
              {booking.status === "CANCELLED" && (
                "Đơn đã bị hủy — Không phát sinh số tiền còn lại phải trả"
              )}
              {booking.status === "PENDING" && (
                `Chưa đóng cọc · Còn lại ${formatPrice((booking.totalPrice || 0) - (booking.depositAmount || 0))}đ thanh toán khi nhận / hoàn tất trả xe`
              )}
              {(booking.status === "PAID" || booking.status === "APPROVED" || booking.status === "RENTED") && (
                `Đã thanh toán trước ${booking.depositPercent || 30}% cọc (${formatPrice(booking.depositAmount)}đ)`
              )}
              {booking.status === "RETURNED" && (
                "Khoản tiền thuê còn lại và phụ phí phát sinh sau khi hoàn tất trả xe"
              )}
              {booking.status === "COMPLETED" && (
                "Đã hoàn tất thanh toán toàn bộ chi phí hợp đồng"
              )}
            </div>
          </div>
          <span
            style={{
              fontFamily: "var(--serif)",
              fontSize: "28px",
              fontWeight: 900,
              color: booking.status === "CANCELLED" || booking.status === "COMPLETED" ? "var(--muc-mo)" : "var(--do)",
            }}
          >
            {booking.status === "CANCELLED" || booking.status === "COMPLETED"
              ? "0đ"
              : booking.status === "PENDING"
              ? `${formatPrice(booking.depositAmount)}đ`
              : booking.status === "RETURNED"
              ? // RETURNED: phí phát sinh (trễ / vượt km / khác) đã được cộng vào totalPrice & remainingAmount khi ký biên bản trả xe → KHÔNG cộng lại
                `${formatPrice(booking.remainingAmount != null ? booking.remainingAmount : Math.max(0, (booking.totalPrice || 0) - (booking.depositAmount || 0)))}đ`
              : `${formatPrice((booking.totalPrice || 0) - (booking.depositAmount || 0) + (booking.totalExtraFees || 0))}đ`}
          </span>
        </div>
      </div>

      {/* Biên bản */}
      {(isCancelled ? handovers.length > 0 : pickupHandover || returnHandover) && (
        <div
          style={{
            background: "var(--kem-dam)",
            border: "1px solid rgba(15,14,12,0.15)",
            padding: "32px",
            marginBottom: "32px",
          }}
        >
          <h3
            style={{
              fontFamily: "var(--serif)",
              fontSize: "20px",
              fontWeight: 700,
              marginBottom: "20px",
            }}
          >
            Biên bản bàn giao
          </h3>
          {isCancelled ? (
            <div
              style={{
                padding: "16px 20px",
                background: "rgba(139,44,44,0.08)",
                border: "1px dashed var(--do)",
                color: "var(--do)",
                fontFamily: "var(--mono)",
                fontSize: "11px",
                letterSpacing: "1px",
                lineHeight: 1.6,
              }}
            >
              🚫 ĐƠN HÀNG ĐÃ HỦY — TẤT CẢ BIÊN BẢN GIAO/NHẬN XE ĐÃ BỊ VÔ HIỆU HÓA VÀ KHÔNG THỂ KÝ
            </div>
          ) : isNoDriver ? (
            <div
              style={{
                padding: "16px 20px",
                background: "rgba(139,44,44,0.08)",
                border: "1px dashed var(--do)",
                color: "var(--do)",
                fontFamily: "var(--mono)",
                fontSize: "11px",
                letterSpacing: "1px",
                lineHeight: 1.6,
                textTransform: "uppercase",
              }}
            >
              ⚠️ ĐƠN THUÊ CÓ TÀI XẾ NHƯNG CHƯA CÓ TÀI XẾ NHẬN CHUYẾN — KHÔNG THỂ BÀN GIAO HOẶC KÝ BIÊN BẢN XE
            </div>
          ) : (
            <div
              style={{
                display: "grid",
                gridTemplateColumns: "1fr 1fr",
                gap: "16px",
              }}
            >
              {pickupHandover && (
                <Link
                  to={`/handover/${pickupHandover.id}`}
                  style={{
                    padding: "16px",
                    background: "var(--kem)",
                    border: "1px solid var(--muc)",
                    textDecoration: "none",
                    color: "var(--muc)",
                    fontFamily: "var(--mono)",
                    fontSize: "11px",
                    letterSpacing: "1.5px",
                    textTransform: "uppercase",
                  }}
                >
                  📝 Biên bản giao xe ({pickupHandover.status})
                </Link>
              )}
              {returnHandover && (
                <Link
                  to={`/handover/${returnHandover.id}`}
                  style={{
                    padding: "16px",
                    background: "var(--kem)",
                    border: "1px solid var(--muc)",
                    textDecoration: "none",
                    color: "var(--muc)",
                    fontFamily: "var(--mono)",
                    fontSize: "11px",
                    letterSpacing: "1.5px",
                    textTransform: "uppercase",
                  }}
                >
                  📝 Biên bản nhận xe ({returnHandover.status})
                </Link>
              )}
            </div>
          )}
        </div>
      )}

      {/* Actions */}
      <div style={{ display: "flex", gap: "12px", flexWrap: "wrap" }}>
        {/* ★ Nút Ký biên bản giao xe */}
        {needsSignPickup && (
          <Link
            to={`/handover/${pickupHandover.id}`}
            style={{
              padding: "16px 32px",
              background: "var(--do)",
              color: "var(--kem)",
              textDecoration: "none",
              fontFamily: "var(--mono)",
              fontSize: "12px",
              letterSpacing: "2px",
              textTransform: "uppercase",
              fontWeight: "bold",
            }}
          >
            ✍️ Ký biên bản giao xe
          </Link>
        )}

        {/* ★ Nút Ký biên bản trả xe */}
        {needsSignReturn && (
          <Link
            to={`/handover/${returnHandover.id}`}
            style={{
              padding: "16px 32px",
              background: "var(--muc)",
              color: "var(--kem)",
              textDecoration: "none",
              fontFamily: "var(--mono)",
              fontSize: "12px",
              letterSpacing: "2px",
              textTransform: "uppercase",
              fontWeight: "bold",
            }}
          >
            ✍️ Ký biên bản trả xe
          </Link>
        )}

        {/* NÚT THANH TOÁN CỌC — CHỈ DÀNH CHO KHÁCH HÀNG (CUSTOMER) */}
        {canPayDeposit && (
          <Link
            to={`/payment/${booking.id}`}
            style={{
              padding: "16px 32px",
              background: "var(--do)",
              color: "var(--kem)",
              textDecoration: "none",
              fontFamily: "var(--mono)",
              fontSize: "12px",
              letterSpacing: "2px",
              textTransform: "uppercase",
            }}
          >
            💳 Thanh toán cọc ({formatPrice(booking.depositAmount)}đ)
          </Link>
        )}

        {/* THÔNG BÁO CHO CHỦ XE KHI ĐƠN ĐANG CHỜ KHÁCH CỌC */}
        {isOwner && booking.status === "PENDING" && (
          <div
            style={{
              padding: "14px 24px",
              background: "rgba(184, 134, 11, 0.08)",
              border: "1px dashed var(--dong)",
              fontFamily: "var(--mono)",
              fontSize: "12px",
              letterSpacing: "1px",
              color: "var(--dong)",
              textTransform: "uppercase",
            }}
          >
            ⏳ Đang chờ khách hàng thanh toán cọc ({formatPrice(booking.depositAmount)}đ)
          </div>
        )}

        {canPayFinal && (
          <Link
            to={`/payment-final/${booking.id}`}
            style={{
              padding: "16px 32px",
              background: "var(--do)",
              color: "var(--kem)",
              textDecoration: "none",
              fontFamily: "var(--mono)",
              fontSize: "12px",
              letterSpacing: "2px",
              textTransform: "uppercase",
            }}
          >
            💰 Thanh toán nốt
          </Link>
        )}

        {canMarkCashReceived && (
          <button
            type="button"
            onClick={handleMarkCashReceived}
            style={{
              padding: "16px 32px",
              background: "var(--xanh-reu)",
              border: "1px solid var(--xanh-reu)",
              color: "var(--kem)",
              fontFamily: "var(--mono)",
              fontSize: "12px",
              letterSpacing: "2px",
              textTransform: "uppercase",
              cursor: "pointer",
            }}
          >
            💵 Ghi nhận đã thu tiền mặt ({formatPrice(booking.remainingAmount)}đ)
          </button>
        )}

        {isAdmin && booking.status === "RENTED" && (
          <button
            type="button"
            onClick={handleForceReturn}
            style={{
              padding: "16px 32px",
              background: "transparent",
              border: "1px solid var(--do)",
              color: "var(--do)",
              fontFamily: "var(--mono)",
              fontSize: "12px",
              letterSpacing: "2px",
              textTransform: "uppercase",
              cursor: "pointer",
            }}
          >
            Xác nhận đã trả xe
          </button>
        )}

        {booking.status === "COMPLETED" && !booking.reviewed && isCustomer && (
          <Link
            to={`/review/${booking.id}`}
            style={{
              padding: "16px 32px",
              background: "var(--dong)",
              color: "var(--muc)",
              textDecoration: "none",
              fontFamily: "var(--mono)",
              fontSize: "12px",
              letterSpacing: "2px",
              textTransform: "uppercase",
            }}
          >
            ★ Đánh giá
          </Link>
        )}

        {/* NÚT HỦY ĐƠN DÀNH CHO KHÁCH HÀNG */}
        {isCustomer && canCancelStatus && !showNoDriverBanner && (
          <button
            type="button"
            onClick={handleCancelBooking}
            style={{
              padding: "16px 32px",
              background: "transparent",
              border: "1px solid var(--do)",
              color: "var(--do)",
              fontFamily: "var(--mono)",
              fontSize: "12px",
              letterSpacing: "2px",
              textTransform: "uppercase",
              cursor: "pointer",
              fontWeight: 600,
            }}
          >
            🛑 Hủy chuyến đi
          </button>
        )}
      </div>
    </div>
  );
}

function InfoRow({ label, value }) {
  return (
    <div>
      <div
        style={{
          fontFamily: "var(--mono)",
          fontSize: "9px",
          letterSpacing: "1.5px",
          textTransform: "uppercase",
          color: "var(--muc-mo)",
          marginBottom: "4px",
        }}
      >
        {label}
      </div>
      <div
        style={{
          fontFamily: "var(--serif-2)",
          fontSize: "16px",
          color: "var(--muc)",
        }}
      >
        {value || "—"}
      </div>
    </div>
  );
}
