import { download, get, post, put } from '@/utils/request'
import type { PageResult } from '@/types/common'
import type {
  AdjustBillParams,
  Bill,
  BillDetail,
  BillQuery,
  FeeItem,
  FeeItemForm,
  FeeRule,
  FeeRuleForm,
  GenerateBillParams,
  GenerateBillResult
} from '@/types/fee'
import { formatDate } from '@/utils/format'

export function fetchFeeItems(params?: {
  keyword?: string
  status?: string | number
}): Promise<FeeItem[]> {
  return get<FeeItem[]>('/fee-items', params as Record<string, unknown> | undefined)
}

export function createFeeItem(data: FeeItemForm): Promise<void> {
  return post<void>('/fee-items', data)
}

export function updateFeeItem(id: number, data: FeeItemForm): Promise<void> {
  return put<void>(`/fee-items/${id}`, data)
}

export function fetchFeeRules(params?: { feeItemId?: number | null }): Promise<FeeRule[]> {
  return get<FeeRule[]>('/fee-rules', params as Record<string, unknown> | undefined)
}

export function createFeeRule(data: FeeRuleForm): Promise<void> {
  return post<void>('/fee-rules', data)
}

export function updateFeeRule(id: number, data: FeeRuleForm): Promise<void> {
  return put<void>(`/fee-rules/${id}`, data)
}

export function generateBills(data: GenerateBillParams): Promise<GenerateBillResult> {
  return post<GenerateBillResult>('/bills/generate', data)
}

export function fetchBills(params: BillQuery): Promise<PageResult<Bill>> {
  return get<PageResult<Bill>>('/bills', params as unknown as Record<string, unknown>)
}

export function fetchBillDetail(id: number): Promise<BillDetail> {
  return get<BillDetail>(`/bills/${id}`)
}

export function adjustBill(id: number, data: AdjustBillParams): Promise<void> {
  return put<void>(`/bills/${id}/adjust`, data)
}

export function voidBill(id: number, reason: string): Promise<void> {
  return post<void>(`/bills/${id}/void`, { reason })
}

export function fetchArrears(params: {
  communityId?: number | null
  period?: string
  page: number
  size: number
}): Promise<PageResult<Bill>> {
  return get<PageResult<Bill>>('/bills/arrears', params as unknown as Record<string, unknown>)
}

/** 导出账单明细 CSV */
export function exportBills(params: {
  period?: string
  status?: string
  communityId?: number | null
}): Promise<void> {
  return download('/bills/export', params as Record<string, unknown>, `账单明细_${formatDate(new Date())}.csv`)
}
