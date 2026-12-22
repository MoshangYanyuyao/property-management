import { del, get, post, put } from '@/utils/request'
import type { PageResult } from '@/types/common'
import type {
  BindOwnerParams,
  Building,
  Community,
  House,
  HouseDetail,
  HouseForm,
  HouseOwner,
  HouseQuery,
  Owner,
  OwnerForm,
  OwnerHouseItem
} from '@/types/base'

export function fetchCommunities(): Promise<Community[]> {
  return get<Community[]>('/communities')
}

export function fetchBuildings(communityId?: number | null): Promise<Building[]> {
  return get<Building[]>('/buildings', communityId ? { communityId } : undefined)
}

export function fetchHouses(params: HouseQuery): Promise<PageResult<House>> {
  return get<PageResult<House>>('/houses', params as unknown as Record<string, unknown>)
}

export function fetchHouseDetail(id: number): Promise<HouseDetail> {
  return get<HouseDetail>(`/houses/${id}`)
}

export function createHouse(data: HouseForm): Promise<void> {
  return post<void>('/houses', data)
}

export function updateHouse(id: number, data: HouseForm): Promise<void> {
  return put<void>(`/houses/${id}`, data)
}

export function deleteHouse(id: number): Promise<void> {
  return del<void>(`/houses/${id}`)
}

export function fetchOwners(params: {
  keyword?: string
  page: number
  size: number
}): Promise<PageResult<Owner>> {
  return get<PageResult<Owner>>('/owners', params)
}

export function createOwner(data: OwnerForm): Promise<void> {
  return post<void>('/owners', data)
}

export function updateOwner(id: number, data: OwnerForm): Promise<void> {
  return put<void>(`/owners/${id}`, data)
}

export function deleteOwner(id: number): Promise<void> {
  return del<void>(`/owners/${id}`)
}

export function bindOwnerHouse(data: BindOwnerParams): Promise<void> {
  return post<void>('/owners/bind', data)
}

export function unbindOwnerHouse(ownerId: number, houseId: number): Promise<void> {
  return del<void>(`/owners/${ownerId}/houses/${houseId}`)
}

export function fetchOwnerHouses(ownerId: number): Promise<OwnerHouseItem[]> {
  return get<OwnerHouseItem[]>(`/owners/${ownerId}/houses`)
}

export type { HouseOwner }
