import { useState, useEffect } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { getBookingById } from '../services/bookingService'

/**
 * Trang khách quay về sau khi thanh toán trên MoMo.
 * Tham số trên URL chỉ để biết đơn nào; trạng thái hiển thị lấy từ backend.
 */
export default function PaymentResultPage() {
  const [params] = useSearchParams()
  const bookingId = params.get('booking')
  const status = params.get('status')
  const [booking, setBooking] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    if (!bookingId) return
    getBookingById(bookingId)
      .then((res) => setBooking(res.data))
      .catch((err) => setError(err.response?.data?.message || 'Không tải được đơn'))
  }, [bookingId])

  const paid = booking && !['PENDING', 'RETURNED', 'CANCELLED'].includes(booking.status)
  let title = 'Đang kiểm tra kết quả...'
  let message = ''
  if (!bookingId || status === 'INVALID') {
    title = 'Không xác nhận được kết quả'
    message = 'Kết quả thanh toán không hợp lệ. Bạn mở đơn để xem trạng thái mới nhất.'
  } else if (error) {
    title = 'Không tải được đơn'
    message = error
  } else if (paid) {
    title = 'Thanh toán thành công'
    message = booking.status === 'COMPLETED' ? 'Đơn đã hoàn tất.' : 'Tiền cọc đã được ghi nhận. Chủ xe sẽ xác nhận đơn.'
  } else if (booking?.status === 'CANCELLED') {
    title = 'Đơn đã bị hủy'
    message = status === 'SUCCESS'
      ? 'Đã nhận tiền nhưng đơn không còn hiệu lực. Yêu cầu hoàn toàn bộ số tiền đang chờ duyệt.'
      : 'Nếu bạn đã bị trừ tiền, quản trị viên sẽ kiểm tra để hoàn lại.'
  } else if (booking) {
    title = status === 'PENDING' ? 'MoMo đang xử lý' : 'Thanh toán chưa thành công'
    message = status === 'PENDING' ? 'Bạn xem lại đơn sau ít phút.' : 'Đơn vẫn được giữ, bạn có thể thanh toán lại.'
  }

  const retry = booking && !paid && booking.status !== 'CANCELLED' && status !== 'PENDING'

  return (
    <div style={{ maxWidth: '700px', margin: '0 auto', padding: '100px 24px', textAlign: 'center' }}>
      <h1 style={{ fontFamily: 'var(--serif)', fontSize: 'clamp(32px, 5vw, 48px)', fontWeight: 900, marginBottom: '16px', color: paid ? 'var(--xanh-reu)' : 'var(--muc)' }}>
        {title}
      </h1>
      <p style={{ fontFamily: 'var(--serif-2)', fontSize: '20px', color: 'var(--muc-mo)', marginBottom: '32px' }}>{message}</p>
      <div style={{ display: 'flex', gap: '12px', justifyContent: 'center', flexWrap: 'wrap' }}>
        {retry && (
          <Link to={booking.status === 'RETURNED' ? `/payment-final/${bookingId}` : `/payment/${bookingId}`} className="btn-login" style={{ textDecoration: 'none', padding: '16px 28px' }}>
            <span>Thanh toán lại</span>
          </Link>
        )}
        <Link to={booking ? `/bookings/${bookingId}` : '/my-bookings'} className="btn-login" style={{ textDecoration: 'none', padding: '16px 28px' }}>
          <span>{booking ? 'Xem đơn' : 'Đơn của tôi'}</span>
        </Link>
      </div>
    </div>
  )
}
