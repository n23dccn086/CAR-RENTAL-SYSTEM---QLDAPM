import { useState, useEffect } from 'react'
import api from '../services/api'

const DOC_TYPES = [
  { key: 'registration', label: 'Đăng ký xe' },
  { key: 'inspection', label: 'Đăng kiểm' },
  { key: 'insurance_liability', label: 'Bảo hiểm trách nhiệm dân sự' },
  { key: 'insurance_physical', label: 'Bảo hiểm thân vỏ' },
]

/** Giấy tờ xe (UC-O03): chủ xe tải lên, Admin xem và xác nhận. */
export default function CarDocuments({ carId, admin = false }) {
  const [docs, setDocs] = useState([])
  const [busy, setBusy] = useState('')
  const [error, setError] = useState('')

  useEffect(() => {
    api
      .get(`/cars/${carId}/documents`)
      .then((res) => setDocs(res.data.data || []))
      .catch((err) => setError(err.response?.data?.message || 'Không tải được giấy tờ xe'))
  }, [carId])

  const run = async (key, action) => {
    setBusy(key)
    setError('')
    try {
      await action()
      const res = await api.get(`/cars/${carId}/documents`)
      setDocs(res.data.data || [])
    } catch (err) {
      setError(err.response?.data?.message || 'Có lỗi xảy ra, vui lòng thử lại')
    } finally {
      setBusy('')
    }
  }

  const upload = (key, input) => {
    const file = input.files[0]
    if (!file) return
    const data = new FormData()
    data.append(key, file)
    run(key, () =>
      api.post(`/cars/${carId}/documents`, data, { headers: { 'Content-Type': 'multipart/form-data' } }),
    ).finally(() => {
      input.value = ''
    })
  }

  const verify = (doc) =>
    run(doc.doc_type, () =>
      api.put(`/cars/${carId}/documents/${doc.id}/verify`, null, { params: { verified: !doc.verified } }),
    )

  return (
    <div>
      {error && <p role="alert" style={{ ...text, color: 'var(--do)', marginBottom: '8px' }}>{error}</p>}
      {DOC_TYPES.map(({ key, label }) => {
        const doc = docs.find((d) => d.doc_type === key)
        return (
          <div key={key} style={{ ...text, display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: '12px', padding: '12px 14px', background: 'var(--kem-dam)', border: '1px solid rgba(15,14,12,0.15)', marginBottom: '8px' }}>
            <div>
              <strong>{label}</strong>
              <div style={{ fontSize: '14px', color: doc?.verified ? 'var(--xanh-reu)' : 'var(--muc-mo)' }}>
                {!doc ? 'Chưa có' : doc.verified ? 'Admin đã xác nhận' : 'Chờ Admin xác nhận'}
              </div>
            </div>
            <div style={{ display: 'flex', gap: '8px', alignItems: 'center' }}>
              {doc && <a href={doc.file_url} target="_blank" rel="noreferrer" style={button}>Xem</a>}
              {admin && doc && (
                <button type="button" disabled={!!busy} onClick={() => verify(doc)} style={button}>
                  {doc.verified ? 'Bỏ xác nhận' : 'Xác nhận'}
                </button>
              )}
              {!admin && (
                <label style={{ ...button, cursor: busy ? 'wait' : 'pointer' }}>
                  {busy === key ? 'Đang tải...' : doc ? 'Thay' : 'Tải lên'}
                  <input type="file" accept="image/*,application/pdf" aria-label={`Tải lên ${label}`} disabled={!!busy} onChange={(e) => upload(key, e.target)} style={{ position: 'absolute', opacity: 0, width: '1px', height: '1px' }} />
                </label>
              )}
            </div>
          </div>
        )
      })}
    </div>
  )
}

const text = { fontFamily: 'var(--serif-2)', fontSize: '16px' }
const button = {
  position: 'relative', padding: '8px 14px', background: 'transparent', border: '1px solid var(--muc)', color: 'var(--muc)',
  fontFamily: 'var(--mono)', fontSize: '10px', letterSpacing: '1px', textTransform: 'uppercase',
  textDecoration: 'none', cursor: 'pointer',
}
