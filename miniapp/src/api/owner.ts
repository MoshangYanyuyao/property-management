import { http } from '@/utils/request'
import type { House } from '@/types'

/** 当前业主名下的房屋列表 */
export function getMyHouses() {
  return http.get<House[]>('/owners/mine/houses')
}

/** 业主自助绑定房屋 */
export function selfBindHouse(payload: { houseNo: string; name: string; phone: string }) {
  return http.post<House | Record<string, any>>('/owners/self-bind', payload, {
    loading: true,
    loadingText: '绑定中'
  })
}
