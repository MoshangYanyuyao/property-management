<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2 class="page-header__title">账单管理</h2>
        <p class="page-header__desc">按账期批量出账，支持金额调整、作废与账单明细导出</p>
      </div>
    </div>

    <div class="pm-card filter-bar">
      <el-form :inline="true" :model="query" @submit.prevent>
        <el-form-item label="账期">
          <el-date-picker
            v-model="query.period"
            type="month"
            value-format="YYYY-MM"
            placeholder="选择账期"
            clearable
            style="width: 150px"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
            <el-option v-for="item in billStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="收费项目">
          <el-select v-model="query.feeItemId" placeholder="全部项目" clearable style="width: 160px">
            <el-option v-for="item in feeItems" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键字">
          <el-input
            v-model="query.keyword"
            placeholder="账单号 / 房屋 / 业主"
            clearable
            style="width: 200px"
            @keyup.enter="search"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="search">查询</el-button>
          <el-button :icon="RefreshRight" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="pm-card">
      <div class="table-toolbar">
        <div class="table-toolbar__left">
          <span class="text-muted">共 {{ total }} 张账单</span>
          <el-tag v-if="query.period" type="info" effect="plain">账期 {{ query.period }}</el-tag>
        </div>
        <div class="table-toolbar__right">
          <el-button v-perm="'bill:generate'" type="primary" :icon="Plus" @click="openGenerate">
            批量出账
          </el-button>
          <el-button v-perm="'bill:export'" :icon="Download" :loading="exporting" @click="exportDetail">
            导出账单明细
          </el-button>
          <el-button v-perm="'bill:export'" :icon="Download" :loading="exportingArrears" @click="exportArrears">
            导出欠费清单
          </el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="billNo" label="账单号" min-width="160" show-overflow-tooltip />
        <el-table-column label="房屋" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">
            <div>{{ row.houseNo }}</div>
            <div class="text-muted small">{{ row.communityName }} {{ row.buildingName }}</div>
          </template>
        </el-table-column>
        <el-table-column label="业主" min-width="110">
          <template #default="{ row }">
            <div>{{ row.ownerName }}</div>
            <div class="text-muted small">{{ row.maskedPhone }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="feeItemName" label="收费项目" min-width="120" show-overflow-tooltip />
        <el-table-column prop="period" label="账期" width="90" align="center" />
        <el-table-column label="应收金额" width="120" align="right">
          <template #default="{ row }">
            <span class="money">{{ formatMoney(row.receivableAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="已收" width="110" align="right">
          <template #default="{ row }">{{ formatMoney(row.paidAmount) }}</template>
        </el-table-column>
        <el-table-column label="待收" width="110" align="right">
          <template #default="{ row }">
            <span :class="row.pendingAmount > 0 ? 'text-danger' : ''">
              {{ formatMoney(row.pendingAmount) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(billStatusOptions, row.status)" effect="light">
              {{ row.statusLabel || labelOf(billStatusOptions, row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="应缴日期" width="120" align="center">
          <template #default="{ row }">{{ formatDate(row.dueDate) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button
              v-perm="'bill:adjust'"
              link
              type="primary"
              :disabled="row.status === 'VOID'"
              @click="openAdjust(row)"
            >
              调整
            </el-button>
            <el-button
              v-perm="'bill:void'"
              link
              type="danger"
              :disabled="row.status === 'VOID'"
              @click="handleVoid(row)"
            >
              作废
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <TablePager v-model:page="query.page" v-model:size="query.size" :total="total" @change="loadData" />
    </div>

    <el-dialog v-model="generateVisible" title="批量出账" width="520px" destroy-on-close>
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="按账期为选中收费项目批量生成账单，已存在的账单会自动跳过"
        style="margin-bottom: 16px"
      />
      <el-form ref="generateFormRef" :model="generateForm" :rules="generateRules" label-width="90px">
        <el-form-item label="账期" prop="period">
          <el-date-picker
            v-model="generateForm.period"
            type="month"
            value-format="YYYY-MM"
            placeholder="选择账期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="收费项目" prop="feeItemIds">
          <el-select v-model="generateForm.feeItemIds" multiple collapse-tags placeholder="请选择收费项目" style="width: 100%">
            <el-option
              v-for="item in feeItems.filter((fee) => fee.status === 'ENABLED')"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="小区">
          <el-select v-model="generateForm.communityId" placeholder="全部小区" clearable style="width: 100%">
            <el-option v-for="item in communities" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="generateVisible = false">取消</el-button>
        <el-button type="primary" :loading="generating" @click="submitGenerate">开始出账</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="adjustVisible" title="调整账单金额" width="480px" destroy-on-close>
      <el-form ref="adjustFormRef" :model="adjustForm" :rules="adjustRules" label-width="110px">
        <el-form-item label="账单号">
          <el-input :model-value="currentBill?.billNo" disabled />
        </el-form-item>
        <el-form-item label="原应收金额">
          <el-input :model-value="formatMoney(currentBill?.receivableAmount)" disabled />
        </el-form-item>
        <el-form-item label="滞纳金" prop="lateFee">
          <el-input-number v-model="adjustForm.lateFee" :min="0" :precision="2" :step="1" controls-position="right" style="width: 100%" />
        </el-form-item>
        <el-form-item label="减免金额" prop="discountAmount">
          <el-input-number
            v-model="adjustForm.discountAmount"
            :min="0"
            :precision="2"
            :step="10"
            controls-position="right"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="调整原因" prop="reason">
          <el-input v-model="adjustForm.reason" type="textarea" :rows="3" placeholder="请填写调整原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="adjustVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitAdjust">保存调整</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="账单详情" size="900px" destroy-on-close>
      <div v-loading="detailLoading">
        <template v-if="detail">
          <el-descriptions :column="3" border size="small">
            <el-descriptions-item label="账单号">{{ detail.billNo }}</el-descriptions-item>
            <el-descriptions-item label="账期">{{ detail.period }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="tagTypeOf(billStatusOptions, detail.status)" size="small">
                {{ detail.statusLabel || labelOf(billStatusOptions, detail.status) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="房屋">{{ detail.houseNo }}</el-descriptions-item>
            <el-descriptions-item label="小区/楼栋">
              {{ detail.communityName }} / {{ detail.buildingName }}
            </el-descriptions-item>
            <el-descriptions-item label="业主">{{ detail.ownerName }}（{{ detail.maskedPhone }}）</el-descriptions-item>
            <el-descriptions-item label="收费项目">{{ detail.feeItemName }}</el-descriptions-item>
            <el-descriptions-item label="计费面积">{{ formatAmount(detail.area) }} ㎡</el-descriptions-item>
            <el-descriptions-item label="数量/单价">
              {{ detail.quantity }} × {{ formatMoney(detail.unitPrice) }}
            </el-descriptions-item>
            <el-descriptions-item label="应缴日期">{{ formatDate(detail.dueDate) }}</el-descriptions-item>
            <el-descriptions-item label="出账时间">{{ formatDateTime(detail.generatedAt) }}</el-descriptions-item>
            <el-descriptions-item label="出账方式">
              {{ labelOf(generateTypeOptions, detail.generateType) }}
            </el-descriptions-item>
            <el-descriptions-item label="关联工单">
              <span v-if="detail.repairOrderNo">{{ detail.repairOrderNo }}</span>
              <span v-else class="text-muted">-</span>
            </el-descriptions-item>
            <el-descriptions-item label="备注" :span="2">{{ detail.remark || '-' }}</el-descriptions-item>
          </el-descriptions>

          <div class="amount-board">
            <div class="amount-board__item">
              <span class="label">本金</span>
              <span class="value">{{ formatMoney(detail.principalAmount) }}</span>
            </div>
            <div class="amount-board__item">
              <span class="label">滞纳金</span>
              <span class="value">{{ formatMoney(detail.lateFee) }}</span>
            </div>
            <div class="amount-board__item">
              <span class="label">减免</span>
              <span class="value">-{{ formatMoney(detail.discountAmount) }}</span>
            </div>
            <div class="amount-board__item">
              <span class="label">应收</span>
              <span class="value primary">{{ formatMoney(detail.receivableAmount) }}</span>
            </div>
            <div class="amount-board__item">
              <span class="label">已收</span>
              <span class="value success">{{ formatMoney(detail.paidAmount) }}</span>
            </div>
            <div class="amount-board__item">
              <span class="label">待收</span>
              <span class="value danger">{{ formatMoney(detail.pendingAmount) }}</span>
            </div>
          </div>

          <div class="detail-section">
            <div class="detail-section__title">账单明细</div>
            <el-table :data="detail.details" border size="small" empty-text="暂无明细">
              <el-table-column prop="itemName" label="明细项目" min-width="140" />
              <el-table-column label="来源" width="120">
                <template #default="{ row }">{{ row.sourceLabel || row.sourceType }}</template>
              </el-table-column>
              <el-table-column prop="sourceNo" label="来源单号" min-width="140" show-overflow-tooltip />
              <el-table-column label="数量" width="90" align="right">
                <template #default="{ row }">{{ row.quantity }}</template>
              </el-table-column>
              <el-table-column label="单价" width="110" align="right">
                <template #default="{ row }">{{ formatMoney(row.unitPrice) }}</template>
              </el-table-column>
              <el-table-column label="金额" width="120" align="right">
                <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
              </el-table-column>
              <el-table-column prop="calcDesc" label="计算说明" min-width="180" show-overflow-tooltip />
            </el-table>
          </div>

          <div class="detail-section">
            <div class="detail-section__title">缴费记录</div>
            <el-table :data="detail.payments" border size="small" empty-text="暂无缴费记录">
              <el-table-column prop="paymentNo" label="流水号" min-width="170" />
              <el-table-column label="收款方式" width="110">
                <template #default="{ row }">{{ row.payMethodLabel || row.payMethod }}</template>
              </el-table-column>
              <el-table-column label="金额" width="120" align="right">
                <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
              </el-table-column>
              <el-table-column label="收款时间" width="170">
                <template #default="{ row }">{{ formatDateTime(row.payTime) }}</template>
              </el-table-column>
            </el-table>
          </div>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Download, Plus, RefreshRight, Search } from '@element-plus/icons-vue'
import TablePager from '@/components/TablePager.vue'
import {
  adjustBill,
  exportBills,
  fetchArrears,
  fetchBillDetail,
  fetchBills,
  fetchFeeItems,
  generateBills,
  voidBill
} from '@/api/fee'
import { fetchCommunities } from '@/api/base'
import type { Bill, BillDetail, BillQuery, FeeItem, GenerateBillParams } from '@/types/fee'
import type { Community } from '@/types/base'
import { downloadCsv } from '@/utils/csv'
import { currentPeriod, formatAmount, formatDate, formatDateTime, formatMoney } from '@/utils/format'
import { billStatusOptions, generateTypeOptions, labelOf, tagTypeOf } from '@/utils/dict'

const loading = ref(false)
const submitting = ref(false)
const exporting = ref(false)
const exportingArrears = ref(false)
const rows = ref<Bill[]>([])
const total = ref(0)
const feeItems = ref<FeeItem[]>([])
const communities = ref<Community[]>([])

const query = reactive<BillQuery>({
  period: '',
  status: '',
  feeItemId: null,
  keyword: '',
  page: 1,
  size: 10
})

const generateVisible = ref(false)
const generating = ref(false)
const generateFormRef = ref<FormInstance>()
const generateForm = reactive<GenerateBillParams>({
  period: currentPeriod(),
  feeItemIds: [],
  communityId: null
})

const generateRules: FormRules = {
  period: [{ required: true, message: '请选择账期', trigger: 'change' }],
  feeItemIds: [
    { required: true, type: 'array', min: 1, message: '请至少选择一个收费项目', trigger: 'change' }
  ]
}

const adjustVisible = ref(false)
const adjustFormRef = ref<FormInstance>()
const currentBill = ref<Bill | null>(null)
const adjustForm = reactive({ discountAmount: 0, lateFee: 0, reason: '' })

const adjustRules: FormRules = {
  lateFee: [{ required: true, message: '请输入滞纳金', trigger: 'blur' }],
  discountAmount: [{ required: true, message: '请输入减免金额', trigger: 'blur' }],
  reason: [{ required: true, message: '请填写调整原因', trigger: 'blur' }]
}

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<BillDetail | null>(null)

async function loadBaseData(): Promise<void> {
  const [items, communityList] = await Promise.all([
    fetchFeeItems().catch(() => [] as FeeItem[]),
    fetchCommunities().catch(() => [] as Community[])
  ])
  feeItems.value = items
  communities.value = communityList
}

async function loadData(): Promise<void> {
  loading.value = true
  try {
    const result = await fetchBills(query)
    rows.value = result.records
    total.value = result.total
  } catch {
    rows.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function search(): void {
  query.page = 1
  loadData()
}

function resetQuery(): void {
  query.period = ''
  query.status = ''
  query.feeItemId = null
  query.keyword = ''
  query.page = 1
  loadData()
}

function openGenerate(): void {
  generateForm.period = currentPeriod()
  generateForm.feeItemIds = []
  generateForm.communityId = null
  generateVisible.value = true
}

async function submitGenerate(): Promise<void> {
  if (!generateFormRef.value) return
  const valid = await generateFormRef.value.validate().catch(() => false)
  if (!valid) return
  generating.value = true
  try {
    const result = await generateBills({ ...generateForm })
    ElMessage.success(
      `出账完成：生成 ${result.generatedCount} 张，跳过 ${result.skippedCount} 张，合计应收 ${formatMoney(
        result.totalAmount
      )}`
    )
    generateVisible.value = false
    query.period = generateForm.period
    query.page = 1
    loadData()
  } finally {
    generating.value = false
  }
}

function openAdjust(row: Bill): void {
  currentBill.value = row
  adjustForm.discountAmount = row.discountAmount ?? 0
  adjustForm.lateFee = row.lateFee ?? 0
  adjustForm.reason = ''
  adjustVisible.value = true
}

async function submitAdjust(): Promise<void> {
  if (!adjustFormRef.value || !currentBill.value) return
  const valid = await adjustFormRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await adjustBill(currentBill.value.id, { ...adjustForm })
    ElMessage.success('账单金额已调整')
    adjustVisible.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

async function handleVoid(row: Bill): Promise<void> {
  let reason = ''
  try {
    const result = await ElMessageBox.prompt(`作废账单「${row.billNo}」后不可恢复，请填写作废原因`, '作废确认', {
      type: 'warning',
      confirmButtonText: '确定作废',
      cancelButtonText: '取消',
      inputPattern: /\S+/,
      inputErrorMessage: '作废原因不能为空'
    })
    reason = result.value
  } catch {
    return
  }
  await voidBill(row.id, reason)
  ElMessage.success('账单已作废')
  loadData()
}

async function openDetail(row: Bill): Promise<void> {
  detailVisible.value = true
  detailLoading.value = true
  detail.value = null
  try {
    detail.value = await fetchBillDetail(row.id)
  } finally {
    detailLoading.value = false
  }
}

async function exportDetail(): Promise<void> {
  exporting.value = true
  try {
    await exportBills({
      period: query.period || undefined,
      status: query.status || undefined,
      communityId: null
    })
  } finally {
    exporting.value = false
  }
}

async function exportArrears(): Promise<void> {
  exportingArrears.value = true
  try {
    const result = await fetchArrears({ period: query.period || undefined, page: 1, size: 500 })
    if (!result.records.length) {
      ElMessage.warning('当前条件下没有欠费账单')
      return
    }
    const header = [
      '账单号',
      '小区',
      '楼栋',
      '房屋编号',
      '业主',
      '收费项目',
      '账期',
      '应收金额',
      '已收金额',
      '待收金额',
      '逾期天数',
      '应缴日期'
    ]
    const body = result.records.map((row) => [
      row.billNo,
      row.communityName,
      row.buildingName,
      row.houseNo,
      row.ownerName,
      row.feeItemName,
      row.period,
      Number(row.receivableAmount ?? 0).toFixed(2),
      Number(row.paidAmount ?? 0).toFixed(2),
      Number(row.pendingAmount ?? 0).toFixed(2),
      row.overdueDays ?? 0,
      formatDate(row.dueDate)
    ])
    downloadCsv([header, ...body], `欠费清单_${formatDate(new Date())}.csv`)
    ElMessage.success(`已导出 ${result.records.length} 条欠费记录`)
  } finally {
    exportingArrears.value = false
  }
}

onMounted(async () => {
  await loadBaseData()
  loadData()
})
</script>

<style scoped>
.small {
  font-size: 12px;
}

.amount-board {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 12px;
  margin: 18px 0 4px;
}

.amount-board__item {
  background: #f7f9fc;
  border: 1px solid var(--pm-border);
  border-radius: 10px;
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.amount-board__item .label {
  font-size: 12px;
  color: var(--pm-text-secondary);
}

.amount-board__item .value {
  font-size: 16px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.amount-board__item .value.primary {
  color: var(--pm-primary);
}

.amount-board__item .value.success {
  color: #38b26d;
}

.amount-board__item .value.danger {
  color: #f56c6c;
}

@media (max-width: 900px) {
  .amount-board {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
</style>
