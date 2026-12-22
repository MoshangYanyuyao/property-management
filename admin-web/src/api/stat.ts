import { get, post } from '@/utils/request'
import type {
  DashboardSummary,
  Notice,
  PaymentStatistics,
  ReconcileStatistics,
  RepairStatistics
} from '@/types/system'
import type { PageResult } from '@/types/common'

export function fetchDashboardSummary(): Promise<DashboardSummary> {
  return get<DashboardSummary>('/dashboard/summary')
}

export function fetchPaymentStatistics(params: {
  start?: string
  end?: string
}): Promise<PaymentStatistics> {
  return get<PaymentStatistics>('/statistics/payment', params as Record<string, unknown>)
}

export function fetchRepairStatistics(params: {
  start?: string
  end?: string
}): Promise<RepairStatistics> {
  return get<RepairStatistics>('/statistics/repair', params as Record<string, unknown>)
}

export function fetchReconcileStatistics(params: {
  start?: string
  end?: string
}): Promise<ReconcileStatistics> {
  return get<ReconcileStatistics>('/statistics/reconcile', params as Record<string, unknown>)
}

export function fetchNotices(params: {
  unreadOnly?: boolean
  page: number
  size: number
}): Promise<PageResult<Notice>> {
  return get<PageResult<Notice>>('/notices', params as unknown as Record<string, unknown>)
}

export function readNotice(id: number): Promise<void> {
  return post<void>(`/notices/${id}/read`)
}

export function fetchUnreadNoticeCount(): Promise<number> {
  return get<number>('/notices/unread-count')
}
