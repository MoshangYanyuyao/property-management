import { get, post } from '@/utils/request'
import type { PageResult } from '@/types/common'
import type {
  CashPaymentParams,
  CashPaymentResult,
  Payment,
  PaymentQuery,
  Receipt,
  ReceiptQuery
} from '@/types/fee'

export function fetchPayments(params: PaymentQuery): Promise<PageResult<Payment>> {
  return get<PageResult<Payment>>('/payments', params as unknown as Record<string, unknown>)
}

/** 现金收款登记 */
export function createCashPayment(data: CashPaymentParams): Promise<CashPaymentResult> {
  return post<CashPaymentResult>('/payments/cash', data)
}

/** 线上支付下单（后台一般用不到，保留） */
export function createOnlinePayment(data: {
  billId: number
  amount: number
}): Promise<{ paymentNo: string; billNo: string; amount: number; payParams: Record<string, string> }> {
  return post('/payments/online', data)
}

export function refundPayment(id: number, data: { amount: number; reason: string }): Promise<void> {
  return post<void>(`/payments/${id}/refund`, data)
}

export function fetchReceipts(params: ReceiptQuery): Promise<PageResult<Receipt>> {
  return get<PageResult<Receipt>>('/receipts', params as unknown as Record<string, unknown>)
}

export function fetchReceiptDetail(id: number): Promise<Receipt> {
  return get<Receipt>(`/receipts/${id}`)
}

export function reprintReceipt(id: number): Promise<void> {
  return post<void>(`/receipts/${id}/reprint`)
}
