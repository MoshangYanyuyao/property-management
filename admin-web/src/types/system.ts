/** 统计、日志、用户与权限 */
export interface MonthTrendItem {
  period: string
  receivable: number
  received: number
}

export interface StatusDistributionItem {
  key: string
  label: string
  count: number
}

export interface PayMethodDistributionItem {
  key: string
  label: string
  amount: number
  count: number
}

export interface RepairTypeDistributionItem {
  key: string
  label: string
  count: number
}

export interface DashboardSummary {
  /** ADMIN 经营总览 / FINANCE 财务 / SERVICE 客服前台 / REPAIR 维修工 */
  scope: 'ADMIN' | 'FINANCE' | 'SERVICE' | 'REPAIR'
  receivableTotal: number
  receivedTotal: number
  pendingTotal: number
  arrearsTotal: number
  arrearsCount: number
  todayReceived: number
  todayPaymentCount: number
  billCount: number
  pendingOrderCount: number
  urgentOrderCount: number
  completedOrderCount: number
  completionRate: number
  myTodayReceived: number
  myTodayPaymentCount: number
  myMonthReceived: number
  myPaymentCount: number
  myReceiptCount: number
  pendingDispatchCount: number
  pendingAcceptCount: number
  myOrderCount: number
  myPendingOrderCount: number
  myCompletedOrderCount: number
  myIncomeToday: number
  myIncomeWeek: number
  myIncomeMonth: number
  myIncomeYear: number
  monthTrend: MonthTrendItem[]
  myTrend: MonthTrendItem[]
  billStatusDistribution: StatusDistributionItem[]
  payMethodDistribution: PayMethodDistributionItem[]
  repairTypeDistribution: RepairTypeDistributionItem[]
  myOrderStatusDistribution: StatusDistributionItem[]
}

export interface PaymentStatistics {
  totalAmount: number
  onlineAmount: number
  cashAmount: number
  otherAmount: number
  refundAmount: number
  paymentCount: number
  dailyTrend: { date: string; amount: number; count: number }[]
  methodRows: { method: string; label: string; amount: number; count: number }[]
  operatorRows: { operatorName: string; amount: number; count: number }[]
}

export interface RepairStatistics {
  total: number
  urgentCount: number
  completedCount: number
  completionRate: number
  avgHandleHours: number
  statusRows: { status: string; label: string; count: number }[]
  typeRows: { repairType: string; count: number }[]
  assigneeRows: { assigneeName: string; count: number; completedCount: number; avgHandleHours: number }[]
}

export interface ReconcileStatistics {
  receivableAmount: number
  receivedAmount: number
  pendingAmount: number
  onlineAmount: number
  cashAmount: number
  otherAmount: number
  refundAmount: number
  verifiedAmount: number
  discountAmount: number
  lateFeeAmount: number
}

export interface OperationLog {
  id: number
  username: string
  roleName: string
  httpMethod: string
  uri: string
  operationType: string
  paramDigest: string
  result: string
  errorMsg: string
  ip: string
  traceId: string
  costMs: number
  createdAt: string
}

export interface LogQuery {
  username?: string
  uri?: string
  result?: string
  start?: string
  end?: string
  page: number
  size: number
}

export interface SysUser {
  id: number
  username: string
  realName: string
  phone: string
  status: number
  roleCodes?: string[]
  roleNames?: string
}

export interface SysUserForm {
  username: string
  password: string
  realName: string
  phone: string
  roleCodes: string[]
  status?: number
}

export interface Role {
  id: number
  code: string
  name: string
  remark: string
  permissionIds: number[]
}

export interface PermissionItem {
  id: number
  code: string
  name: string
  type: string
  parentId: number | null
  path: string
  sortNo: number
}

export interface Notice {
  id: number
  title: string
  content: string
  readFlag?: number | boolean
  createdAt: string
}
