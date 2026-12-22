<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2 class="page-header__title">欠费与对账</h2>
        <p class="page-header__desc">统计区间内的应收、实收、退款与核销情况，并查看欠费清单</p>
      </div>
    </div>

    <div class="pm-card filter-bar">
      <el-form :inline="true" @submit.prevent>
        <el-form-item label="统计区间">
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 240px"
          />
        </el-form-item>
        <el-form-item label="小区">
          <el-select v-model="communityId" placeholder="全部小区" clearable style="width: 160px">
            <el-option v-for="item in communities" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="欠费账期">
          <el-date-picker
            v-model="period"
            type="month"
            value-format="YYYY-MM"
            placeholder="全部账期"
            clearable
            style="width: 150px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="loadAll">查询</el-button>
          <el-button :icon="RefreshRight" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="pm-card">
      <div class="pm-card__title">
        <h3>对账报表</h3>
        <el-button v-perm="'statistics:view'" :icon="Download" @click="exportReconcile">导出对账报表</el-button>
      </div>
      <div v-loading="summaryLoading" class="reconcile-grid">
        <div v-for="item in summaryCards" :key="item.label" class="reconcile-card">
          <div class="reconcile-card__label">{{ item.label }}</div>
          <div class="reconcile-card__value" :class="item.tone">{{ item.value }}</div>
          <div class="reconcile-card__desc">{{ item.desc }}</div>
        </div>
      </div>
      <div class="reconcile-check">
        <el-tag type="info" effect="plain">
          勾稽校验：应收 {{ formatMoney(reconcile?.receivableAmount) }} = 已收
          {{ formatMoney(reconcile?.receivedAmount) }} + 未缴 {{ formatMoney(reconcile?.pendingAmount) }}
        </el-tag>
        <el-tag :type="balanceOk ? 'success' : 'danger'" effect="plain">
          {{ balanceOk ? '账目平衡' : '存在差额，请核对' }}
        </el-tag>
      </div>
    </div>

    <div class="pm-card">
      <div class="table-toolbar">
        <div class="table-toolbar__left">
          <h3 class="section-title">欠费清单</h3>
          <span class="text-muted">共 {{ total }} 张欠费账单</span>
        </div>
        <div class="table-toolbar__right">
          <el-button v-perm="'bill:export'" :icon="Download" :loading="exporting" @click="exportArrears">
            导出欠费清单
          </el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="billNo" label="账单号" min-width="160" show-overflow-tooltip />
        <el-table-column prop="houseNo" label="房屋" min-width="110" />
        <el-table-column prop="communityName" label="小区" min-width="120" show-overflow-tooltip />
        <el-table-column prop="ownerName" label="业主" min-width="100" />
        <el-table-column label="联系电话" width="130">
          <template #default="{ row }">{{ row.maskedPhone }}</template>
        </el-table-column>
        <el-table-column prop="feeItemName" label="收费项目" min-width="120" show-overflow-tooltip />
        <el-table-column prop="period" label="账期" width="90" align="center" />
        <el-table-column label="应收" width="110" align="right">
          <template #default="{ row }">{{ formatMoney(row.receivableAmount) }}</template>
        </el-table-column>
        <el-table-column label="已收" width="110" align="right">
          <template #default="{ row }">{{ formatMoney(row.paidAmount) }}</template>
        </el-table-column>
        <el-table-column label="待收" width="110" align="right">
          <template #default="{ row }">
            <span class="text-danger">{{ formatMoney(row.pendingAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="逾期天数" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="(row.overdueDays ?? 0) > 30 ? 'danger' : 'warning'" size="small">
              {{ row.overdueDays ?? 0 }} 天
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="应缴日期" width="120" align="center">
          <template #default="{ row }">{{ formatDate(row.dueDate) }}</template>
        </el-table-column>
      </el-table>

      <TablePager v-model:page="page" v-model:size="size" :total="total" @change="loadArrears" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Download, RefreshRight, Search } from '@element-plus/icons-vue'
import TablePager from '@/components/TablePager.vue'
import { fetchArrears } from '@/api/fee'
import { fetchReconcileStatistics } from '@/api/stat'
import { fetchCommunities } from '@/api/base'
import type { Bill } from '@/types/fee'
import type { Community } from '@/types/base'
import type { ReconcileStatistics } from '@/types/system'
import { downloadCsv } from '@/utils/csv'
import { formatAmount, formatDate, formatMoney, recentDaysRange, toNumber } from '@/utils/format'

const loading = ref(false)
const summaryLoading = ref(false)
const exporting = ref(false)
const rows = ref<Bill[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const period = ref('')
const communityId = ref<number | null>(null)
const dateRange = ref<[string, string] | null>(recentDaysRange(30))
const communities = ref<Community[]>([])
const reconcile = ref<ReconcileStatistics | null>(null)

interface SummaryCard {
  label: string
  value: string
  desc: string
  tone?: string
}

const summaryCards = computed<SummaryCard[]>(() => {
  const data = reconcile.value
  return [
    { label: '应收总额', value: formatMoney(data?.receivableAmount), desc: '区间内账单应收合计' },
    { label: '已收金额', value: formatMoney(data?.receivedAmount), desc: '区间内实际收款', tone: 'text-success' },
    { label: '未缴金额', value: formatMoney(data?.pendingAmount), desc: '区间内待收余额', tone: 'text-danger' },
    { label: '线上收款', value: formatMoney(data?.onlineAmount), desc: '微信 / 支付宝 / 银行' },
    { label: '现金收款', value: formatMoney(data?.cashAmount), desc: '现金登记收款' },
    { label: '其他收款', value: formatMoney(data?.otherAmount), desc: '其他方式收款' },
    { label: '退款金额', value: formatMoney(data?.refundAmount), desc: '区间内退款合计', tone: 'text-danger' },
    { label: '减免金额', value: formatMoney(data?.discountAmount), desc: '账单减免合计', tone: 'text-warning' },
    { label: '已核销金额', value: formatMoney(data?.verifiedAmount), desc: '已确认核销的收款', tone: 'text-success' }
  ]
})

const balanceOk = computed(() => {
  if (!reconcile.value) return true
  const diff =
    toNumber(reconcile.value.receivableAmount) -
    (toNumber(reconcile.value.receivedAmount) + toNumber(reconcile.value.pendingAmount))
  return Math.abs(diff) < 0.01
})

async function loadSummary(): Promise<void> {
  summaryLoading.value = true
  try {
    reconcile.value = await fetchReconcileStatistics({
      start: dateRange.value?.[0],
      end: dateRange.value?.[1]
    })
  } catch {
    reconcile.value = null
  } finally {
    summaryLoading.value = false
  }
}

async function loadArrears(): Promise<void> {
  loading.value = true
  try {
    const result = await fetchArrears({
      communityId: communityId.value,
      period: period.value || undefined,
      page: page.value,
      size: size.value
    })
    rows.value = result.records
    total.value = result.total
  } catch {
    rows.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function loadAll(): void {
  page.value = 1
  loadSummary()
  loadArrears()
}

function resetQuery(): void {
  dateRange.value = recentDaysRange(30)
  communityId.value = null
  period.value = ''
  loadAll()
}

async function exportArrears(): Promise<void> {
  exporting.value = true
  try {
    const result = await fetchArrears({
      communityId: communityId.value,
      period: period.value || undefined,
      page: 1,
      size: 500
    })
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
      '联系电话',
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
      row.maskedPhone,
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
    exporting.value = false
  }
}

function exportReconcile(): void {
  const data = reconcile.value
  if (!data) {
    ElMessage.warning('暂无可导出的对账数据')
    return
  }
  const rowsData: string[][] = [
    ['对账报表', `${dateRange.value?.[0] ?? '全部'} 至 ${dateRange.value?.[1] ?? '全部'}`],
    ['应收总额', formatAmount(data.receivableAmount)],
    ['已收金额', formatAmount(data.receivedAmount)],
    ['未缴金额', formatAmount(data.pendingAmount)],
    ['线上收款', formatAmount(data.onlineAmount)],
    ['现金收款', formatAmount(data.cashAmount)],
    ['其他收款', formatAmount(data.otherAmount)],
    ['退款金额', formatAmount(data.refundAmount)],
    ['减免金额', formatAmount(data.discountAmount)],
    ['滞纳金', formatAmount(data.lateFeeAmount)],
    ['已核销金额', formatAmount(data.verifiedAmount)]
  ]
  downloadCsv(rowsData, `对账报表_${formatDate(new Date())}.csv`)
  ElMessage.success('对账报表已导出')
}

onMounted(async () => {
  communities.value = await fetchCommunities().catch(() => [] as Community[])
  loadAll()
})
</script>

<style scoped>
.section-title {
  margin: 0 8px 0 0;
  font-size: 15px;
  font-weight: 600;
}

.reconcile-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.reconcile-card {
  background: #f7f9fc;
  border: 1px solid var(--pm-border);
  border-radius: 10px;
  padding: 14px 16px;
}

.reconcile-card__label {
  font-size: 13px;
  color: var(--pm-text-secondary);
}

.reconcile-card__value {
  margin: 8px 0 4px;
  font-size: 20px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.reconcile-card__desc {
  font-size: 12px;
  color: var(--pm-text-secondary);
}

.reconcile-check {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 14px;
}

@media (max-width: 1100px) {
  .reconcile-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .reconcile-grid {
    grid-template-columns: 1fr;
  }
}
</style>
