import { get, post, put } from '@/utils/request'
import type { PageResult } from '@/types/common'
import type {
  AcceptParams,
  AssignParams,
  ChangeStatusParams,
  FinishParams,
  RepairOrder,
  RepairOrderDetail,
  RepairQuery,
  RepairWorker
} from '@/types/repair'

export function fetchRepairOrders(params: RepairQuery): Promise<PageResult<RepairOrder>> {
  return get<PageResult<RepairOrder>>('/repair-orders', params as unknown as Record<string, unknown>)
}

export function fetchRepairOrderDetail(id: number): Promise<RepairOrderDetail> {
  return get<RepairOrderDetail>(`/repair-orders/${id}`)
}

export function fetchWorkers(): Promise<RepairWorker[]> {
  return get<RepairWorker[]>('/repair-orders/workers')
}

/** 后台代报修 */
export function createRepairOrder(data: Record<string, unknown>): Promise<number> {
  return post<number>('/repair-orders', data)
}

/** 受理派单 */
export function assignRepairOrder(id: number, data: AssignParams): Promise<void> {
  return put<void>(`/repair-orders/${id}/assign`, data)
}

/** 状态流转：转派/接单/开始处理/退回/驳回/取消 */
export function changeRepairStatus(id: number, data: ChangeStatusParams): Promise<void> {
  return put<void>(`/repair-orders/${id}/status`, data)
}

/** 提交完工（含费用） */
export function finishRepairOrder(id: number, data: FinishParams): Promise<void> {
  return post<void>(`/repair-orders/${id}/finish`, data)
}

/** 业主验收 */
export function acceptRepairOrder(id: number, data: AcceptParams): Promise<void> {
  return post<void>(`/repair-orders/${id}/accept`, data)
}

/** 财务确认费用并入账单 */
export function confirmRepairFee(id: number, remark: string): Promise<void> {
  return post<void>(`/repair-orders/${id}/fee`, { remark })
}
