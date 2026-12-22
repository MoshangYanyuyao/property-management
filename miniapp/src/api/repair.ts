import { http } from '@/utils/request'
import type { PageResult, RepairCreateParams, RepairOrder, RepairOrderDetail } from '@/types'

export interface RepairQuery {
  status?: string
  page?: number
  size?: number
}

/** 提交报修工单 */
export function createRepairOrder(payload: RepairCreateParams) {
  return http.post<RepairOrder>('/repair-orders', payload, {
    loading: true,
    loadingText: '提交中'
  })
}

/** 我的工单分页列表 */
export function getRepairOrders(params: RepairQuery) {
  return http.get<PageResult<RepairOrder>>('/repair-orders', params as Record<string, any>)
}

/** 工单详情（含处理记录、费用、图片） */
export function getRepairOrderDetail(id: number | string) {
  return http.get<RepairOrderDetail>(`/repair-orders/${id}`)
}

/** 工单验收 + 评价 */
export function acceptRepairOrder(
  id: number | string,
  payload: { accepted: boolean; rating: number; comment: string }
) {
  return http.post<Record<string, any>>(`/repair-orders/${id}/accept`, payload, {
    loading: true,
    loadingText: '提交中'
  })
}
