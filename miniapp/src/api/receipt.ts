import { http } from '@/utils/request'
import type { Receipt } from '@/types'

/** 电子收据详情 */
export function getReceipt(id: number | string) {
  return http.get<Receipt>(`/receipts/${id}`)
}
