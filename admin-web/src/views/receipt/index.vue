<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2 class="page-header__title">收据管理</h2>
        <p class="page-header__desc">查询缴费收据，支持查看详情、打印与补打（补打会记录打印次数）</p>
      </div>
    </div>

    <div class="pm-card filter-bar">
      <el-form :inline="true" @submit.prevent>
        <el-form-item label="关键字">
          <el-input
            v-model="keyword"
            placeholder="收据号 / 流水号 / 业主 / 房屋"
            clearable
            style="width: 240px"
            @keyup.enter="search"
          />
        </el-form-item>
        <el-form-item label="收款时间">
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
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="search">查询</el-button>
          <el-button :icon="RefreshRight" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="pm-card">
      <div class="table-toolbar">
        <div class="table-toolbar__left">
          <span class="text-muted">共 {{ total }} 张收据</span>
        </div>
      </div>

      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="receiptNo" label="收据号" min-width="170" show-overflow-tooltip />
        <el-table-column prop="paymentNo" label="缴费流水号" min-width="170" show-overflow-tooltip />
        <el-table-column prop="ownerName" label="业主" min-width="100" />
        <el-table-column prop="houseNo" label="房屋" min-width="110" />
        <el-table-column prop="feeItemName" label="收费项目" min-width="120" show-overflow-tooltip />
        <el-table-column prop="period" label="账期" width="90" align="center" />
        <el-table-column label="金额" width="120" align="right">
          <template #default="{ row }">
            <span class="money">{{ formatMoney(row.amount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="收款方式" width="100">
          <template #default="{ row }">
            {{ row.payMethodLabel || labelOf(payMethodOptions, row.payMethod) }}
          </template>
        </el-table-column>
        <el-table-column prop="payee" label="收款人" width="100" />
        <el-table-column label="收款时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.payTime) }}</template>
        </el-table-column>
        <el-table-column label="打印次数" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.printCount > 0 ? 'warning' : 'info'" size="small">
              {{ row.printCount ?? 0 }} 次
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="最近打印" width="170">
          <template #default="{ row }">
            <span v-if="row.lastPrintAt">{{ formatDateTime(row.lastPrintAt) }}</span>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button v-perm="'receipt:print'" link type="primary" @click="printReceipt(row, false)">打印</el-button>
            <el-button v-perm="'receipt:print'" link type="warning" @click="printReceipt(row, true)">补打</el-button>
          </template>
        </el-table-column>
      </el-table>

      <TablePager v-model:page="page" v-model:size="size" :total="total" @change="loadData" />
    </div>

    <el-drawer v-model="detailVisible" title="收据详情" size="560px" destroy-on-close>
      <div v-loading="detailLoading">
        <div v-if="detail" class="receipt-preview">
          <div class="receipt-preview__head">
            <h3>收款收据</h3>
            <span>第 {{ detail.printCount }} 次打印</span>
          </div>
          <div class="receipt-preview__no">收据编号：{{ detail.receiptNo }}</div>
          <div class="receipt-preview__row"><span>缴费流水号</span><strong>{{ detail.paymentNo }}</strong></div>
          <div class="receipt-preview__row"><span>账单号</span><strong>{{ detail.billNo }}</strong></div>
          <div class="receipt-preview__row"><span>业主</span><strong>{{ detail.ownerName }}</strong></div>
          <div class="receipt-preview__row"><span>房屋</span><strong>{{ detail.houseNo }}</strong></div>
          <div class="receipt-preview__row"><span>收费项目</span><strong>{{ detail.feeItemName }}</strong></div>
          <div class="receipt-preview__row"><span>账期</span><strong>{{ detail.period }}</strong></div>
          <div class="receipt-preview__row">
            <span>收款金额</span><strong class="amount">{{ formatMoney(detail.amount) }}</strong>
          </div>
          <div class="receipt-preview__row"><span>金额大写</span><strong>{{ detail.amountCn }}</strong></div>
          <div class="receipt-preview__row">
            <span>收款方式</span>
            <strong>{{ detail.payMethodLabel || labelOf(payMethodOptions, detail.payMethod) }}</strong>
          </div>
          <div class="receipt-preview__row"><span>收款人</span><strong>{{ detail.payee }}</strong></div>
          <div class="receipt-preview__row"><span>收款时间</span><strong>{{ formatDateTime(detail.payTime) }}</strong></div>
          <div class="receipt-preview__row">
            <span>最近打印</span>
            <strong>{{ detail.lastPrintAt ? formatDateTime(detail.lastPrintAt) : '-' }}</strong>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button v-perm="'receipt:print'" type="primary" @click="printReceipt(detail, true)">补打收据</el-button>
      </template>
    </el-drawer>

    <div id="print-area">
      <div v-if="printTarget" class="print-receipt">
        <h2 class="print-receipt__title">社区物业 · 收款收据</h2>
        <div class="print-receipt__meta">
          <span>收据编号：{{ printTarget.receiptNo }}</span>
          <span>打印时间：{{ nowDateTime() }}</span>
        </div>
        <table class="print-receipt__table">
          <tbody>
            <tr>
              <th>业主</th>
              <td>{{ printTarget.ownerName }}</td>
              <th>房屋</th>
              <td>{{ printTarget.houseNo }}</td>
            </tr>
            <tr>
              <th>收费项目</th>
              <td>{{ printTarget.feeItemName }}</td>
              <th>账期</th>
              <td>{{ printTarget.period }}</td>
            </tr>
            <tr>
              <th>收款金额</th>
              <td>{{ formatMoney(printTarget.amount) }}</td>
              <th>收款方式</th>
              <td>{{ printTarget.payMethodLabel || labelOf(payMethodOptions, printTarget.payMethod) }}</td>
            </tr>
            <tr>
              <th>金额大写</th>
              <td colspan="3">{{ printTarget.amountCn }}</td>
            </tr>
            <tr>
              <th>缴费流水号</th>
              <td>{{ printTarget.paymentNo }}</td>
              <th>账单号</th>
              <td>{{ printTarget.billNo }}</td>
            </tr>
            <tr>
              <th>收款人</th>
              <td>{{ printTarget.payee }}</td>
              <th>收款时间</th>
              <td>{{ formatDateTime(printTarget.payTime) }}</td>
            </tr>
          </tbody>
        </table>
        <div class="print-receipt__footer">
          <span>打印次数：{{ printTarget.printCount }}</span>
          <span>收款单位（盖章）：________________</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { RefreshRight, Search } from '@element-plus/icons-vue'
import TablePager from '@/components/TablePager.vue'
import { fetchReceiptDetail, fetchReceipts, reprintReceipt } from '@/api/payment'
import type { Receipt } from '@/types/fee'
import { formatDateTime, formatMoney, nowDateTime } from '@/utils/format'
import { labelOf, payMethodOptions } from '@/utils/dict'

const route = useRoute()
const loading = ref(false)
const rows = ref<Receipt[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const keyword = ref('')
const dateRange = ref<[string, string] | null>(null)

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<Receipt | null>(null)
const printTarget = ref<Receipt | null>(null)

async function loadData(): Promise<void> {
  loading.value = true
  try {
    const result = await fetchReceipts({
      keyword: keyword.value,
      start: dateRange.value?.[0],
      end: dateRange.value?.[1],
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

function search(): void {
  page.value = 1
  loadData()
}

function resetQuery(): void {
  keyword.value = ''
  dateRange.value = null
  page.value = 1
  loadData()
}

async function openDetail(row: Receipt): Promise<void> {
  detailVisible.value = true
  detailLoading.value = true
  detail.value = null
  try {
    detail.value = await fetchReceiptDetail(row.id)
  } finally {
    detailLoading.value = false
  }
}

async function printReceipt(row: Receipt | null, isReprint: boolean): Promise<void> {
  if (!row) return
  let target = row
  if (isReprint) {
    await reprintReceipt(row.id)
    target = await fetchReceiptDetail(row.id).catch(() => row)
    ElMessage.success('补打已记录')
    loadData()
  }
  printTarget.value = target
  await nextTick()
  window.print()
}

onMounted(() => {
  const queryKeyword = route.query.keyword
  if (typeof queryKeyword === 'string' && queryKeyword) {
    keyword.value = queryKeyword
  }
  loadData()
})
</script>

<style scoped>
.receipt-preview {
  border: 1px solid var(--pm-border);
  border-radius: 10px;
  padding: 18px 20px;
  background: #fff;
}

.receipt-preview__head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  border-bottom: 1px solid var(--pm-border);
  padding-bottom: 10px;
  margin-bottom: 8px;
}

.receipt-preview__head h3 {
  margin: 0;
  font-size: 18px;
}

.receipt-preview__no {
  font-size: 13px;
  color: var(--pm-text-secondary);
  margin-bottom: 12px;
}

.receipt-preview__row {
  display: flex;
  justify-content: space-between;
  padding: 8px 0;
  border-bottom: 1px dashed #f0f2f7;
  font-size: 13.5px;
}

.receipt-preview__row .amount {
  color: var(--pm-primary);
  font-size: 16px;
}

.print-receipt {
  font-family: 'SimSun', serif;
  color: #000;
}

.print-receipt__title {
  text-align: center;
  font-size: 22px;
  letter-spacing: 2px;
  margin: 0 0 16px;
}

.print-receipt__meta {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  margin-bottom: 10px;
}

.print-receipt__table {
  width: 100%;
  border-collapse: collapse;
  font-size: 14px;
}

.print-receipt__table th,
.print-receipt__table td {
  border: 1px solid #000;
  padding: 10px 12px;
  text-align: left;
}

.print-receipt__table th {
  width: 110px;
  background: #fafafa;
  font-weight: normal;
}

.print-receipt__footer {
  display: flex;
  justify-content: space-between;
  margin-top: 22px;
  font-size: 13px;
}
</style>
