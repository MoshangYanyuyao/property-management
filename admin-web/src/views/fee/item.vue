<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2 class="page-header__title">收费项目</h2>
        <p class="page-header__desc">
          维护物业费、停车费、维修费等收费项目与计费方式，出账时按项目规则计算金额
        </p>
      </div>
    </div>

    <div class="pm-card filter-bar">
      <el-form :inline="true" @submit.prevent>
        <el-form-item label="关键字">
          <el-input
            v-model="keyword"
            placeholder="项目编码 / 名称"
            clearable
            style="width: 220px"
            @keyup.enter="loadData"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="status" placeholder="全部" clearable style="width: 140px">
            <el-option label="启用" value="ENABLED" />
            <el-option label="停用" value="DISABLED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="loadData">查询</el-button>
          <el-button :icon="RefreshRight" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="pm-card">
      <div class="table-toolbar">
        <div class="table-toolbar__left">
          <span class="text-muted">共 {{ rows.length }} 个收费项目</span>
        </div>
        <div class="table-toolbar__right">
          <el-button v-perm="'fee:save'" type="primary" :icon="Plus" @click="openCreate">新增项目</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="code" label="项目编码" min-width="130" />
        <el-table-column prop="name" label="项目名称" min-width="140" />
        <el-table-column label="计费方式" width="130">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(calcModeOptions, row.calcMode)" effect="plain">
              {{ labelOf(calcModeOptions, row.calcMode) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="单价" width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.unitPrice) }}</template>
        </el-table-column>
        <el-table-column prop="unit" label="计量单位" width="100" />
        <el-table-column label="计费周期" width="110">
          <template #default="{ row }">{{ labelOf(cycleOptions, row.cycle) }}</template>
        </el-table-column>
        <el-table-column label="滞纳金日费率" width="130" align="right">
          <template #default="{ row }">{{ formatRate(row.lateFeeRate) }}</template>
        </el-table-column>
        <el-table-column label="阶梯规则" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ formatLadderRule(row.ladderRule) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ENABLED' ? 'success' : 'info'">
              {{ row.status === 'ENABLED' ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button v-perm="'fee:save'" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-perm="'fee:save'" link :type="row.status === 'ENABLED' ? 'danger' : 'success'" @click="toggleStatus(row)">
              {{ row.status === 'ENABLED' ? '停用' : '启用' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑收费项目' : '新增收费项目'"
      width="720px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="项目编码" prop="code">
              <el-input v-model="form.code" placeholder="如 PROPERTY_FEE" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="项目名称" prop="name">
              <el-input v-model="form.name" placeholder="如 物业费" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="计费方式" prop="calcMode">
              <el-select v-model="form.calcMode" style="width: 100%" @change="onCalcModeChange">
                <el-option
                  v-for="item in calcModeOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="单价(元)" prop="unitPrice">
              <el-input-number
                v-model="form.unitPrice"
                :min="0"
                :precision="2"
                :step="0.1"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="计量单位" prop="unit">
              <el-input v-model="form.unit" placeholder="如 元/㎡·月、元/月" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="计费周期" prop="cycle">
              <el-select v-model="form.cycle" style="width: 100%">
                <el-option v-for="item in cycleOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="滞纳金日费率" prop="lateFeeRate">
              <el-input-number
                v-model="form.lateFeeRate"
                :min="0"
                :max="1"
                :precision="4"
                :step="0.0005"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-switch v-model="form.status" active-value="ENABLED" inactive-value="DISABLED" active-text="启用" inactive-text="停用" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="阶梯规则" prop="ladderRule">
              <div v-if="form.calcMode === 'LADDER'" class="ladder-editor">
                <div v-for="(tier, idx) in ladderTiers" :key="idx" class="ladder-row">
                  <el-input-number
                    v-model="tier.min"
                    :min="0"
                    :precision="2"
                    :step="1"
                    controls-position="right"
                    style="width: 130px"
                    placeholder="最低用量"
                  />
                  <span class="ladder-sep">~</span>
                  <el-input-number
                    v-model="tier.max"
                    :min="0"
                    :precision="2"
                    :step="1"
                    controls-position="right"
                    style="width: 130px"
                    placeholder="最高用量（留空不封顶）"
                  />
                  <span class="ladder-sep">单价</span>
                  <el-input-number
                    v-model="tier.price"
                    :min="0"
                    :precision="2"
                    :step="0.1"
                    controls-position="right"
                    style="width: 130px"
                    placeholder="区间单价"
                  />
                  <el-button link type="danger" :icon="Delete" @click="removeLadderTier(idx)" :disabled="ladderTiers.length <= 1" />
                </div>
                <el-button link type="primary" :icon="Plus" @click="addLadderTier">添加阶梯</el-button>
                <div class="form-tip">
                  按用量落入的阶梯区间单价计算，例如 0~100 度为 2.50 元/度，100 度以上为 3.60 元/度。
                </div>
              </div>
              <el-input v-else disabled placeholder="仅「阶梯计价」需要设置阶梯规则" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注" prop="remark">
              <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="备注说明" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <div class="pm-card calc-tip">
      <div class="pm-card__title"><h3>计费方式说明</h3></div>
      <el-descriptions :column="2" border size="small">
        <el-descriptions-item label="固定金额">每个账期按固定金额收取，如物业费定额。</el-descriptions-item>
        <el-descriptions-item label="按面积">建筑面积 × 单价，如 2.5 元/㎡·月。</el-descriptions-item>
        <el-descriptions-item label="按车位">按绑定车位的数量 × 单价收取。</el-descriptions-item>
        <el-descriptions-item label="按工单">按报修工单确认的维修费用生成账单。</el-descriptions-item>
        <el-descriptions-item label="阶梯计价">按用量落入的阶梯区间单价计算，如水电费。</el-descriptions-item>
        <el-descriptions-item label="滞纳金">应缴金额 × 日费率 × 逾期天数，出账时自动估算。</el-descriptions-item>
      </el-descriptions>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Delete, Plus, RefreshRight, Search } from '@element-plus/icons-vue'
import { createFeeItem, fetchFeeItems, updateFeeItem } from '@/api/fee'
import type { FeeItem, FeeItemForm } from '@/types/fee'
import { formatMoney } from '@/utils/format'
import { calcModeOptions, cycleOptions, formatLadderRule, labelOf, tagTypeOf } from '@/utils/dict'

interface LadderTier {
  min: number
  max: number | null
  price: number
}

const loading = ref(false)
const submitting = ref(false)
const keyword = ref('')
const status = ref<string>('')
const rows = ref<FeeItem[]>([])

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()

const defaultForm = (): FeeItemForm => ({
  code: '',
  name: '',
  calcMode: 'FIXED',
  unitPrice: 0,
  unit: '元/月',
  cycle: 'MONTH',
  ladderRule: '',
  lateFeeRate: 0.0005,
  status: 'ENABLED',
  remark: ''
})

const form = reactive<FeeItemForm>(defaultForm())
const ladderTiers = reactive<LadderTier[]>([{ min: 0, max: null, price: 0 }])

const rules: FormRules = {
  code: [{ required: true, message: '请输入项目编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入项目名称', trigger: 'blur' }],
  calcMode: [{ required: true, message: '请选择计费方式', trigger: 'change' }],
  unitPrice: [{ required: true, message: '请输入单价', trigger: 'blur' }],
  cycle: [{ required: true, message: '请选择计费周期', trigger: 'change' }]
}

function formatRate(rate?: number): string {
  if (rate === null || rate === undefined) return '-'
  return `${(Number(rate) * 100).toFixed(2)}%`
}

async function loadData(): Promise<void> {
  loading.value = true
  try {
    rows.value = await fetchFeeItems({
      keyword: keyword.value,
      status: status.value === '' ? undefined : status.value
    })
  } catch {
    rows.value = []
  } finally {
    loading.value = false
  }
}

function resetQuery(): void {
  keyword.value = ''
  status.value = ''
  loadData()
}

function parseLadderTiers(rule?: string): LadderTier[] {
  if (!rule) return [{ min: 0, max: null, price: 0 }]
  try {
    const parsed = JSON.parse(rule) as Array<{ min?: number; max?: number | null; price?: number }>
    if (Array.isArray(parsed) && parsed.length > 0) {
      return parsed.map((t) => ({
        min: t.min ?? 0,
        max: t.max ?? null,
        price: t.price ?? 0
      }))
    }
  } catch {
    // ignore
  }
  return [{ min: 0, max: null, price: 0 }]
}

function serializeLadderTiers(): string {
  return JSON.stringify(
    ladderTiers.map((t) => ({
      min: Number(t.min) || 0,
      max: t.max === null ? null : Number(t.max) || 0,
      price: Number(t.price) || 0
    }))
  )
}

function addLadderTier(): void {
  const last = ladderTiers[ladderTiers.length - 1]
  ladderTiers.push({ min: last.max ?? 0, max: null, price: 0 })
}

function removeLadderTier(idx: number): void {
  if (ladderTiers.length <= 1) return
  ladderTiers.splice(idx, 1)
}

function onCalcModeChange(value: string): void {
  if (value !== 'LADDER') {
    form.ladderRule = ''
    ladderTiers.splice(0, ladderTiers.length, { min: 0, max: null, price: 0 })
  }
}

function openCreate(): void {
  editingId.value = null
  Object.assign(form, defaultForm())
  ladderTiers.splice(0, ladderTiers.length, { min: 0, max: null, price: 0 })
  dialogVisible.value = true
}

function openEdit(row: FeeItem): void {
  editingId.value = row.id
  Object.assign(form, {
    code: row.code,
    name: row.name,
    calcMode: row.calcMode,
    unitPrice: row.unitPrice,
    unit: row.unit,
    cycle: row.cycle,
    ladderRule: row.ladderRule ?? '',
    lateFeeRate: row.lateFeeRate ?? 0,
    status: row.status,
    remark: row.remark ?? ''
  })
  const tiers = parseLadderTiers(row.ladderRule)
  ladderTiers.splice(0, ladderTiers.length, ...tiers)
  dialogVisible.value = true
}

async function submitForm(): Promise<void> {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const payload = { ...form }
    if (form.calcMode === 'LADDER') {
      payload.ladderRule = serializeLadderTiers()
    } else {
      payload.ladderRule = ''
    }
    if (editingId.value) {
      await updateFeeItem(editingId.value, payload)
      ElMessage.success('收费项目已更新')
    } else {
      await createFeeItem(payload)
      ElMessage.success('收费项目已创建')
    }
    dialogVisible.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

async function toggleStatus(row: FeeItem): Promise<void> {
  const nextStatus = row.status === 'ENABLED' ? 'DISABLED' : 'ENABLED'
  try {
    await ElMessageBox.confirm(
      `确定${nextStatus === 'ENABLED' ? '启用' : '停用'}收费项目「${row.name}」吗？`,
      '状态变更',
      { type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  await updateFeeItem(row.id, {
    code: row.code,
    name: row.name,
    calcMode: row.calcMode,
    unitPrice: row.unitPrice,
    unit: row.unit,
    cycle: row.cycle,
    ladderRule: row.ladderRule ?? '',
    lateFeeRate: row.lateFeeRate ?? 0,
    status: nextStatus,
    remark: row.remark ?? ''
  })
  ElMessage.success(`已${nextStatus === 'ENABLED' ? '启用' : '停用'}`)
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.form-tip {
  margin-top: 6px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--pm-text-secondary);
}

.calc-tip {
  margin-top: 16px;
}

.ladder-editor {
  width: 100%;
}

.ladder-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.ladder-sep {
  color: var(--pm-text-secondary);
  font-size: 13px;
}
</style>
