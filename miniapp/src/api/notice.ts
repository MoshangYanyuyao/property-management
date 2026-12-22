import { http } from '@/utils/request'
import type { Notice, PageResult } from '@/types'

export interface NoticeQuery {
  unreadOnly?: boolean
  page?: number
  size?: number
}

/** 消息通知分页列表 */
export function getNotices(params: NoticeQuery) {
  return http.get<PageResult<Notice>>('/notices', params as Record<string, any>)
}

/** 标记单条通知已读 */
export function readNotice(id: number) {
  return http.post<void>(`/notices/${id}/read`, undefined, { showError: false })
}

/** 未读通知数量（兼容后端返回数字或 { count } 结构） */
export async function getUnreadCount(): Promise<number> {
  const data = await http.get<any>('/notices/unread-count', undefined, { showError: false })
  if (typeof data === 'number') return data
  if (data && typeof data === 'object') {
    return Number(data.count ?? data.unreadCount ?? data.total ?? 0) || 0
  }
  return Number(data) || 0
}
