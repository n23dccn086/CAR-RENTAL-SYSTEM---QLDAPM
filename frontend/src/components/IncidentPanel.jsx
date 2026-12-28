import { useState, useEffect, useCallback } from 'react'
import api from '../services/api'

const TYPES = [
  { value: 'BREAKDOWN', label: 'Xe hỏng' },
  { value: 'ACCIDENT', label: 'Tai nạn / va chạm' },
  { value: 'DELAY', label: 'Trễ giờ' },
  { value: 'OTHER', label: 'Sự cố khác' },
]

// Backend trả giờ UTC không kèm múi giờ
const formatTime = (d) =>
  d ? new Date(/Z|[+-]\d{2}:\d{2}$/.test(d) ? d : `${d}Z`).toLocaleString('vi-VN') : ''

/**
 * Báo và theo dõi sự cố của một chuyến (UC-D04, UC-AI04).
 * listUrl / reportUrl khác nhau giữa khách (JWT) và tài xế (Magic Link).
 */
export default function IncidentPanel({ listUrl, reportUrl, bookingId, canReport, canResolve }) {
  const [incidents, setIncidents] = useState([])
  const [open, setOpen] = useState(false)
  const [form, setForm] = useState({ type: 'BREAKDOWN', description: '', location: '' })
  const [notes, setNotes] = useState({})
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')

  const load = useCallback(
    () =>
      api
        .get(listUrl)
        .then((res) => setIncidents(res.data.data || []))
        .catch((err) => setError(err.response?.data?.message || 'Không tải được danh sách sự cố')),
    [listUrl],
  )

  useEffect(() => {
    load()
  }, [load])

  const run = async (action, success) => {
    setSaving(true)
    setError('')
    setMessage('')
    try {
      await action()
      setMessage(success)
      await load()
      return true
    } catch (err) {
      setError(err.response?.data?.message || 'Có lỗi xảy ra, vui lòng thử lại')
      return false
    } finally {
      setSaving(false)
    }
  }

  const submit = async (e) => {
    e.preventDefault()
    if (!form.description.trim()) return setError('Vui lòng mô tả sự cố')
    const ok = await run(
      () => api.post(reportUrl, { ...form, bookingId }),
      'Đã gửi báo sự cố. Những người liên quan đã nhận thông báo.',
    )
    if (ok) {
      setOpen(false)
      setForm({ type: 'BREAKDOWN', description: '', location: '' })
    }
  }

  const resolve = (id) =>
    run(() => api.put(`/incidents/${id}/resolve`, { note: notes[id] || '' }), 'Đã ghi nhận cách xử lý.')

  if (!canReport && incidents.length === 0 && !error) return null

  return (
    <section id="su-co" style={{ background: 'var(--kem-dam)', border: '1px solid rgba(15,14,12,0.15)', padding: '32px', marginBottom: '32px' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '16px', flexWrap: 'wrap', marginBottom: '16px' }}>
        <h3 style={{ fontFamily: 'var(--serif)', fontSize: '20px', fontWeight: 700 }}>Sự cố chuyến đi</h3>
        {canReport && !open && (
          <button type="button" onClick={() => setOpen(true)} style={buttonStyle}>
            Báo sự cố
          </button>
        )}
      </div>

      {message && <p role="status" style={{ ...textStyle, color: 'var(--xanh-reu)', marginBottom: '12px' }}>{message}</p>}
      {error && <p role="alert" style={{ ...textStyle, color: 'var(--do)', marginBottom: '12px' }}>{error}</p>}

      {open && (
        <form onSubmit={submit} style={{ display: 'grid', gap: '12px', marginBottom: '20px' }}>
          <p style={textStyle}>Có người bị thương gọi 115, cháy nổ gọi 114, công an 113 trước khi báo tại đây.</p>
          <label style={labelStyle}>
            Loại sự cố
            <select value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value })} style={inputStyle}>
              {TYPES.map((t) => <option key={t.value} value={t.value}>{t.label}</option>)}
            </select>
          </label>
          <label style={labelStyle}>
            Mô tả
            <textarea rows={3} maxLength={1000} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} placeholder="Chuyện gì đã xảy ra, xe còn chạy được không" style={inputStyle} />
          </label>
          <label style={labelStyle}>
            Vị trí (không bắt buộc)
            <input maxLength={255} value={form.location} onChange={(e) => setForm({ ...form, location: e.target.value })} style={inputStyle} />
          </label>
          <div style={{ display: 'flex', gap: '12px' }}>
            <button type="submit" disabled={saving} style={{ ...buttonStyle, background: 'var(--do)', color: 'var(--kem)' }}>
              {saving ? 'Đang gửi...' : 'Gửi báo sự cố'}
            </button>
            <button type="button" onClick={() => setOpen(false)} style={{ ...buttonStyle, borderColor: 'var(--muc)', color: 'var(--muc)' }}>
              Đóng
            </button>
          </div>
        </form>
      )}

      {incidents.length === 0 && !open && <p style={textStyle}>Chưa có sự cố nào.</p>}
      {incidents.map((i) => (
        <div key={i.id} style={{ borderTop: '1px solid rgba(15,14,12,0.15)', padding: '14px 0' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', gap: '12px', ...textStyle }}>
            <strong>{i.typeLabel}</strong>
            <span style={{ color: i.status === 'OPEN' ? 'var(--do)' : 'var(--xanh-reu)' }}>
              {i.status === 'OPEN' ? 'Chờ xử lý' : 'Đã xử lý'}
            </span>
          </div>
          <p style={{ ...textStyle, overflowWrap: 'anywhere' }}>{i.description}</p>
          <p style={{ ...textStyle, fontSize: '13px', color: 'var(--muc-mo)' }}>
            {i.reporterRole === 'DRIVER' ? 'Tài xế' : 'Khách'} báo lúc {formatTime(i.createdAt)}
            {i.location ? ` · ${i.location}` : ''}
          </p>
          {i.resolutionNote && <p style={{ ...textStyle, color: 'var(--xanh-reu)' }}>Cách xử lý: {i.resolutionNote}</p>}
          {canResolve && i.status === 'OPEN' && (
            <div style={{ display: 'flex', gap: '8px', marginTop: '8px' }}>
              <input aria-label="Cách xử lý" placeholder="Cách xử lý, ví dụ: đã đổi xe khác" value={notes[i.id] || ''} onChange={(e) => setNotes({ ...notes, [i.id]: e.target.value })} style={{ ...inputStyle, marginTop: 0, flex: 1, minWidth: 0 }} />
              <button type="button" disabled={saving} onClick={() => resolve(i.id)} style={buttonStyle}>Đã xử lý</button>
            </div>
          )}
        </div>
      ))}
    </section>
  )
}

const textStyle = { fontFamily: 'var(--serif-2)', fontSize: '16px' }
const labelStyle = { fontFamily: 'var(--mono)', fontSize: '11px', letterSpacing: '1px', color: 'var(--muc-mo)' }
const inputStyle = {
  display: 'block', width: '100%', marginTop: '6px', padding: '12px', boxSizing: 'border-box',
  background: 'var(--kem)', border: '1px solid rgba(15,14,12,0.2)', fontFamily: 'var(--serif-2)', fontSize: '15px',
}
const buttonStyle = {
  padding: '10px 18px', background: 'transparent', border: '1px solid var(--do)', color: 'var(--do)',
  fontFamily: 'var(--mono)', fontSize: '11px', letterSpacing: '1px', textTransform: 'uppercase', cursor: 'pointer',
}
