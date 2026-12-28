import { useState, useEffect } from 'react'
import api from '../services/api'

const BOOKING_STATUS = {
  PAID: 'Chờ chủ xe duyệt',
  APPROVED: 'Sắp chạy',
  RENTED: 'Đang chạy',
  RETURNED: 'Chờ khách trả nốt',
  COMPLETED: 'Hoàn tất',
}

const money = (n) => `${new Intl.NumberFormat('vi-VN').format(n || 0)}đ`

/** Lịch chạy (UC-D02) và thu nhập (UC-D05) của tài xế, xác thực bằng token của Magic Link. */
export default function DriverPortal({ assignmentId, token, formatDateTime, refreshKey }) {
  const [schedule, setSchedule] = useState(null)
  const [earnings, setEarnings] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    const params = { token }
    Promise.all([
      api.get(`/driver/assignments/${assignmentId}/schedule`, { params }),
      api.get(`/driver/assignments/${assignmentId}/earnings`, { params }),
    ])
      .then(([s, e]) => {
        setSchedule(s.data.data || [])
        setEarnings(e.data.data)
        setError('')
      })
      .catch((err) => setError(err.response?.data?.message || 'Không tải được lịch chạy và thu nhập'))
  }, [assignmentId, token, refreshKey])

  if (error) return <p role="alert" style={{ ...text, color: 'var(--do)', marginTop: '32px' }}>{error}</p>
  if (!schedule || !earnings) return <p style={{ ...text, marginTop: '32px' }}>Đang tải lịch chạy...</p>

  return (
    <>
      <section style={box}>
        <h3 style={title}>Lịch chạy</h3>
        {schedule.length === 0 && <p style={text}>Bạn chưa có chuyến nào sắp tới.</p>}
        {schedule.map((t) => (
          <div key={t.assignmentId} style={line}>
            <div>
              <strong>#{t.bookingId} · {t.carName || 'Xe'} {t.carPlate ? `(${t.carPlate})` : ''}</strong>
              <div>{formatDateTime(t.startDate)} đến {formatDateTime(t.endDate)}</div>
              {t.pickupAddress && <div style={{ color: 'var(--muc-mo)' }}>Đón tại {t.pickupAddress}</div>}
            </div>
            <span style={{ color: t.assignmentStatus === 'PENDING' ? 'var(--dong)' : 'var(--xanh-reu)' }}>
              {t.assignmentStatus === 'PENDING' ? 'Chờ bạn xác nhận' : BOOKING_STATUS[t.bookingStatus] || t.bookingStatus}
            </span>
          </div>
        ))}
      </section>

      <section style={box}>
        <h3 style={title}>Thu nhập</h3>
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: '32px', marginBottom: '16px' }}>
          <Stat label="Đã hoàn tất" value={money(earnings.totalEarned)} />
          <Stat label="Chưa hoàn tất" value={money(earnings.pendingAmount)} />
          <Stat label="Số chuyến xong" value={earnings.completedTrips} />
        </div>
        {earnings.months.map((m) => (
          <div key={m.month} style={line}>
            <span>Tháng {m.month.slice(5)}/{m.month.slice(0, 4)} · {m.trips} chuyến</span>
            <strong>{money(m.amount)}</strong>
          </div>
        ))}
        {earnings.trips.length > 0 && <h4 style={{ ...text, fontWeight: 700, marginTop: '20px' }}>Từng chuyến</h4>}
        {earnings.trips.map((t) => (
          <div key={t.bookingId} style={line}>
            <span>#{t.bookingId} · {BOOKING_STATUS[t.bookingStatus] || t.bookingStatus}</span>
            <span>{money(t.amount)}</span>
          </div>
        ))}
        <p style={{ ...text, fontSize: '14px', color: 'var(--muc-mo)', marginTop: '12px' }}>
          Số tiền là phí tài xế ghi trong đơn. Chủ xe trả trực tiếp cho bạn.
        </p>
      </section>
    </>
  )
}

function Stat({ label, value }) {
  return (
    <div>
      <div style={{ ...text, fontSize: '14px', color: 'var(--muc-mo)' }}>{label}</div>
      <div style={{ fontFamily: 'var(--serif)', fontSize: '26px', fontWeight: 700 }}>{value}</div>
    </div>
  )
}

const text = { fontFamily: 'var(--serif-2)', fontSize: '16px' }
const title = { fontFamily: 'var(--serif)', fontSize: '24px', fontWeight: 700, marginBottom: '16px' }
const box = { background: 'var(--kem-dam)', border: '1px solid rgba(15,14,12,0.15)', padding: '32px', marginTop: '32px' }
const line = {
  ...text, display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: '8px 16px',
  padding: '12px 0', borderTop: '1px solid rgba(15,14,12,0.12)',
}
