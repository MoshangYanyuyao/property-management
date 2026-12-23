/** 字典与选项（后端已返回 *Label 时优先使用后端文案） */

export interface Option {
  label: string
  value: string
  type?: 'success' | 'warning' | 'danger' | 'info' | 'primary'
}

export const houseStatusOptions: Option[] = [
  { label: '空置', value: 'VACANT', type: 'info' },
  { label: '自住', value: 'SELF', type: 'success' },
  { label: '出租', value: 'RENT', type: 'warning' }
]

export const billStatusOptions: Option[] = [
  { label: '未缴', value: 'UNPAID', type: 'danger' },
  { label: '部分缴纳', value: 'PARTIAL', type: 'warning' },
  { label: '已缴清', value: 'PAID', type: 'success' },
  { label: '已作废', value: 'VOID', type: 'info' }
]

export const generateTypeOptions: Option[] = [
  { label: '自动出账', value: 'AUTO', type: 'info' },
  { label: '手工出账', value: 'MANUAL', type: 'primary' },
  { label: '工单生成', value: 'REPAIR', type: 'warning' }
]

export const calcModeOptions: Option[] = [
  { label: '固定金额', value: 'FIXED', type: 'primary' },
  { label: '按面积', value: 'BY_AREA', type: 'success' },
  { label: '按车位', value: 'BY_PARKING', type: 'warning' },
  { label: '按工单', value: 'BY_WORK_ORDER', type: 'danger' },
  { label: '阶梯计价', value: 'LADDER', type: 'info' }
]

/** 通用启用/停用状态 */
export const enableStatusOptions: Option[] = [
  { label: '启用', value: 'ENABLED', type: 'success' },
  { label: '停用', value: 'DISABLED', type: 'info' }
]

/**
 * 把阶梯规则 JSON 解析为中文摘要，例如：
 * [{"min":0,"max":100,"price":2.5},{"min":100,"max":null,"price":3.6}]
 * => "0~100：2.50 元/单位；100 以上：3.60 元/单位"
 */
export function formatLadderRule(rule?: string | null): string {
  if (!rule) return '-'
  try {
    const tiers = JSON.parse(rule) as Array<{ min?: number; max?: number | null; price?: number }>
    if (!Array.isArray(tiers) || tiers.length === 0) return '-'
    return tiers
      .map((t, idx) => {
        const min = t.min ?? 0
        const max = t.max
        const price = t.price ?? 0
        const range =
          max === null || max === undefined
            ? `${min} 以上`
            : idx === 0 && min === 0
              ? `0~${max}`
              : `${min}~${max}`
        return `${range}：${Number(price).toFixed(2)} 元/单位`
      })
      .join('；')
  } catch {
    return rule
  }
}

export const cycleOptions: Option[] = [
  { label: '每月', value: 'MONTH' },
  { label: '每季', value: 'QUARTER' },
  { label: '每年', value: 'YEAR' },
  { label: '按次', value: 'ONCE' }
]

export const payMethodOptions: Option[] = [
  { label: '现金', value: 'CASH', type: 'warning' },
  { label: '微信', value: 'WECHAT', type: 'success' },
  { label: '支付宝', value: 'ALIPAY', type: 'primary' },
  { label: '银行转账', value: 'BANK', type: 'info' },
  { label: '其他', value: 'OTHER', type: 'info' }
]

export const payStatusOptions: Option[] = [
  { label: '待支付', value: 'PENDING', type: 'warning' },
  { label: '支付成功', value: 'SUCCESS', type: 'success' },
  { label: '已退款', value: 'REFUNDED', type: 'danger' },
  { label: '部分退款', value: 'PARTIAL_REFUND', type: 'warning' },
  { label: '支付失败', value: 'FAILED', type: 'info' }
]

export const repairStatusOptions: Option[] = [
  { label: '待受理', value: 'PENDING', type: 'danger' },
  { label: '已派单', value: 'ASSIGNED', type: 'warning' },
  { label: '已接单', value: 'ACCEPTED', type: 'primary' },
  { label: '处理中', value: 'PROCESSING', type: 'primary' },
  { label: '已完成', value: 'FINISHED', type: 'success' },
  { label: '已驳回', value: 'REJECTED', type: 'info' },
  { label: '已取消', value: 'CANCELLED', type: 'info' }
]

export const urgencyOptions: Option[] = [
  { label: '普通', value: 'NORMAL', type: 'info' },
  { label: '紧急', value: 'URGENT', type: 'danger' }
]

export const houseTypeOptions: string[] = [
  '一室一厅',
  '两室一厅',
  '两室两厅',
  '三室一厅',
  '三室两厅',
  '四室两厅',
  '复式',
  '别墅'
]

export const repairTypeOptions: Option[] = [
  { label: '水电维修', value: 'WATER_ELECTRIC' },
  { label: '管道疏通', value: 'PIPELINE' },
  { label: '门窗五金', value: 'DOOR_WINDOW' },
  { label: '家电设备', value: 'APPLIANCE' },
  { label: '电梯故障', value: 'ELEVATOR' },
  { label: '公共区域', value: 'PUBLIC_AREA' },
  { label: '卫生保洁', value: 'CLEANING' },
  { label: '其他', value: 'OTHER' }
]

export const relationOptions: Option[] = [
  { label: '业主本人', value: 'OWNER' },
  { label: '家属', value: 'FAMILY' },
  { label: '租客', value: 'TENANT' },
  { label: '其他', value: 'OTHER' }
]

export const logResultOptions: Option[] = [
  { label: '成功', value: 'SUCCESS', type: 'success' },
  { label: '失败', value: 'FAIL', type: 'danger' }
]

export const roleOptions: Option[] = [
  { label: '系统管理员', value: 'ADMIN' },
  { label: '财务', value: 'FINANCE' },
  { label: '客服', value: 'SERVICE' },
  { label: '维修工', value: 'REPAIR' },
  { label: '业主', value: 'OWNER' }
]

export function labelOf(options: Option[], value?: string | null): string {
  if (value === null || value === undefined || value === '') return '-'
  return options.find((item) => item.value === value)?.label ?? String(value)
}

export function tagTypeOf(options: Option[], value?: string | null): Option['type'] {
  if (!value) return 'info'
  return options.find((item) => item.value === value)?.type ?? 'info'
}

export function isEmpty(value: unknown): boolean {
  return value === null || value === undefined || value === ''
}
