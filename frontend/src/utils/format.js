export const formatPrice = (price) => {
  if (!price) return '0'
  return new Intl.NumberFormat('vi-VN').format(price)
}

export const formatDate = (dateStr) => {
  if (!dateStr) return ''
  return new Date(dateStr).toLocaleDateString('vi-VN', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric'
  })
}

export const formatDateTime = (dateStr) => {
  if (!dateStr) return ''
  return new Date(dateStr).toLocaleString('vi-VN', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
}

// Số ngày thuê, khớp PricingService.calculateRentalDays: bỏ phần lẻ dưới 1 giờ rồi mới làm tròn lên theo ngày, tối thiểu 1
export const daysBetween = (start, end) => {
  if (!start || !end) return 0
  const hours = Math.floor((new Date(end) - new Date(start)) / (1000 * 60 * 60))
  return Math.max(1, Math.ceil(hours / 24))
}