import { del, get, post, put } from '@/utils/request'
import type { PageResult } from '@/types/common'
import type { Parking, ParkingForm, ParkingQuery } from '@/types/base'

export function fetchParkingSpaces(params: ParkingQuery): Promise<PageResult<Parking>> {
  return get<PageResult<Parking>>('/parking-spaces', params as unknown as Record<string, unknown>)
}

export function createParkingSpace(data: ParkingForm): Promise<void> {
  return post<void>('/parking-spaces', data)
}

export function updateParkingSpace(id: number, data: ParkingForm): Promise<void> {
  return put<void>(`/parking-spaces/${id}`, data)
}

export function deleteParkingSpace(id: number): Promise<void> {
  return del<void>(`/parking-spaces/${id}`)
}
