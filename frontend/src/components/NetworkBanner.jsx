import { useState, useEffect } from 'react'

/** Báo mất kết nối cho mọi màn hình. Sự kiện 'api-connection' do services/api.js phát ra. */
export default function NetworkBanner() {
  const [offline, setOffline] = useState(false)

  useEffect(() => {
    const onChange = (e) => setOffline(!e.detail)
    window.addEventListener('api-connection', onChange)
    return () => window.removeEventListener('api-connection', onChange)
  }, [])

  if (!offline) return null
  return (
    <div role="alert" style={{ position: 'fixed', bottom: 0, left: 0, right: 0, zIndex: 100000, padding: '12px 24px', background: 'var(--do)', color: 'var(--kem)', textAlign: 'center', fontFamily: 'var(--serif-2)', fontSize: '16px' }}>
      Không kết nối được máy chủ. Vui lòng kiểm tra mạng rồi tải lại trang.
    </div>
  )
}
