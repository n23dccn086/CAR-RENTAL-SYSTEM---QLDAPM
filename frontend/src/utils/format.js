export const formatPrice = (price) => {
  if (!price) return '0'
  return new Intl.NumberFormat('vi-VN').format(price)
}

/**
 * Đọc mốc thời gian do SERVER sinh ra (createdAt, cancelledAt, processedAt...): backend lưu UTC và trả về không kèm 'Z',
 * nên new Date() trực tiếp sẽ hiển thị sớm 7 tiếng.
 * KHÔNG dùng cho startDate / endDate / actualReturnDate — các giá trị đó là giờ VN do người dùng nhập.
 */
export const parseServerTime = (d) => {
  if (typeof d === 'string' && !d.endsWith('Z') && !/[+-]\d{2}:\d{2}$/.test(d)) {
    return new Date(d + 'Z')
  }
  return new Date(d)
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

export const daysBetween = (start, end) => {
  if (!start || !end) return 0
  return Math.max(1, Math.ceil((new Date(end) - new Date(start)) / (1000 * 60 * 60 * 24)))
}