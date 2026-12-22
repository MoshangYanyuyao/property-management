/** 收费项目 / 计费规则 / 账单 / 缴费 / 收据 */
export type CalcMode = 'FIXED' | 'BY_AREA' | 'BY_PARKING' | 'BY_WORK_ORDER' | 'LADDER'

export interface FeeItem {
  id: number
  code: string
  name: string
  calcMode: CalcMode
  calcModeLabel?: string
  unitPrice: number
  unit: string
  cycle: string
  ladderRule?: string
  lateFeeRate?: number
  status: number
  remark?: string
}

export type FeeItemForm = Omit<FeeItem, 'id' | 'calcModeLabel'>

export interface FeeRule {
  id: number
  feeItemId: number
  feeItemName?: string
  communityId: number | null
  buildingId: number | null
  calcMode: CalcMode
  unitPrice: number
  cycle: string
  ladderRule?: string
  lateFeeRate?: number
  effectiveDate?: string
  status: number
}

export type FeeRuleForm = Omit<FeeRule, 'id' | 'feeItemName'>

export interface BillDetailItem {
  id: number
  itemName: string
  sourceType: string
  sourceLabel: string
  sourceId: number
  sourceNo: string
  quantity: number
  unitPrice: number
  amount: number
  calcDesc: string
}

export interface BillPaymentItem {
  paymentNo: string
  amount: number
  payMethod: string
  payMethodLabel: string
  payTime: string
}

export interface Bill {
  id: number
  billNo: string
  houseId: number
  houseNo: string
  communityName: string
  buildingName: string
  ownerId: number
  ownerName: string
  maskedPhone: string
  feeItemId: number
  feeItemName: string
  period: string
  area: number
  quantity: number
  unitPrice: number
  principalAmount: number
  lateFee: number
  discountAmount: number
  receivableAmount: number
  paidAmount: number
  pendingAmount: number
  status: string
  statusLabel: string
  dueDate: string
  generatedAt: string
  generateType: string
  repairOrderId?: number
  repairOrderNo?: string
  remark?: string
  overdueDays?: number
}

export interface BillDetail extends Bill {
  details: BillDetailItem[]
  payments: BillPaymentItem[]
}

export interface BillQuery {
  period?: string
  houseId?: number | null
  ownerId?: number | null
  feeItemId?: number | null
  status?: string
  keyword?: string
  start?: string
  end?: string
  page: number
  size: number
}

export interface GenerateBillParams {
  period: string
  feeItemIds: number[]
  communityId?: number | null
}

export interface GenerateBillResult {
  generatedCount: number
  skippedCount: number
  totalAmount: number
}

export interface AdjustBillParams {
  discountAmount: number
  lateFee: number
  reason: string
}

export interface Payment {
  id: number
  paymentNo: string
  billId: number
  billNo: string
  houseNo: string
  ownerName: string
  amount: number
  payMethod: string
  payMethodLabel: string
  payStatus: string
  payStatusLabel: string
  payTime: string
  payerName: string
  operatorName: string
  remark: string
  receiptId?: number | null
  refundedAmount: number
}

export interface PaymentQuery {
  start?: string
  end?: string
  houseId?: number | null
  payMethod?: string
  payStatus?: string
  keyword?: string
  page: number
  size: number
}

export interface CashPaymentParams {
  billId: number
  amount: number
  payTime: string
  payerName: string
  remark?: string
}

export interface CashPaymentResult {
  paymentNo: string
  receiptId: number
}

export interface Receipt {
  id: number
  receiptNo: string
  paymentNo: string
  billId: number
  billNo: string
  ownerName: string
  houseNo: string
  feeItemName: string
  period: string
  amount: number
  amountCn: string
  payMethod: string
  payMethodLabel: string
  payee: string
  payTime: string
  printCount: number
  lastPrintAt: string
  lastPrintName: string
}

export interface ReceiptQuery {
  keyword?: string
  start?: string
  end?: string
  page: number
  size: number
}
