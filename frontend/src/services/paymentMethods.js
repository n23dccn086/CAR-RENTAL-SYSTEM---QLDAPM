import { useEffect, useState } from 'react'
import { getPublicConfigs } from './publicConfigService'

const METHODS = [
  { id: 'MOMO', name: 'Momo', desc: 'Ví điện tử' },
  { id: 'ZALOPAY', name: 'ZaloPay', desc: 'Ví điện tử' },
  { id: 'VNPAY', name: 'VNPAY', desc: 'Cổng ngân hàng' },
  { id: 'BANKING', name: 'Thẻ ngân hàng', desc: 'Visa / Mastercard' },
]

/** Phương thức server đang nhận. Trước khi có cấu hình chỉ hiện MoMo, phương thức luôn dùng được. */
export function usePaymentMethods() {
  const [enabled, setEnabled] = useState(['MOMO'])

  useEffect(() => {
    getPublicConfigs().then((config) => {
      if (config.payment_methods) setEnabled(config.payment_methods.split(','))
    })
  }, [])

  return METHODS.filter((m) => enabled.includes(m.id))
}
