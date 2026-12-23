/** 后端统一响应结构 */
export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
}

/** 分页返回结构 */
export interface PageResult<T> {
  total: number
  page: number
  size: number
  records: T[]
}

/** 分页请求参数 */
export interface PageQuery {
  page?: number
  size?: number
}

/** 当前用户信息 */
export interface UserInfo {
  id: number
  username: string
  realName: string
  phone: string
  roles: string[]
  permissions: string[]
  ownerId: number | null
}

/** 登录返回 */
export interface LoginResult {
  token: string
  user: UserInfo
}

/** 业主房屋 */
export interface House {
  houseId: number
  houseNo: string
  communityName: string
  area: number
  relation: string
  primaryFlag: boolean
}

/** 账单（列表项） */
export interface Bill {
  id: number
  billNo: string
  houseId: number
  houseNo: string
  feeItemName: string
  period: string
  receivableAmount: number
  paidAmount: number
  pendingAmount: number
  status: string
  statusLabel: string
  dueDate: string
}

/** 账单收费明细 */
export interface BillDetailItem {
  itemName: string
  sourceType: string
  sourceLabel: string
  sourceNo: string
  quantity: number
  unitPrice: number
  amount: number
  calcDesc: string
}

/** 账单缴费记录 */
export interface BillPayment {
  paymentId?: number
  paymentNo: string
  amount: number
  payMethodLabel: string
  payTime: string
  receiptId?: number | null
}

/** 账单详情 */
export interface BillDetail extends Bill {
  communityName?: string
  area?: number
  quantity?: number
  unitPrice?: number
  principalAmount?: number
  lateFee?: number
  discountAmount?: number
  overdueDays?: number
  repairOrderId?: number | null
  repairOrderNo?: string | null
  remark?: string
  details: BillDetailItem[]
  payments: BillPayment[]
}

/** 在线支付下单结果 */
export interface OnlinePaymentResult {
  paymentNo: string
  billNo: string
  amount: number
  payParams: Record<string, any>
}

/** 模拟支付回调结果 */
export interface MockCallbackResult {
  paymentNo: string
  payStatus: string
  billId: number
  billStatus: string
  receiptId: number
}

/** 电子收据 */
export interface Receipt {
  id: number
  receiptNo: string
  paymentNo: string
  ownerName: string
  houseNo: string
  feeItemName: string
  period: string
  amount: number
  amountCn: string
  payMethodLabel: string
  payee: string
  payTime: string
  printCount: number
}

/** 工单（列表项） */
export interface RepairOrder {
  id: number
  orderNo: string
  houseNo: string
  repairType: string
  repairTypeLabel?: string
  description: string
  urgency: string
  urgencyLabel: string
  status: string
  statusLabel: string
  createdAt: string
  assigneeName: string
  totalFee: number | null
  billNo: string | null
}

/** 工单处理记录 */
export interface RepairLog {
  action: string
  fromStatus: string
  toStatus: string
  operatorName: string
  remark: string
  createdAt: string
}

/** 工单费用 */
export interface RepairFee {
  materialFee: number
  laborFee: number
  otherFee: number
  totalFee: number
  itemDesc: string
  /** 0 未确认 / 1 已确认 */
  confirmed: number | boolean
  confirmName?: string
}

/** 工单附件 */
export interface RepairAttachment {
  id?: number
  fileUrl: string
  fileType?: string
}

/** 工单详情 */
export interface RepairOrderDetail extends RepairOrder {
  images?: string[]
  attachments?: RepairAttachment[]
  logs: RepairLog[]
  fee: RepairFee | null
  billStatus?: string | null
  canAccept: boolean
  rating: number | null
  acceptComment?: string | null
  contactName?: string
  contactPhone?: string
  expectTime?: string
  finishTime?: string
}

/** 消息通知 */
export interface Notice {
  id: number
  title: string
  content: string
  type: string
  typeLabel?: string
  /** 0 未读 / 1 已读 */
  readFlag: number | boolean
  createdAt: string
}

/** 提交报修参数 */
export interface RepairCreateParams {
  houseId: number
  repairType: string
  description: string
  urgency: string
  contactName: string
  contactPhone: string
  /** 期望上门时间 yyyy-MM-dd HH:mm:ss，未选择时传 null */
  expectTime: string | null
  images: string[]
}
