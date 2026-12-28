/**
 * Cho phần tử không phải <button> (thẻ chọn, dòng danh sách) dùng được bằng bàn phím:
 * Tab tới được, Enter hoặc Space để chọn. Dùng: <div {...clickable(() => ...)}>
 * Dòng có nút con bên trong thì truyền role 'group', vì nút không được lồng trong nút.
 */
export const clickable = (action, role = 'button') => ({
  role,
  tabIndex: 0,
  onClick: action,
  onKeyDown: (e) => {
    // Bỏ qua phím bấm trên nút con nằm trong dòng
    if (e.target === e.currentTarget && (e.key === 'Enter' || e.key === ' ')) {
      e.preventDefault()
      action()
    }
  },
})
