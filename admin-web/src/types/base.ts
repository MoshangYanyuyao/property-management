/** 基础资料相关类型 */
export interface Community {
  id: number
  name: string
  address: string
}

export interface Building {
  id: number
  communityId: number
  name: string
}

export type HouseStatus = 'VACANT' | 'OCCUPIED' | 'RENT' | string

export interface House {
  id: number
  communityId: number
  communityName?: string
  buildingId: number
  buildingName?: string
  houseNo: string
  unitNo: string
  floorNo: number | null
  roomNo: string
  area: number
  houseType: string
  status: HouseStatus
  statusLabel?: string
  parkingNo?: string
  ownerNames?: string
}

export interface HouseOwner {
  ownerId: number
  ownerName: string
  phone: string
  relation: string
  primaryFlag: number
}

export interface HouseDetail extends House {
  owners: HouseOwner[]
}

export interface HouseForm {
  communityId: number | null
  buildingId: number | null
  houseNo: string
  unitNo: string
  floorNo: number | null
  roomNo: string
  area: number | null
  houseType: string
  status: HouseStatus
  parkingNo: string
}

export interface HouseQuery {
  communityId?: number | null
  buildingId?: number | null
  keyword?: string
  status?: string
  page: number
  size: number
}

export interface OwnerHouseItem {
  houseId: number
  houseNo: string
  communityName?: string
  relation?: string
  primaryFlag?: number
  status?: string
}

export interface Owner {
  id: number
  name: string
  phone: string
  maskedPhone?: string
  idCardMasked?: string
  houseCount: number
  houses: OwnerHouseItem[]
  createdAt?: string
}

export interface OwnerForm {
  name: string
  phone: string
  idCard: string
  remark: string
}

export interface BindOwnerParams {
  ownerId: number
  houseId: number
  relation: string
  primaryFlag: number
}
