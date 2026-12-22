/** 报修工单 */
export interface RepairOrder {
  id: number
  orderNo: string
  houseId: number
  houseNo: string
  ownerName: string
  maskedPhone: string
  repairType: string
  description: string
  urgency: string
  urgencyLabel: string
  status: string
  statusLabel: string
  assigneeId?: number | null
  assigneeName?: string
  createdAt: string
  finishTime?: string
  totalFee?: number
  feeConfirmed?: number | boolean
  billId?: number | null
  billNo?: string
  rating?: number
}

export interface RepairLog {
  action: string
  fromStatus: string
  toStatus: string
  operatorName: string
  remark: string
  createdAt: string
}

export interface RepairFee {
  materialFee: number
  laborFee: number
  otherFee: number
  totalFee: number
  itemDesc: string
  confirmed: number | boolean
  confirmName?: string
  confirmAt?: string
}

export interface RepairAttachment {
  id: number
  fileUrl: string
  fileType: string
}

export interface RepairOrderDetail extends RepairOrder {
  contactName: string
  contactPhone: string
  expectTime?: string
  images: string[]
  dispatchRemark?: string
  rejectReason?: string
  acceptComment?: string
  billStatus?: string
  logs: RepairLog[]
  fee?: RepairFee | null
  attachments: RepairAttachment[]
}

export interface RepairQuery {
  status?: string
  urgency?: string
  repairType?: string
  assigneeId?: number | null
  houseId?: number | null
  keyword?: string
  start?: string
  end?: string
  page: number
  size: number
}

export interface RepairWorker {
  id: number
  name: string
  phone: string
  external: number | boolean
}

export interface AssignParams {
  assigneeId: number
  dispatchRemark: string
}

export interface ChangeStatusParams {
  status: string
  remark?: string
  assigneeId?: number
}

export interface FinishParams {
  materialFee: number
  laborFee: number
  otherFee: number
  itemDesc: string
  remark: string
  images: string[]
}

export interface AcceptParams {
  accepted: boolean
  rating: number
  comment: string
}
