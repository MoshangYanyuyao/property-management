/**
 * 格式化工具：金额、日期、状态文案、手机号脱敏
 */

/** 金额格式化：1234.5 -> 1,234.50（可带 ¥） */
export function formatAmount(value?: number | string | null, withSymbol = false): string {
  const num = Number(value ?? 0)
  if (Number.isNaN(num)) {
    return withSymbol ? '¥0.00' : '0.00'
  }
  const fixed = Math.abs(num).toFixed(2)
  const [intPart, decimalPart] = fixed.split('.')
  const intWithComma = intPart.replace(/\B(?=(\d{3})+(?!\d))/g, ',')
  const sign = num < 0 ? '-' : ''
  const result = `${sign}${intWithComma}.${decimalPart}`
  return withSymbol ? `¥${result}` : result
}

/** 金额拆分，供 AmountText 使用 */
export function splitAmount(value?: number | string | null): { int: string; decimal: string } {
  const text = formatAmount(value)
  const [int, decimal = '00'] = text.split('.')
  return { int, decimal }
}

/** 日期格式化，支持任意可被 Date 解析的字符串；pattern 支持 YYYY-MM-DD HH:mm:ss */
export function formatDate(value?: string | number | Date | null, pattern = 'YYYY-MM-DD'): string {
  if (!value) return ''
  let date: Date
  if (typeof value === 'string') {
    // 兼容 iOS 不支持 "2026-06-01 10:00:00" 解析的问题
    date = new Date(value.replace(/-/g, '/'))
    if (!value.includes('-') && Number.isNaN(date.getTime())) {
      date = new Date(value)
    }
  } else {
    date = new Date(value)
  }
  if (Number.isNaN(date.getTime())) return String(value)

  const map: Record<string, string> = {
    YYYY: String(date.getFullYear()),
    MM: padZero(date.getMonth() + 1),
    DD: padZero(date.getDate()),
    HH: padZero(date.getHours()),
    mm: padZero(date.getMinutes()),
    ss: padZero(date.getSeconds())
  }
  return pattern.replace(/YYYY|MM|DD|HH|mm|ss/g, (key) => map[key])
}

function padZero(num: number): string {
  return num < 10 ? `0${num}` : String(num)
}

/** 相对时间：刚刚 / x分钟前 / x小时前 / MM-DD HH:mm */
export function formatTimeAgo(value?: string | null): string {
  if (!value) return ''
  const date = new Date(value.replace(/-/g, '/'))
  if (Number.isNaN(date.getTime())) return String(value)
  const diff = Date.now() - date.getTime()
  if (diff < 60 * 1000) return '刚刚'
  if (diff < 60 * 60 * 1000) return `${Math.floor(diff / (60 * 1000))}分钟前`
  if (diff < 24 * 60 * 60 * 1000) return `${Math.floor(diff / (60 * 60 * 1000))}小时前`
  if (diff < 7 * 24 * 60 * 60 * 1000) return `${Math.floor(diff / (24 * 60 * 60 * 1000))}天前`
  return formatDate(value, 'YYYY-MM-DD')
}

/** 账期格式化：2026-06 -> 2026年06月 */
export function formatPeriod(period?: string | null): string {
  if (!period) return '--'
  const matched = /^(\d{4})-(\d{1,2})$/.exec(period)
  if (matched) {
    return `${matched[1]}年${padZero(Number(matched[2]))}月`
  }
  return period
}

/** 手机号脱敏：138****8000 */
export function maskPhone(phone?: string | null): string {
  if (!phone) return '--'
  const text = String(phone)
  if (text.length < 7) return text
  return `${text.slice(0, 3)}****${text.slice(-4)}`
}

/** 账单状态文案（与后端 BillStatus 枚举一致） */
export const BILL_STATUS_TEXT: Record<string, string> = {
  UNPAID: '待缴费',
  PARTIAL: '部分缴费',
  PAID: '已缴费',
  VERIFIED: '已核销',
  REDUCED: '已减免',
  VOID: '已作废'
}

/** 工单状态文案（与后端 RepairStatus 枚举一致） */
export const REPAIR_STATUS_TEXT: Record<string, string> = {
  PENDING: '待受理',
  ASSIGNED: '已派单',
  ACCEPTED: '已接单',
  PROCESSING: '处理中',
  PENDING_ACCEPT: '待验收',
  COMPLETED: '已完成',
  REJECTED: '已驳回',
  CANCELLED: '已取消'
}

/** 紧急程度文案（与后端 Urgency 枚举一致） */
export const URGENCY_TEXT: Record<string, string> = {
  URGENT: '紧急',
  NORMAL: '普通'
}

/** 文案取不到时回退到后端给出的 label */
export function billStatusText(status?: string, label?: string): string {
  return (status && BILL_STATUS_TEXT[status]) || label || status || '--'
}

export function repairStatusText(status?: string, label?: string): string {
  return (status && REPAIR_STATUS_TEXT[status]) || label || status || '--'
}

export function urgencyText(urgency?: string, label?: string): string {
  return (urgency && URGENCY_TEXT[urgency]) || label || urgency || '--'
}

export type TagType = 'primary' | 'success' | 'warning' | 'danger' | 'info'

/** 账单状态 -> 标签色 */
export function billStatusTagType(status?: string): TagType {
  switch (status) {
    case 'PAID':
    case 'VERIFIED':
      return 'success'
    case 'PARTIAL':
      return 'warning'
    case 'UNPAID':
      return 'primary'
    case 'VOID':
    case 'REDUCED':
      return 'info'
    default:
      return 'info'
  }
}

/** 工单状态 -> 标签色 */
export function repairStatusTagType(status?: string): TagType {
  switch (status) {
    case 'COMPLETED':
      return 'success'
    case 'PENDING':
    case 'PENDING_ACCEPT':
      return 'warning'
    case 'ASSIGNED':
    case 'ACCEPTED':
    case 'PROCESSING':
      return 'primary'
    case 'REJECTED':
    case 'CANCELLED':
      return 'info'
    default:
      return 'info'
  }
}

/** 紧急程度 -> 标签色 */
export function urgencyTagType(urgency?: string): TagType {
  switch (urgency) {
    case 'URGENT':
      return 'danger'
    case 'NORMAL':
      return 'warning'
    default:
      return 'info'
  }
}

/** 拼接图片完整地址（后端返回 /uploads/xxx.png） */
export function resolveImageUrl(url?: string | null): string {
  if (!url) return ''
  if (/^(http|https|data:|blob:)/.test(url)) return url
  const origin = (import.meta.env && (import.meta.env.VITE_API_ORIGIN as string)) || 'http://localhost:8080'
  return `${origin.replace(/\/$/, '')}${url.startsWith('/') ? '' : '/'}${url}`
}
