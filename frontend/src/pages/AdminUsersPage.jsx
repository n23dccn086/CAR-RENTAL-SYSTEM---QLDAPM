import { useState, useEffect, useCallback } from 'react'
import api from '../services/api'
import { getOwnerRequestById } from '../services/ownerRegistrationService'
import { getUserVerification } from '../services/verificationService'
import { useAuth } from '../hooks/useAuth'
import { useDialog } from '../context/dialogCore'

export default function AdminUsersPage() {
  const { confirm, alert: dialogAlert } = useDialog()
  const { user: currentUser } = useAuth()
  const [users, setUsers] = useState([])
  const [stats, setStats] = useState(null)
  const [loading, setLoading] = useState(true)
  const [filter, setFilter] = useState({ role: '', status: '', locked: false })
  const [msg, setMsg] = useState('')

  // ===== PHÂN TRANG =====
  const [currentPage, setCurrentPage] = useState(1)
  const ITEMS_PER_PAGE = 10

  // ===== MODAL XEM HỒ SƠ =====
  const [profile, setProfile] = useState(null)
  const profileUser = profile?.user
  const ownerRequest = profile?.isOwnerRequest ? profile.data : null
  const profileDocs = profile?.data?.documents || []

  // ===== MODAL TỪ CHỐI =====
  const [rejectModal, setRejectModal] = useState(false)
  const [rejectingUser, setRejectingUser] = useState(null)
  const [rejectReason, setRejectReason] = useState('')
  const [rejectSubmitting, setRejectSubmitting] = useState(false)
  const [rejectError, setRejectError] = useState('')

  // Tải danh sách user + thống kê theo filter (state chỉ cập nhật trong callback bất đồng bộ)
  const loadData = useCallback(() => {
    const params = {}
    if (filter.role) params.role = filter.role
    if (filter.status === 'VERIFIED') {
      params.accountVerified = true
    } else if (filter.status) {
      params.status = filter.status
    }

    return Promise.all([
      api.get('/admin/users', { params }),
      api.get('/admin/users/stats'),
    ])
      .then(([usersRes, statsRes]) => {
        setUsers(usersRes.data.data || [])
        setStats(statsRes.data.data)
      })
      .catch(err => console.error(err))
      .finally(() => setLoading(false))
  }, [filter])

  // Tải lại có hiển thị loading (dùng sau các thao tác khóa / duyệt...)
  const fetchData = () => {
    setLoading(true)
    return loadData()
  }

  useEffect(() => { loadData() }, [loadData])

  // Đổi filter → hiển thị loading, tải lại và reset về trang 1
  const changeFilter = (nextFilter) => {
    setLoading(true)
    setFilter(nextFilter)
    setCurrentPage(1)
  }

  const handleAction = async (id, action) => {
    const actionLabel = action === 'lock' ? 'khóa' : action === 'unlock' ? 'mở khóa' : 'xóa vĩnh viễn'
    const isDanger = action === 'lock' || action === 'delete'

    const ok = await confirm({
      title: `${actionLabel.toUpperCase()} tài khoản #${id}`,
      subtitle: "Quản trị người dùng",
      message: `Xác nhận bạn muốn ${actionLabel} người dùng mang mã định danh #${id}?`,
      confirmText: action === 'lock' ? 'Khóa tài khoản' : action === 'unlock' ? 'Mở khóa' : 'Xóa vĩnh viễn',
      variant: isDanger ? 'danger' : 'success',
    })
    if (!ok) return

    try {
      if (action === 'lock') await api.put(`/admin/users/${id}/lock`)
      if (action === 'unlock') await api.put(`/admin/users/${id}/unlock`)
      if (action === 'delete') await api.delete(`/admin/users/${id}`)
      setMsg(`Đã ${actionLabel} user #${id}`)
      fetchData()
      setTimeout(() => setMsg(''), 3000)
    } catch (err) {
      setMsg('Lỗi: ' + (err.response?.data?.message || err.message))
    }
  }

  // ===== XEM HỒ SƠ =====
  const handleViewProfile = async (user, isOwnerRequest = Boolean(user.approvedOwnerRequestId)) => {
    const selectedProfile = { user, isOwnerRequest, loading: true }
    setProfile(selectedProfile)
    try {
      const response = isOwnerRequest
        ? await getOwnerRequestById(user.approvedOwnerRequestId)
        : await getUserVerification(user.id)
      setProfile(current => current === selectedProfile
        ? { ...selectedProfile, loading: false, data: response.data }
        : current)
    } catch {
      setProfile(current => current === selectedProfile
        ? { ...selectedProfile, loading: false, error: true }
        : current)
    }
  }

  // ===== DUYỆT =====
  const handleApprove = async (user) => {
    const ok = await confirm({
      title: "Duyệt hồ sơ xác thực",
      subtitle: "Xác thực danh tính (KYC)",
      message: `Xác nhận duyệt hồ sơ định danh KYC cho "${user.name}"? Tài khoản sẽ chuyển sang trạng thái đã xác thực.`,
      confirmText: "Xác nhận duyệt",
      variant: "success",
    })
    if (!ok) return

    try {
      await api.put(`/admin/users/${user.id}/verify`)
      setMsg(`Đã duyệt xác thực cho ${user.name}`)
      fetchData()
      setProfile(null)
      setTimeout(() => setMsg(''), 3000)
    } catch (err) {
      dialogAlert({
        title: "Lỗi duyệt hồ sơ",
        message: err.response?.data?.message || err.message,
        variant: "danger"
      })
    }
  }

  // ===== MỞ MODAL TỪ CHỐI =====
  const openRejectModal = (user) => {
    setRejectingUser(user)
    setRejectReason('')
    setRejectError('')
    setRejectModal(true)
  }

  // ===== SUBMIT TỪ CHỐI =====
  const handleRejectSubmit = async (e) => {
    e.preventDefault()
    setRejectError('')
    if (!rejectReason.trim()) {
      return setRejectError('Vui lòng nhập lý do từ chối')
    }

    setRejectSubmitting(true)
    try {
      await api.put(
        `/admin/users/${rejectingUser.id}/reject-verification?reason=${encodeURIComponent(rejectReason.trim())}`
      )
      setMsg(`Đã từ chối xác thực của ${rejectingUser.name}`)
      setRejectModal(false)
      setProfile(null)
      fetchData()
      setTimeout(() => setMsg(''), 3000)
    } catch (err) {
      setRejectError(err.response?.data?.message || 'Có lỗi xảy ra')
    } finally {
      setRejectSubmitting(false)
    }
  }

  const roleColors = {
    CUSTOMER: '#4a5d3f',
    OWNER: '#c9a961',
    DRIVER: '#2a9d8f',
    ADMIN: '#8b2c2c',
  }

  const statusColors = {
    VERIFIED: 'var(--xanh-reu)',
    PENDING: 'var(--dong)',
    REJECTED: 'var(--do)',
    UNVERIFIED: 'var(--muc-mo)',
  }

  const statusLabels = {
    VERIFIED: 'Đã xác thực',
    PENDING: 'Chờ duyệt',
    REJECTED: 'Bị từ chối',
    UNVERIFIED: 'Chưa xác thực',
  }

  const docTypeLabels = {
    GPLX_FRONT: 'GPLX — Mặt trước',
    GPLX_BACK: 'GPLX — Mặt sau',
    CCCD_FRONT: 'CCCD — Mặt trước',
    CCCD_BACK: 'CCCD — Mặt sau',
    GPKD_FRONT: 'Giấy phép kinh doanh — Mặt trước',
    GPKD_BACK: 'Giấy phép kinh doanh — Mặt sau',
    SELFIE: 'Ảnh chân dung (selfie)',
  }

  const formatDateTime = (dt) => {
    if (!dt) return '—'
    return new Date(dt).toLocaleString('vi-VN', {
      day: '2-digit', month: '2-digit', year: 'numeric',
      hour: '2-digit', minute: '2-digit'
    })
  }

  // ===== LỌC THEO TRẠNG THÁI KHÓA (NẾU CÓ) =====
  const displayedUsers = users.filter(u => {
    if (filter.locked) {
      const isLocked = (u.isActive ?? u.active) === false
      return isLocked
    }
    return true
  })

  // ===== TÍNH TOÁN PHÂN TRANG =====
  const totalPages = Math.ceil(displayedUsers.length / ITEMS_PER_PAGE)
  const startIndex = (currentPage - 1) * ITEMS_PER_PAGE
  const currentUsers = displayedUsers.slice(startIndex, startIndex + ITEMS_PER_PAGE)

  return (
    <div style={{ maxWidth: '1400px', margin: '0 auto', padding: '60px 48px' }}>
      <div className="chapter-num" style={{ marginBottom: '24px' }}>Chương Quản Trị — Người Dùng</div>
      <h1 style={{ fontFamily: 'var(--serif)', fontSize: 'clamp(36px, 5vw, 56px)', fontWeight: 900, letterSpacing: '-2px', marginBottom: '40px' }}>
        Quản lý <em style={{ fontStyle: 'italic', color: 'var(--do)' }}>người dùng.</em>
      </h1>

      {msg && (
        <div style={{ background: 'rgba(74,93,63,0.1)', border: '1px solid var(--xanh-reu)', padding: '12px 16px', marginBottom: '24px', color: 'var(--xanh-reu)', fontFamily: 'var(--serif-2)', fontStyle: 'italic' }}>
          {msg}
        </div>
      )}

      {/* STATS */}
      {stats && (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: '20px', marginBottom: '40px' }}>
          <StatCard label="Tổng user" value={stats.totalUsers} />
          <StatCard label="Khách hàng" value={stats.totalCustomers} color="#4a5d3f" />
          <StatCard label="Chủ xe" value={stats.totalOwners} color="#c9a961" />
        </div>
      )}

      {/* FILTER */}
      <div style={{ display: 'flex', gap: '12px', marginBottom: '32px', flexWrap: 'wrap' }}>
        {['', 'CUSTOMER', 'OWNER', 'DRIVER', 'ADMIN'].map(r => (
          <button key={r} onClick={() => changeFilter({ ...filter, role: r, status: '', locked: false })} style={{
            padding: '8px 16px',
            background: filter.role === r && !filter.locked ? 'var(--muc)' : 'transparent',
            color: filter.role === r && !filter.locked ? 'var(--kem)' : 'var(--muc)',
            border: `1px solid ${filter.role === r && !filter.locked ? 'var(--muc)' : 'rgba(15,14,12,0.2)'}`,
            fontFamily: 'var(--mono)', fontSize: '10px', letterSpacing: '2px', textTransform: 'uppercase',
            cursor: 'pointer'
          }}>
            {r === '' ? 'Tất cả' : r}
          </button>
        ))}
        {['PENDING', 'VERIFIED', 'REJECTED'].map(s => (
          <button key={s} onClick={() => changeFilter({ ...filter, status: s, role: '', locked: false })} style={{
            padding: '8px 16px',
            background: filter.status === s && !filter.locked ? 'var(--do)' : 'transparent',
            color: filter.status === s && !filter.locked ? 'var(--kem)' : 'var(--do)',
            border: `1px solid var(--do)`,
            fontFamily: 'var(--mono)', fontSize: '10px', letterSpacing: '2px', textTransform: 'uppercase',
            cursor: 'pointer'
          }}>
            {statusLabels[s] || s}
          </button>
        ))}
        <button onClick={() => changeFilter({ role: '', status: '', locked: !filter.locked })} style={{
          padding: '8px 16px',
          background: filter.locked ? 'var(--do)' : 'transparent',
          color: filter.locked ? 'var(--kem)' : 'var(--do)',
          border: '1px solid var(--do)',
          fontFamily: 'var(--mono)', fontSize: '10px', letterSpacing: '2px', textTransform: 'uppercase',
          cursor: 'pointer'
        }}>
          {filter.locked ? '✓ Đang xem: Đã khóa' : 'Đã khóa'}
        </button>
      </div>

      {/* TABLE */}
      {loading ? (
        <p style={{ textAlign: 'center', fontFamily: 'var(--serif-2)', fontStyle: 'italic', padding: '40px' }}>Đang tải...</p>
      ) : users.length === 0 ? (
        <p style={{ textAlign: 'center', fontFamily: 'var(--serif-2)', fontStyle: 'italic', padding: '40px', color: 'var(--muc-mo)' }}>
          Không có user nào.
        </p>
      ) : (
        <>
          <div>
            {currentUsers.map(u => {
              const isAdmin = u.role === 'ADMIN'
              const isSelf = currentUser && String(currentUser.id) === String(u.id)
              const isOwner = u.role === 'OWNER'
              const hasOwnerProfile = Boolean(u.approvedOwnerRequestId)
              const hasVerification = !isAdmin && u.verificationStatus && u.verificationStatus !== 'UNVERIFIED'
              const displayStatus = u.accountVerified ? 'VERIFIED' : u.verificationStatus
              const isPending = u.verificationStatus === 'PENDING'
              const isLocked = (u.isActive ?? u.active) === false

              return (
                <div key={u.id} style={{
                  display: 'grid',
                  gridTemplateColumns: '60px minmax(0, 1fr) auto auto auto',
                  gap: '24px', alignItems: 'center', padding: '20px 0',
                  borderBottom: '1px solid rgba(15,14,12,0.12)',
                  opacity: isLocked ? 0.75 : 1
                }}>
                  <div style={{
                    width: '48px', height: '48px', borderRadius: '50%',
                    background: isLocked ? 'var(--muc-mo)' : 'var(--dong)',
                    color: isLocked ? 'var(--kem)' : 'var(--muc)',
                    display: 'flex', alignItems: 'center', justifyContent: 'center',
                    fontFamily: 'var(--serif)', fontWeight: 700, fontSize: '20px'
                  }}>
                    {u.name?.charAt(0)?.toUpperCase() || '?'}
                  </div>

                  <div style={{ minWidth: 0 }}>
                    <div style={{ fontFamily: 'var(--serif)', fontSize: '18px', fontWeight: 700 }}>
                      {u.name} {isSelf && <span style={{ fontFamily: 'var(--mono)', fontSize: '11px', color: 'var(--dong)' }}>(Bạn)</span>}
                    </div>
                    <div style={{ fontFamily: 'var(--mono)', fontSize: '11px', letterSpacing: '1px', color: 'var(--muc-mo)', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                      {u.phone} {u.email && `· ${u.email}`}
                    </div>
                    {u.rejectionReason && (
                      <div style={{
                        fontFamily: 'var(--serif-2)', fontStyle: 'italic',
                        fontSize: '12px', color: 'var(--do)', marginTop: '4px'
                      }}>
                        Lý do từ chối: {u.rejectionReason}
                      </div>
                    )}
                  </div>

                  {/* ROLE */}
                  <div style={{
                    padding: '4px 10px', background: roleColors[u.role] || 'var(--muc-mo)',
                    color: 'var(--kem)', fontFamily: 'var(--mono)', fontSize: '9px', letterSpacing: '1px'
                  }}>
                    {u.role}
                  </div>

                  {/* VERIFICATION & LOCK STATUS */}
                  <div style={{ display: 'flex', flexDirection: 'column', gap: '4px', alignItems: 'center' }}>
                    {!isAdmin ? (
                      <div style={{
                        padding: '4px 10px',
                        border: `1px solid ${statusColors[displayStatus] || 'var(--muc-mo)'}`,
                        color: statusColors[displayStatus] || 'var(--muc-mo)',
                        fontFamily: 'var(--mono)', fontSize: '9px', letterSpacing: '1px',
                        whiteSpace: 'nowrap'
                      }}>
                        {statusLabels[displayStatus] || displayStatus}
                      </div>
                    ) : (
                      <div style={{
                        padding: '4px 10px',
                        fontFamily: 'var(--mono)', fontSize: '9px', color: 'var(--muc-mo)',
                        whiteSpace: 'nowrap'
                      }}>
                        —
                      </div>
                    )}
                    {hasOwnerProfile && (isPending || u.verificationStatus === 'REJECTED') && (
                      <span style={{ color: statusColors[u.verificationStatus], fontFamily: 'var(--mono)', fontSize: '9px' }}>
                        Thuê tự lái · {statusLabels[u.verificationStatus]}
                      </span>
                    )}
                    {isLocked && (
                      <div style={{
                        padding: '2px 8px',
                        background: 'rgba(139,44,44,0.15)',
                        border: '1px solid var(--do)',
                        color: 'var(--do)',
                        fontFamily: 'var(--mono)', fontSize: '9px', letterSpacing: '1px',
                        fontWeight: 700, whiteSpace: 'nowrap'
                      }}>
                        ĐÃ KHÓA
                      </div>
                    )}
                  </div>

                  {/* ACTIONS */}
                  <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap', justifyContent: 'flex-end' }}>
                    {(isOwner || hasVerification) && (
                      <button onClick={() => handleViewProfile(u)} style={btnStyle('var(--muc)')}>
                        👁 Hồ sơ
                      </button>
                    )}
                    {hasOwnerProfile && hasVerification && (
                      <button onClick={() => handleViewProfile(u, false)} style={btnStyle('var(--muc)')}>
                        Hồ sơ KYC
                      </button>
                    )}

                    {!isAdmin && isPending && (
                      <>
                        <button onClick={() => handleApprove(u)} style={btnStyle('var(--xanh-reu)')}>
                          ✓ Duyệt
                        </button>
                        <button onClick={() => openRejectModal(u)} style={btnStyle('var(--do)')}>
                          ✕ Từ chối
                        </button>
                      </>
                    )}

                    {!isSelf && (
                      <>
                        {isLocked ? (
                          <button onClick={() => handleAction(u.id, 'unlock')} style={btnStyle('var(--xanh-reu)')}>
                            Mở khóa
                          </button>
                        ) : (
                          <button onClick={() => handleAction(u.id, 'lock')} style={btnStyle('var(--do)')}>
                            Khóa
                          </button>
                        )}

                        <button onClick={() => handleAction(u.id, 'delete')} style={btnStyle('var(--muc-mo)')}>
                          Xóa
                        </button>
                      </>
                    )}
                  </div>
                </div>
              )
            })}
          </div>

          {/* PHÂN TRANG */}
          {totalPages > 1 && (
            <>
              <div style={{ display: 'flex', justifyContent: 'center', gap: '8px', marginTop: '32px', flexWrap: 'wrap' }}>
                <button onClick={() => setCurrentPage(p => Math.max(1, p - 1))} disabled={currentPage === 1} style={paginationBtnStyle(currentPage === 1)}>← Trước</button>
                {Array.from({ length: totalPages }, (_, i) => i + 1).map(p => (
                  <button key={p} onClick={() => setCurrentPage(p)} style={paginationNumStyle(currentPage === p)}>{p}</button>
                ))}
                <button onClick={() => setCurrentPage(p => Math.min(totalPages, p + 1))} disabled={currentPage === totalPages} style={paginationBtnStyle(currentPage === totalPages)}>Sau →</button>
              </div>
              <div style={{ textAlign: 'center', fontFamily: 'var(--mono)', fontSize: '11px', color: 'var(--muc-mo)', marginTop: '16px', marginBottom: '24px' }}>
                Trang {currentPage} / {totalPages} · Tổng {users.length} user
              </div>
            </>
          )}
        </>
      )}

      {/* ===== MODAL XEM HỒ SƠ ===== */}
      {profile && (
        <div style={{
          position: 'fixed', inset: 0, background: 'rgba(15,14,12,0.7)',
          display: 'flex', alignItems: 'center', justifyContent: 'center',
          zIndex: 99999, padding: '20px', overflowY: 'auto'
        }} onClick={() => setProfile(null)}>
          <div style={{
            background: 'var(--kem)', border: '1px solid var(--muc)',
            maxWidth: '900px', width: '100%', maxHeight: '90vh',
            overflowY: 'auto', padding: '48px', position: 'relative'
          }} onClick={(e) => e.stopPropagation()}>
            <button type="button" aria-label="Đóng hồ sơ" onClick={() => setProfile(null)} style={{
              position: 'absolute', top: '16px', right: '16px',
              width: '40px', height: '40px', background: 'transparent',
              border: '1px solid var(--muc)', color: 'var(--muc)',
              fontFamily: 'var(--mono)', fontSize: '18px', cursor: 'pointer',
              display: 'flex', alignItems: 'center', justifyContent: 'center'
            }}>✕</button>

            <h2 style={{
              fontFamily: 'var(--serif)', fontSize: '32px', fontWeight: 900,
              marginBottom: '8px', paddingRight: '48px'
            }}>
              {profile.isOwnerRequest ? 'Hồ sơ đăng ký chủ xe' : 'Hồ sơ xác thực'}
            </h2>
            <p style={{
              fontFamily: 'var(--mono)', fontSize: '11px', letterSpacing: '2px',
              color: 'var(--muc-mo)', marginBottom: '24px'
            }}>
              {ownerRequest?.fullName || profileUser.name} · {profileUser.phone}
            </p>

            {/* THÔNG TIN CÁ NHÂN */}
            <div style={{
              display: 'grid', gridTemplateColumns: '1fr 1fr',
              gap: '16px', marginBottom: '32px',
              padding: '20px', background: 'var(--kem-dam)',
              border: '1px solid rgba(15,14,12,0.15)'
            }}>
              <InfoRow label="Email" value={profileUser.email || '—'} />
              <InfoRow label="Vai trò" value={profileUser.role} />
              <InfoRow label="Địa chỉ" value={ownerRequest?.address || profileUser.address} />
              <InfoRow label="Ngày sinh" value={ownerRequest?.dateOfBirth || profileUser.dateOfBirth} />
              {profile.isOwnerRequest && (
                <InfoRow label="Trạng thái tài khoản" value={statusLabels.VERIFIED} />
              )}
              <InfoRow label="Xác thực thuê tự lái" value={statusLabels[profileUser.verificationStatus] || profileUser.verificationStatus} />
              {profile.isOwnerRequest ? (
                <InfoRow label="Ngày duyệt" value={formatDateTime(ownerRequest?.processedAt)} />
              ) : (
                <InfoRow label="Ngày tạo" value={formatDateTime(profileUser.createdAt)} />
              )}
            </div>

            {/* 5 ẢNH */}
            <h3 style={{
              fontFamily: 'var(--serif)', fontSize: '20px', fontWeight: 700,
              marginBottom: '16px'
            }}>
              Ảnh giấy tờ{!profile.loading && !profile.error && ` (${profileDocs.length})`}
            </h3>

            {profile.loading ? (
              <p style={{ fontFamily: 'var(--serif-2)', fontStyle: 'italic', color: 'var(--muc-mo)' }}>
                Đang tải hồ sơ...
              </p>
            ) : profile.error ? (
              <p role="alert" style={{ fontFamily: 'var(--serif-2)', color: 'var(--do)' }}>
                Không tải được hồ sơ. Vui lòng đóng và mở lại.
              </p>
            ) : profileDocs.length === 0 ? (
              <p style={{ fontFamily: 'var(--serif-2)', fontStyle: 'italic', color: 'var(--muc-mo)' }}>
                Chưa có ảnh giấy tờ.
              </p>
            ) : (
              <div style={{
                display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(180px, 1fr))',
                gap: '16px', marginBottom: '32px'
              }}>
                {profileDocs.map(doc => (
                  <a key={doc.id} href={doc.documentUrl} target="_blank" rel="noreferrer"
                    style={{ textDecoration: 'none', color: 'inherit' }}>
                    <div style={{
                      aspectRatio: '4/3', border: '1px solid rgba(15,14,12,0.2)',
                      background: `url(${doc.documentUrl}) center/cover`,
                      marginBottom: '8px', overflow: 'hidden'
                    }} />
                    <div style={{
                      fontFamily: 'var(--mono)', fontSize: '10px',
                      letterSpacing: '1px', color: 'var(--muc-mo)',
                      textAlign: 'center'
                    }}>
                      {docTypeLabels[doc.documentType] || doc.documentType}
                    </div>
                  </a>
                ))}
              </div>
            )}

            {/* ACTIONS */}
            {!profile.isOwnerRequest && profileUser.verificationStatus === 'PENDING' && (
              <div style={{
                display: 'flex', gap: '12px',
                paddingTop: '24px', borderTop: '1px solid rgba(15,14,12,0.15)'
              }}>
                <button onClick={() => handleApprove(profileUser)} style={{
                  flex: 1, padding: '16px', background: 'var(--xanh-reu)',
                  border: 'none', color: 'var(--kem)',
                  fontFamily: 'var(--mono)', fontSize: '11px',
                  letterSpacing: '2px', textTransform: 'uppercase', cursor: 'pointer'
                }}>
                  ✓ Duyệt hồ sơ
                </button>
                <button onClick={() => openRejectModal(profileUser)} style={{
                  flex: 1, padding: '16px', background: 'var(--do)',
                  border: 'none', color: 'var(--kem)',
                  fontFamily: 'var(--mono)', fontSize: '11px',
                  letterSpacing: '2px', textTransform: 'uppercase', cursor: 'pointer'
                }}>
                  ✕ Từ chối
                </button>
              </div>
            )}
          </div>
        </div>
      )}

      {/* ===== MODAL TỪ CHỐI ===== */}
      {rejectModal && rejectingUser && (
        <div style={{
          position: 'fixed', inset: 0, background: 'rgba(15,14,12,0.7)',
          display: 'flex', alignItems: 'center', justifyContent: 'center',
          zIndex: 99999, padding: '20px'
        }} onClick={() => setRejectModal(false)}>
          <div style={{
            background: 'var(--kem)', border: '1px solid var(--muc)',
            maxWidth: '500px', width: '100%', padding: '48px', position: 'relative'
          }} onClick={(e) => e.stopPropagation()}>
            <button type="button" onClick={() => setRejectModal(false)} style={{
              position: 'absolute', top: '16px', right: '16px',
              width: '40px', height: '40px', background: 'transparent',
              border: '1px solid var(--muc)', color: 'var(--muc)',
              fontFamily: 'var(--mono)', fontSize: '18px', cursor: 'pointer',
              display: 'flex', alignItems: 'center', justifyContent: 'center'
            }}>✕</button>

            <h2 style={{
              fontFamily: 'var(--serif)', fontSize: '28px', fontWeight: 900,
              marginBottom: '8px', paddingRight: '48px'
            }}>
              Từ chối hồ sơ.
            </h2>
            <p style={{
              fontFamily: 'var(--mono)', fontSize: '11px', letterSpacing: '2px',
              color: 'var(--muc-mo)', marginBottom: '24px'
            }}>
              {rejectingUser.name} · {rejectingUser.phone}
            </p>

            {rejectError && (
              <div style={{
                background: 'rgba(139,44,44,0.1)', border: '1px solid var(--do)',
                padding: '12px 16px', marginBottom: '20px',
                color: 'var(--do)', fontFamily: 'var(--serif-2)', fontStyle: 'italic'
              }}>
                {rejectError}
              </div>
            )}

            <form onSubmit={handleRejectSubmit}>
              <label style={{
                display: 'block', fontFamily: 'var(--mono)', fontSize: '10px',
                letterSpacing: '3px', textTransform: 'uppercase',
                color: 'var(--muc-mo)', marginBottom: '8px'
              }}>
                Lý do từ chối *
              </label>
              <textarea
                value={rejectReason}
                onChange={(e) => setRejectReason(e.target.value)}
                rows={4}
                maxLength={500}
                placeholder="Ví dụ: Ảnh GPLX bị mờ, không đọc được số..."
                style={{
                  width: '100%', padding: '14px', background: 'var(--kem-dam)',
                  border: '1px solid rgba(15,14,12,0.2)',
                  fontFamily: 'var(--serif-2)', fontSize: '16px',
                  resize: 'vertical', outline: 'none', boxSizing: 'border-box'
                }}
              />
              <div style={{
                textAlign: 'right', fontFamily: 'var(--mono)',
                fontSize: '10px', color: 'var(--muc-mo)', marginTop: '4px'
              }}>
                {rejectReason.length}/500
              </div>

              <div style={{ display: 'flex', gap: '12px', marginTop: '24px' }}>
                <button type="button" onClick={() => setRejectModal(false)} style={{
                  flex: 1, padding: '16px', background: 'transparent',
                  border: '1px solid var(--muc)', color: 'var(--muc)',
                  fontFamily: 'var(--mono)', fontSize: '11px',
                  letterSpacing: '2px', textTransform: 'uppercase', cursor: 'pointer'
                }}>
                  Hủy
                </button>
                <button type="submit" disabled={rejectSubmitting} style={{
                  flex: 2, padding: '16px', background: 'var(--do)',
                  border: 'none', color: 'var(--kem)',
                  fontFamily: 'var(--mono)', fontSize: '11px',
                  letterSpacing: '2px', textTransform: 'uppercase',
                  cursor: rejectSubmitting ? 'wait' : 'pointer'
                }}>
                  {rejectSubmitting ? 'Đang xử lý...' : 'Xác nhận từ chối'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  )
}

function StatCard({ label, value, color = 'var(--muc)' }) {
  return (
    <div style={{ background: 'var(--kem-dam)', border: '1px solid rgba(15,14,12,0.15)', padding: '20px' }}>
      <div style={{ fontFamily: 'var(--mono)', fontSize: '10px', letterSpacing: '2px', textTransform: 'uppercase', color: 'var(--muc-mo)', marginBottom: '8px' }}>{label}</div>
      <div style={{ fontFamily: 'var(--serif)', fontSize: '32px', fontWeight: 900, color }}>{value}</div>
    </div>
  )
}

function InfoRow({ label, value }) {
  return (
    <div>
      <div style={{
        fontFamily: 'var(--mono)', fontSize: '9px', letterSpacing: '1.5px',
        textTransform: 'uppercase', color: 'var(--muc-mo)', marginBottom: '4px'
      }}>
        {label}
      </div>
      <div style={{
        fontFamily: 'var(--serif-2)', fontSize: '16px', color: 'var(--muc)'
      }}>
        {value || '—'}
      </div>
    </div>
  )
}

function btnStyle(color) {
  return {
    padding: '6px 12px', background: 'transparent',
    border: `1px solid ${color}`, color,
    fontFamily: 'var(--mono)', fontSize: '10px', letterSpacing: '1px',
    textTransform: 'uppercase', cursor: 'pointer',
    transition: 'all 0.3s', whiteSpace: 'nowrap'
  }
}

function paginationBtnStyle(disabled) {
  return {
    padding: '8px 16px', background: 'transparent',
    border: '1px solid var(--muc)',
    color: disabled ? 'var(--muc-mo)' : 'var(--muc)',
    fontFamily: 'var(--mono)', fontSize: '11px', letterSpacing: '2px',
    textTransform: 'uppercase',
    cursor: disabled ? 'not-allowed' : 'pointer',
    opacity: disabled ? 0.4 : 1
  }
}

function paginationNumStyle(active) {
  return {
    padding: '8px 14px',
    background: active ? 'var(--muc)' : 'transparent',
    color: active ? 'var(--kem)' : 'var(--muc)',
    border: '1px solid var(--muc)',
    fontFamily: 'var(--mono)', fontSize: '11px',
    cursor: 'pointer', minWidth: '40px'
  }
}
