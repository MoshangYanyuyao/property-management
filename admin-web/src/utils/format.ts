/** 统一的格式化工具：时间 yyyy-MM-dd HH:mm:ss、金额两位小数加 ¥ */

const pad = (value: number): string => (value < 10 ? `0${value}` : `${value}`)

export function formatDateTime(value?: string | number | Date | null): string {
  if (value === null || value === undefined || value === '') return '-'
  if (value instanceof Date) {
    return `${value.getFullYear()}-${pad(value.getMonth() + 1)}-${pad(value.getDate())} ${pad(
      value.getHours()
    )}:${pad(value.getMinutes())}:${pad(value.getSeconds())}`
  }
  if (typeof value === 'number') {
    return formatDateTime(new Date(value))
  }
  const text = String(value).trim()
  const matched = text.match(
    /^(\d{4})-(\d{1,2})-(\d{1,2})(?:[ T](\d{1,2}):(\d{1,2})(?::(\d{1,2}))?)?/
  )
  if (matched) {
    const [, year, month, day, hour, minute, second] = matched
    return `${year}-${pad(Number(month))}-${pad(Number(day))} ${pad(Number(hour ?? 0))}:${pad(
      Number(minute ?? 0)
    )}:${pad(Number(second ?? 0))}`
  }
  const date = new Date(text)
  return Number.isNaN(date.getTime()) ? text : formatDateTime(date)
}

export function formatDate(value?: string | number | Date | null): string {
  const text = formatDateTime(value)
  return text === '-' ? '-' : text.slice(0, 10)
}

export function formatDateTimeShort(value?: string | number | Date | null): string {
  const text = formatDateTime(value)
  if (text === '-' || text.length < 16) return text
  return text.slice(0, 16)
}

/** 纯数字金额格式化，保留两位小数并加千分位 */
export function formatAmount(value?: number | string | null): string {
  const num = typeof value === 'string' ? Number(value) : value
  if (num === null || num === undefined || Number.isNaN(num)) return '0.00'
  const fixed = Number(num).toFixed(2)
  const negative = fixed.startsWith('-')
  const [integer, decimal] = (negative ? fixed.slice(1) : fixed).split('.')
  const grouped = integer.replace(/\B(?=(\d{3})+(?!\d))/g, ',')
  return `${negative ? '-' : ''}${grouped}.${decimal}`
}

/** 金额展示：¥1,234.56 */
export function formatMoney(value?: number | string | null): string {
  return `¥${formatAmount(value)}`
}

export function toNumber(value?: number | string | null, fallback = 0): number {
  const num = typeof value === 'string' ? Number(value) : value
  return num === null || num === undefined || Number.isNaN(num) ? fallback : Number(num)
}

export function formatPercent(value?: number | null, digits = 1): string {
  if (value === null || value === undefined || Number.isNaN(Number(value))) return '0%'
  return `${Number(value).toFixed(digits)}%`
}

/** 当前时间字符串，用于表单默认值 */
export function nowDateTime(): string {
  return formatDateTime(new Date())
}

export function todayDate(): string {
  return formatDate(new Date())
}

/** 当前账期 yyyy-MM */
export function currentPeriod(): string {
  const now = new Date()
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}`
}

/** 近 n 天日期区间 [start, end]，格式 yyyy-MM-dd */
export function recentDaysRange(days: number): [string, string] {
  const end = new Date()
  const start = new Date()
  start.setDate(end.getDate() - (days - 1))
  return [formatDate(start), formatDate(end)]
}

/** 文件访问地址补全（后端返回 /uploads/xxx） */
export function resolveFileUrl(url?: string): string {
  if (!url) return ''
  return url.startsWith('http') ? url : url
}
