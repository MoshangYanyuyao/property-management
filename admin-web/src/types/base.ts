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
  parkingCount?: number
  ownerNames?: string
}

export interface HouseOwner {
  ownerId: number
  ownerName: string
  /** 完整手机号，仅管理员可见 */
  phone?: string | null
  /** 脱敏手机号 */
  maskedPhone?: string | null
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
  remark?: string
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

export interface Parking {
  id: number
  houseId: number
  houseNo: string
  communityName: string
  ownerId: number | null
  ownerName: string | null
  ownerPhoneMasked: string | null
  spaceNo: string
  parkingType: string
  parkingTypeLabel: string
  monthlyFee: number
  status: string
  statusLabel: string
  remark: string | null
  createdAt: string
}

export interface ParkingForm {
  houseId: number | null
  spaceNo: string
  parkingType: string
  monthlyFee: number | null
  status: string
  remark: string
}

export interface ParkingQuery {
  keyword?: string
  status?: string
  houseId?: number
  page: number
  size: number
}
