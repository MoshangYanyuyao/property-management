import { http } from '@/utils/request'
import type { Bill, BillDetail, PageResult } from '@/types'

export interface BillQuery {
  status?: string
  period?: string
  page?: number
  size?: number
}

/** 业主账单分页列表（后端按当前登录业主过滤房屋） */
export function getBillList(params: BillQuery) {
  return http.get<PageResult<Bill>>('/bills', params as Record<string, any>)
}

/** 账单详情（含收费明细与缴费记录） */
export function getBillDetail(id: number | string) {
  return http.get<BillDetail>(`/bills/${id}`)
}
