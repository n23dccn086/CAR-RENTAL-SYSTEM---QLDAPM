import { useState, useEffect } from 'react'
import { useParams, useSearchParams } from 'react-router-dom'
import api from '../services/api'
import DriverPortal from '../components/DriverPortal'
import IncidentPanel from '../components/IncidentPanel'

export default function DriverAssignmentPage() {
  const { id } = useParams()
  const [searchParams] = useSearchParams()
  const token = searchParams.get('token')

  const [assignment, setAssignment] = useState(null)
  const [fetchLoading, setFetchLoading] = useState(true)
  const [fetchError, setFetchError] = useState('')
  const [actionLoading, setActionLoading] = useState(false)
  const [result, setResult] = useState(null)

  // Thiếu token → báo lỗi ngay, không gọi API (suy ra trong render thay vì setState trong effect)
  const loading = token ? fetchLoading : false
  const error = token ? fetchError : 'Token không hợp lệ. Vui lòng kiểm tra lại link.'

  useEffect(() => {
    if (!token) return
    api.get(`/driver/assignments/${id}?token=${token}`)
      .then(res => setAssignment(res.data.data))
      .catch(err => setFetchError(err.response?.data?.message || 'Không tải được thông tin chuyến'))
      .finally(() => setFetchLoading(false))
  }, [id, token])

  const handleAccept = async () => {
    setActionLoading(true)
    try {
      const res = await api.post(`/driver/assignments/${id}/accept?token=${token}`)
      setResult({ type: 'success', message: 'Bạn đã nhận chuyến thành công!' })
      setAssignment(res.data.data)
    } catch (err) {
      setResult({ type: 'error', message: err.response?.data?.message || 'Có lỗi xảy ra' })
    } finally {
      setActionLoading(false)
    }
  }

  const [rejectModal, setRejectModal] = useState(false)
  const [rejectReason, setRejectReason] = useState('Tôi bận việc đột xuất')

  const handleRejectSubmit = async (e) => {
    if (e) e.preventDefault()
    setActionLoading(true)
    try {
      const res = await api.post(`/driver/assignments/${id}/reject?token=${token}&reason=${encodeURIComponent(rejectReason || 'Tôi bận')}`)
      setResult({ type: 'warning', message: 'Bạn đã từ chối chuyến. Hệ thống sẽ tìm tài xế khác.' })
      setAssignment(res.data.data)
      setRejectModal(false)
    } catch (err) {
      setResult({ type: 'error', message: err.response?.data?.message || 'Có lỗi xảy ra' })
    } finally {
      setActionLoading(false)
    }
  }

  const parseDate = (d) => {
    if (!d) return null
    if (typeof d === 'string' && !d.endsWith('Z') && !/[+-]\d{2}:\d{2}$/.test(d)) {
      return new Date(d + 'Z')
    }
    return new Date(d)
  }

  const formatDateTime = (dt) => {
    if (!dt) return '-'
    const date = parseDate(dt)
    return date.toLocaleString('vi-VN', {
      day: '2-digit', month: '2-digit', year: 'numeric',
      hour: '2-digit', minute: '2-digit'
    })
  }

  // Giờ nhận/trả xe lưu sẵn theo giờ Việt Nam (khác deadlineAt, respondedAt là UTC) nên không thêm 'Z'
  const formatTripTime = (dt) => dt
    ? new Date(dt).toLocaleString('vi-VN', {
        day: '2-digit', month: '2-digit', year: 'numeric',
        hour: '2-digit', minute: '2-digit'
      })
    : '-'

  const getStatusColor = (status) => {
    const colors = {
      PENDING: 'var(--dong)',
      ACCEPTED: 'var(--xanh-reu)',
      REJECTED: 'var(--do)',
      EXPIRED: 'var(--muc-mo)',
      CANCELLED: 'var(--muc-mo)',
    }
    return colors[status] || 'var(--muc)'
  }

  const getStatusLabel = (status) => {
    const labels = {
      PENDING: 'Chờ xác nhận',
      ACCEPTED: 'Đã nhận chuyến',
      REJECTED: 'Đã từ chối',
      EXPIRED: 'Hết hạn',
      CANCELLED: 'Đã hủy',
    }
    return labels[status] || status
  }

  // ===== LOADING =====
  if (loading) {
    return (
      <div style={{ maxWidth: '800px', margin: '0 auto', padding: '120px 48px', textAlign: 'center' }}>
        <p style={{ fontFamily: 'var(--serif-2)', fontStyle: 'italic', fontSize: '20px', color: 'var(--muc-mo)' }}>
          Đang tải thông tin chuyến...
        </p>
      </div>
    )
  }

  // ===== ERROR =====
  if (error) {
    return (
      <div style={{ maxWidth: '800px', margin: '0 auto', padding: '120px 48px', textAlign: 'center' }}>
        <h1 style={{ fontFamily: 'var(--serif)', fontSize: '96px', fontWeight: 900, color: 'var(--do)', marginBottom: '16px' }}>
          !
        </h1>
        <p style={{ fontFamily: 'var(--serif-2)', fontStyle: 'italic', fontSize: '22px', color: 'var(--muc-mo)', marginBottom: '24px' }}>
          {error}
        </p>
      </div>
    )
  }

  // ===== MAIN =====
  const isPending = assignment?.status === 'PENDING'
  const isExpired = assignment?.expired ?? (assignment?.status === 'EXPIRED' || (assignment?.deadlineAt && parseDate(assignment.deadlineAt) < new Date()))

  return (
    <div style={{ maxWidth: '800px', margin: '0 auto', padding: '60px 48px' }}>
      <div className="chapter-num" style={{ marginBottom: '24px' }}>Chương Phân Công — Chuyến Xe</div>
      <h1 style={{ fontFamily: 'var(--serif)', fontSize: 'clamp(36px, 5vw, 56px)', fontWeight: 900, letterSpacing: '-2px', marginBottom: '12px' }}>
        Chuyến <em style={{ fontStyle: 'italic', color: 'var(--do)' }}>được giao.</em>
      </h1>
      <p style={{ fontFamily: 'var(--serif-2)', fontStyle: 'italic', fontSize: '18px', color: 'var(--muc-mo)', marginBottom: '40px' }}>
        Vui lòng xác nhận trong vòng <strong>{isPending && !isExpired ? 'thời gian còn lại' : 'thời hạn'}</strong>
      </p>

      {/* ===== RESULT MESSAGE ===== */}
      {result && (
        <div style={{
          padding: '20px 24px',
          marginBottom: '32px',
          background: result.type === 'success' ? 'rgba(74,93,63,0.1)' :
                      result.type === 'warning' ? 'rgba(201,169,97,0.15)' :
                      'rgba(139,44,44,0.1)',
          border: `1px solid ${
            result.type === 'success' ? 'var(--xanh-reu)' :
            result.type === 'warning' ? 'var(--dong)' :
            'var(--do)'
          }`,
          color: result.type === 'success' ? 'var(--xanh-reu)' :
                 result.type === 'warning' ? 'var(--dong)' :
                 'var(--do)',
          fontFamily: 'var(--serif-2)',
          fontStyle: 'italic',
          fontSize: '18px',
          textAlign: 'center'
        }}>
          {result.message}
        </div>
      )}

      {/* ===== STATUS ===== */}
      <div style={{
        display: 'flex',
        justifyContent: 'space-between',
        alignItems: 'center',
        padding: '16px 24px',
        background: 'var(--kem-dam)',
        border: '1px solid rgba(15,14,12,0.15)',
        marginBottom: '32px'
      }}>
        <span style={{ fontFamily: 'var(--mono)', fontSize: '11px', letterSpacing: '2px', textTransform: 'uppercase', color: 'var(--muc-mo)' }}>
          Trạng thái
        </span>
        <span style={{
          padding: '6px 16px',
          border: `1px solid ${getStatusColor(assignment?.status)}`,
          color: getStatusColor(assignment?.status),
          fontFamily: 'var(--mono)',
          fontSize: '11px',
          letterSpacing: '2px',
          textTransform: 'uppercase',
          fontWeight: 600
        }}>
          {getStatusLabel(assignment?.status)}
        </span>
      </div>

      {/* ===== BOOKING INFO ===== */}
      <div style={{ background: 'var(--kem-dam)', border: '1px solid var(--muc)', padding: '32px', marginBottom: '32px' }}>
        <h3 style={{ fontFamily: 'var(--serif)', fontSize: '24px', fontWeight: 700, marginBottom: '24px' }}>
          Thông tin chuyến
        </h3>

        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '20px', marginBottom: '24px' }}>
          <InfoRow label="Mã đơn" value={`#${assignment?.bookingId}`} />
          <InfoRow label="Cỗ xe" value={assignment?.carName} />
          <InfoRow label="Biển số" value={assignment?.carPlate} />
          <InfoRow label="Khách hàng" value={assignment?.customerName} />
        </div>

        <div style={{ height: '1px', background: 'rgba(15,14,12,0.15)', margin: '24px 0' }}></div>

        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '20px', marginBottom: '24px' }}>
          <InfoRow label="Nhận xe" value={formatTripTime(assignment?.startDate)} />
          <InfoRow label="Trả xe" value={formatTripTime(assignment?.endDate)} />
        </div>

        <InfoRow label="Địa điểm nhận" value={assignment?.pickupAddress} />

        <div style={{ height: '1px', background: 'rgba(15,14,12,0.15)', margin: '24px 0' }}></div>

        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '20px' }}>
          <InfoRow label="Hạn phản hồi" value={formatDateTime(assignment?.deadlineAt)} />
          <InfoRow label="Phản hồi lúc" value={assignment?.respondedAt ? formatDateTime(assignment.respondedAt) : '—'} />
        </div>
      </div>

      {/* ===== ACTION BUTTONS ===== */}
      {isPending && !isExpired && (
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '16px' }}>
          <button
            onClick={() => setRejectModal(true)}
            disabled={actionLoading}
            style={{
              padding: '20px',
              background: 'transparent',
              border: '2px solid var(--do)',
              color: 'var(--do)',
              fontFamily: 'var(--mono)',
              fontSize: '13px',
              letterSpacing: '3px',
              textTransform: 'uppercase',
              fontWeight: 600,
              cursor: actionLoading ? 'wait' : 'pointer',
              transition: 'all 0.3s'
            }}
            onMouseEnter={(e) => { e.currentTarget.style.background = 'var(--do)'; e.currentTarget.style.color = 'var(--kem)' }}
            onMouseLeave={(e) => { e.currentTarget.style.background = 'transparent'; e.currentTarget.style.color = 'var(--do)' }}
          >
            {actionLoading ? '...' : 'Từ chối'}
          </button>

          <button
            onClick={handleAccept}
            disabled={actionLoading}
            style={{
              padding: '20px',
              background: 'var(--muc)',
              border: '2px solid var(--muc)',
              color: 'var(--kem)',
              fontFamily: 'var(--mono)',
              fontSize: '13px',
              letterSpacing: '3px',
              textTransform: 'uppercase',
              fontWeight: 600,
              cursor: actionLoading ? 'wait' : 'pointer',
              transition: 'all 0.3s'
            }}
            onMouseEnter={(e) => { e.currentTarget.style.background = 'var(--xanh-reu)'; e.currentTarget.style.borderColor = 'var(--xanh-reu)' }}
            onMouseLeave={(e) => { e.currentTarget.style.background = 'var(--muc)'; e.currentTarget.style.borderColor = 'var(--muc)' }}
          >
            {actionLoading ? '...' : 'Nhận chuyến'}
          </button>
        </div>
      )}

      {/* ===== EXPIRED / NOT PENDING ===== */}
      {(!isPending || isExpired) && !result && (
        <div style={{
          padding: '20px',
          textAlign: 'center',
          background: 'var(--kem-dam)',
          border: '1px solid rgba(15,14,12,0.15)',
          fontFamily: 'var(--serif-2)',
          fontStyle: 'italic',
          color: 'var(--muc-mo)'
        }}>
          {isExpired && assignment?.status === 'PENDING'
            ? '⏰ Chuyến xe đã quá hạn xác nhận (3 giờ) và đã tự động hết hạn.'
            : 'Chuyến này đã được xử lý.'}
        </div>
      )}

      {assignment?.status === 'ACCEPTED' && (
        <div style={{ marginTop: '32px' }}>
          <IncidentPanel
            listUrl={`/driver/assignments/${id}/incidents?token=${encodeURIComponent(token)}`}
            reportUrl={`/driver/assignments/${id}/incidents?token=${encodeURIComponent(token)}`}
            canReport
          />
        </div>
      )}

      <DriverPortal assignmentId={id} token={token} formatDateTime={formatTripTime} refreshKey={assignment?.status} />

      {/* ===== REJECT MODAL ===== */}
      {rejectModal && (
        <div style={{
          position: 'fixed', inset: 0, background: 'rgba(15,14,12,0.75)',
          display: 'flex', alignItems: 'center', justifyContent: 'center',
          zIndex: 99999, padding: '20px'
        }} onClick={() => setRejectModal(false)}>
          <div style={{
            background: 'var(--kem)', border: '1px solid var(--muc)',
            maxWidth: '480px', width: '100%', padding: '36px', position: 'relative'
          }} onClick={(e) => e.stopPropagation()}>
            <button type="button" onClick={() => setRejectModal(false)} style={{
              position: 'absolute', top: '16px', right: '16px',
              width: '32px', height: '32px', background: 'transparent',
              border: '1px solid var(--muc)', color: 'var(--muc)',
              fontFamily: 'var(--mono)', fontSize: '14px', cursor: 'pointer',
              display: 'flex', alignItems: 'center', justifyContent: 'center'
            }}>✕</button>

            <h2 style={{ fontFamily: 'var(--serif)', fontSize: '24px', fontWeight: 900, marginBottom: '8px' }}>
              Từ chối nhận chuyến.
            </h2>
            <p style={{ fontFamily: 'var(--serif-2)', fontSize: '14px', color: 'var(--muc-mo)', marginBottom: '20px' }}>
              Vui lòng cho biết lý do từ chối để hệ thống chuyển tiếp cỗ xe cho tài xế phù hợp.
            </p>

            <form onSubmit={handleRejectSubmit}>
              <label style={{ display: 'block', fontFamily: 'var(--mono)', fontSize: '10px', letterSpacing: '2px', textTransform: 'uppercase', color: 'var(--muc-mo)', marginBottom: '8px' }}>
                Lý do từ chối
              </label>
              <textarea
                value={rejectReason}
                onChange={(e) => setRejectReason(e.target.value)}
                rows={3}
                placeholder="Nhập lý do (ví dụ: bận việc đột xuất)..."
                style={{
                  width: '100%', padding: '12px', background: 'var(--kem-dam)',
                  border: '1px solid rgba(15,14,12,0.2)', fontFamily: 'var(--serif-2)',
                  fontSize: '15px', resize: 'vertical', marginBottom: '20px', boxSizing: 'border-box'
                }}
              />

              <div style={{ display: 'flex', gap: '12px', justifyContent: 'flex-end' }}>
                <button
                  type="button"
                  onClick={() => setRejectModal(false)}
                  style={{
                    padding: '10px 18px', background: 'transparent',
                    border: '1px solid var(--muc)', color: 'var(--muc)',
                    fontFamily: 'var(--mono)', fontSize: '10px',
                    letterSpacing: '1px', textTransform: 'uppercase', cursor: 'pointer'
                  }}
                >
                  Quay lại
                </button>
                <button
                  type="submit"
                  disabled={actionLoading}
                  style={{
                    padding: '10px 20px', background: 'var(--do)',
                    border: '1px solid var(--do)', color: 'var(--kem)',
                    fontFamily: 'var(--mono)', fontSize: '10px',
                    letterSpacing: '1px', textTransform: 'uppercase', cursor: 'pointer'
                  }}
                >
                  {actionLoading ? 'Đang gửi...' : 'Xác nhận từ chối'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  )
}

function InfoRow({ label, value }) {
  return (
    <div>
      <div style={{
        fontFamily: 'var(--mono)',
        fontSize: '10px',
        letterSpacing: '2px',
        textTransform: 'uppercase',
        color: 'var(--muc-mo)',
        marginBottom: '6px'
      }}>
        {label}
      </div>
      <div style={{
        fontFamily: 'var(--serif-2)',
        fontSize: '17px',
        color: 'var(--muc)',
        fontWeight: 500
      }}>
        {value || '—'}
      </div>
    </div>
  )
}