<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2 class="page-header__title">计费规则</h2>
        <p class="page-header__desc">
          按收费项目 + 小区 / 楼栋覆盖默认单价，出账时优先匹配粒度更细的规则
        </p>
      </div>
    </div>

    <div class="pm-card filter-bar">
      <el-form :inline="true" @submit.prevent>
        <el-form-item label="收费项目">
          <el-select
            v-model="filterFeeItemId"
            placeholder="全部收费项目"
            clearable
            style="width: 220px"
            @change="loadData"
          >
            <el-option v-for="item in feeItems" :key="item.id" :label="item.name" :value="item.id" />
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
          <span class="text-muted">共 {{ rows.length }} 条规则</span>
        </div>
        <div class="table-toolbar__right">
          <el-button v-perm="'fee:save'" type="primary" :icon="Plus" @click="openCreate">新增规则</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="feeItemName" label="收费项目" min-width="140">
          <template #default="{ row }">
            {{ row.feeItemName || feeItemName(row.feeItemId) }}
          </template>
        </el-table-column>
        <el-table-column label="适用小区" min-width="150">
          <template #default="{ row }">{{ communityName(row.communityId) }}</template>
        </el-table-column>
        <el-table-column label="适用楼栋" min-width="120">
          <template #default="{ row }">{{ buildingName(row.buildingId) }}</template>
        </el-table-column>
        <el-table-column label="计费方式" width="130">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(calcModeOptions, row.calcMode)" effect="plain">
              {{ labelOf(calcModeOptions, row.calcMode) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="覆盖单价" width="120" align="right">
          <template #default="{ row }">{{ formatMoney(row.unitPrice) }}</template>
        </el-table-column>
        <el-table-column label="周期" width="90">
          <template #default="{ row }">{{ labelOf(cycleOptions, row.cycle) }}</template>
        </el-table-column>
        <el-table-column label="滞纳金日费率" width="130" align="right">
          <template #default="{ row }">{{ rateText(row.lateFeeRate) }}</template>
        </el-table-column>
        <el-table-column label="生效日期" width="120">
          <template #default="{ row }">{{ formatDate(row.effectiveDate) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ENABLED' ? 'success' : 'info'">
              {{ row.status === 'ENABLED' ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button v-perm="'fee:save'" link type="primary" @click="openEdit(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑计费规则' : '新增计费规则'"
      width="680px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="收费项目" prop="feeItemId">
              <el-select v-model="form.feeItemId" placeholder="请选择收费项目" style="width: 100%" @change="onFeeItemChange">
                <el-option v-for="item in feeItems" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="适用小区" prop="communityId">
              <el-select
                v-model="form.communityId"
                placeholder="不选表示全部小区"
                clearable
                style="width: 100%"
                @change="onCommunityChange"
              >
                <el-option v-for="item in communities" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="适用楼栋" prop="buildingId">
              <el-select
                v-model="form.buildingId"
                placeholder="不选表示全楼栋"
                clearable
                :disabled="!form.communityId"
                style="width: 100%"
              >
                <el-option v-for="item in formBuildings" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="计费方式" prop="calcMode">
              <el-select v-model="form.calcMode" style="width: 100%">
                <el-option v-for="item in calcModeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="覆盖单价" prop="unitPrice">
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
            <el-form-item label="生效日期" prop="effectiveDate">
              <el-date-picker
                v-model="form.effectiveDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="选择生效日期"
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
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Delete, Plus, RefreshRight, Search } from '@element-plus/icons-vue'
import { createFeeRule, fetchFeeItems, fetchFeeRules, updateFeeRule } from '@/api/fee'
import { fetchBuildings, fetchCommunities } from '@/api/base'
import type { Building, Community } from '@/types/base'
import type { FeeItem, FeeRule, FeeRuleForm } from '@/types/fee'
import { formatDate, formatMoney, todayDate } from '@/utils/format'
import { calcModeOptions, cycleOptions, labelOf, tagTypeOf } from '@/utils/dict'

interface LadderTier {
  min: number
  max: number | null
  price: number
}

const loading = ref(false)
const submitting = ref(false)
const feeItems = ref<FeeItem[]>([])
const communities = ref<Community[]>([])
const buildings = ref<Building[]>([])
const formBuildings = ref<Building[]>([])
const rows = ref<FeeRule[]>([])
const filterFeeItemId = ref<number | null>(null)

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()

const defaultForm = (): FeeRuleForm => ({
  feeItemId: 0,
  communityId: null,
  buildingId: null,
  calcMode: 'FIXED',
  unitPrice: 0,
  cycle: 'MONTH',
  ladderRule: '',
  lateFeeRate: 0,
  effectiveDate: todayDate(),
  status: 'ENABLED'
})

const form = reactive<FeeRuleForm>(defaultForm())
const ladderTiers = reactive<LadderTier[]>([{ min: 0, max: null, price: 0 }])

const rules: FormRules = {
  feeItemId: [{ required: true, message: '请选择收费项目', trigger: 'change' }],
  calcMode: [{ required: true, message: '请选择计费方式', trigger: 'change' }],
  unitPrice: [{ required: true, message: '请输入覆盖单价', trigger: 'blur' }],
  cycle: [{ required: true, message: '请选择计费周期', trigger: 'change' }]
}

function feeItemName(id: number): string {
  return feeItems.value.find((item) => item.id === id)?.name ?? '-'
}

function communityName(id: number | null): string {
  if (!id) return '全部小区'
  return communities.value.find((item) => item.id === id)?.name ?? `小区#${id}`
}

function buildingName(id: number | null): string {
  if (!id) return '全部楼栋'
  return buildings.value.find((item) => item.id === id)?.name ?? `楼栋#${id}`
}

function rateText(rate?: number): string {
  if (rate === null || rate === undefined) return '-'
  return `${(Number(rate) * 100).toFixed(2)}%`
}

async function loadData(): Promise<void> {
  loading.value = true
  try {
    rows.value = await fetchFeeRules({ feeItemId: filterFeeItemId.value })
  } catch {
    rows.value = []
  } finally {
    loading.value = false
  }
}

function resetQuery(): void {
  filterFeeItemId.value = null
  loadData()
}

function onFeeItemChange(value: number): void {
  const item = feeItems.value.find((fee) => fee.id === value)
  if (item) {
    form.calcMode = item.calcMode
    form.unitPrice = item.unitPrice
    form.cycle = item.cycle
    form.lateFeeRate = item.lateFeeRate ?? 0
    form.ladderRule = item.ladderRule ?? ''
    const tiers = parseLadderTiers(item.ladderRule)
    ladderTiers.splice(0, ladderTiers.length, ...tiers)
  }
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

async function onCommunityChange(value: number | null): Promise<void> {
  form.buildingId = null
  if (!value) {
    formBuildings.value = []
    return
  }
  try {
    formBuildings.value = await fetchBuildings(value)
  } catch {
    formBuildings.value = []
  }
}

function openCreate(): void {
  editingId.value = null
  Object.assign(form, defaultForm())
  formBuildings.value = []
  ladderTiers.splice(0, ladderTiers.length, { min: 0, max: null, price: 0 })
  dialogVisible.value = true
}

async function openEdit(row: FeeRule): Promise<void> {
  editingId.value = row.id
  Object.assign(form, {
    feeItemId: row.feeItemId,
    communityId: row.communityId,
    buildingId: row.buildingId,
    calcMode: row.calcMode,
    unitPrice: row.unitPrice,
    cycle: row.cycle,
    ladderRule: row.ladderRule ?? '',
    lateFeeRate: row.lateFeeRate ?? 0,
    effectiveDate: row.effectiveDate ? formatDate(row.effectiveDate) : todayDate(),
    status: row.status
  })
  formBuildings.value = row.communityId
    ? await fetchBuildings(row.communityId).catch(() => [])
    : []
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
      await updateFeeRule(editingId.value, payload)
      ElMessage.success('计费规则已更新')
    } else {
      await createFeeRule(payload)
      ElMessage.success('计费规则已创建')
    }
    dialogVisible.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  const [itemList, communityList, buildingList] = await Promise.all([
    fetchFeeItems().catch(() => [] as FeeItem[]),
    fetchCommunities().catch(() => [] as Community[]),
    fetchBuildings().catch(() => [] as Building[])
  ])
  feeItems.value = itemList
  communities.value = communityList
  buildings.value = buildingList
  loadData()
})
</script>

<style scoped>
.form-tip {
  margin-top: 6px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--pm-text-secondary);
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
