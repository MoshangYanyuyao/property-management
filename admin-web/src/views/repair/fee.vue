<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2 class="page-header__title">工单费用管理</h2>
        <p class="page-header__desc">
          确认维修工提交的工单费用，确认后费用会自动生成或追加到业主账单
        </p>
      </div>
    </div>

    <div class="pm-card filter-bar">
      <el-form :inline="true" @submit.prevent>
        <el-form-item label="费用状态">
          <el-radio-group v-model="feeFilter" @change="onFilterChange">
            <el-radio-button value="pending">待确认</el-radio-button>
            <el-radio-button value="confirmed">已确认</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="关键字">
          <el-input
            v-model="keyword"
            placeholder="工单号 / 房屋 / 业主"
            clearable
            style="width: 220px"
            @keyup.enter="search"
          />
        </el-form-item>
        <el-form-item label="完成时间">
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
          <span class="text-muted">
            {{ feeFilter === 'pending' ? '待确认费用' : '已确认费用' }}：当前页 {{ rows.length }} 个工单
          </span>
        </div>
      </div>

      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="orderNo" label="工单号" min-width="160" show-overflow-tooltip />
        <el-table-column prop="houseNo" label="房屋" min-width="110" />
        <el-table-column prop="ownerName" label="业主" min-width="100" />
        <el-table-column label="报修类型" width="120">
          <template #default="{ row }">{{ labelOf(repairTypeOptions, row.repairType) }}</template>
        </el-table-column>
        <el-table-column label="维修工" width="100">
          <template #default="{ row }">{{ row.assigneeName || '-' }}</template>
        </el-table-column>
        <el-table-column label="完成时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.finishTime) }}</template>
        </el-table-column>
        <el-table-column label="工单费用" width="120" align="right">
          <template #default="{ row }">
            <span class="money">{{ formatMoney(row.totalFee) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="费用状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.feeConfirmed ? 'success' : 'warning'" size="small">
              {{ row.feeConfirmed ? '已确认' : '待确认' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="关联账单" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.billNo">{{ row.billNo }}</span>
            <span v-else class="text-muted">未生成</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="viewFee(row)">费用明细</el-button>
            <el-button
              v-perm="'repair:fee'"
              link
              type="success"
              :disabled="!!row.feeConfirmed"
              @click="openConfirm(row)"
            >
              确认并入账
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <TablePager v-model:page="page" v-model:size="size" :total="total" @change="loadData" />
    </div>

    <el-dialog v-model="feeDialogVisible" title="费用明细" width="560px" destroy-on-close>
      <div v-loading="detailLoading">
        <template v-if="currentDetail">
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="工单号">{{ currentDetail.orderNo }}</el-descriptions-item>
            <el-descriptions-item label="房屋">{{ currentDetail.houseNo }}</el-descriptions-item>
            <el-descriptions-item label="业主">{{ currentDetail.ownerName }}</el-descriptions-item>
            <el-descriptions-item label="维修工">{{ currentDetail.assigneeName || '-' }}</el-descriptions-item>
            <el-descriptions-item label="材料费">{{ formatMoney(currentDetail.fee?.materialFee) }}</el-descriptions-item>
            <el-descriptions-item label="人工费">{{ formatMoney(currentDetail.fee?.laborFee) }}</el-descriptions-item>
            <el-descriptions-item label="其他费用">{{ formatMoney(currentDetail.fee?.otherFee) }}</el-descriptions-item>
            <el-descriptions-item label="费用合计">
              <span class="money">{{ formatMoney(currentDetail.fee?.totalFee ?? currentDetail.totalFee) }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="费用说明" :span="2">
              {{ currentDetail.fee?.itemDesc || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="确认状态">
              {{ currentDetail.fee?.confirmed ? '已确认' : '待确认' }}
            </el-descriptions-item>
            <el-descriptions-item label="确认人">
              {{ currentDetail.fee?.confirmName || '-' }}
            </el-descriptions-item>
          </el-descriptions>
        </template>
      </div>
      <template #footer>
        <el-button @click="feeDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="confirmVisible" title="确认工单费用" width="520px" destroy-on-close>
      <el-alert
        type="warning"
        :closable="false"
        show-icon
        title="确认后费用将归集到业主账单：同账期已有维修费账单则追加明细，否则新建账单"
        style="margin-bottom: 16px"
      />
      <el-form label-width="100px">
        <el-form-item label="工单号">
          <el-input :model-value="currentOrder?.orderNo" disabled />
        </el-form-item>
        <el-form-item label="业主">
          <el-input :model-value="`${currentOrder?.ownerName ?? ''}（${currentOrder?.houseNo ?? ''}）`" disabled />
        </el-form-item>
        <el-form-item label="费用合计">
          <el-input :model-value="formatMoney(currentOrder?.totalFee)" disabled />
        </el-form-item>
        <el-form-item label="确认备注">
          <el-input v-model="confirmRemark" type="textarea" :rows="3" placeholder="费用确认备注（选填）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="confirmVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitConfirm">确认并入账</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { RefreshRight, Search } from '@element-plus/icons-vue'
import TablePager from '@/components/TablePager.vue'
import { confirmRepairFee, fetchRepairOrderDetail, fetchRepairOrders } from '@/api/repair'
import type { RepairOrder, RepairOrderDetail } from '@/types/repair'
import { formatDateTime, formatMoney } from '@/utils/format'
import { labelOf, repairTypeOptions } from '@/utils/dict'

const loading = ref(false)
const submitting = ref(false)
const rows = ref<RepairOrder[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const keyword = ref('')
const dateRange = ref<[string, string] | null>(null)
const feeFilter = ref<'pending' | 'confirmed'>('pending')

const feeDialogVisible = ref(false)
const detailLoading = ref(false)
const currentDetail = ref<RepairOrderDetail | null>(null)

const confirmVisible = ref(false)
const currentOrder = ref<RepairOrder | null>(null)
const confirmRemark = ref('')

async function loadData(): Promise<void> {
  loading.value = true
  try {
    const result = await fetchRepairOrders({
      status: 'FINISHED',
      keyword: keyword.value,
      start: dateRange.value?.[0],
      end: dateRange.value?.[1],
      page: page.value,
      size: size.value
    })
    rows.value = result.records.filter((row) =>
      feeFilter.value === 'pending' ? !row.feeConfirmed : !!row.feeConfirmed
    )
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

function onFilterChange(): void {
  page.value = 1
  loadData()
}

async function viewFee(row: RepairOrder): Promise<void> {
  feeDialogVisible.value = true
  detailLoading.value = true
  currentDetail.value = null
  try {
    currentDetail.value = await fetchRepairOrderDetail(row.id)
  } finally {
    detailLoading.value = false
  }
}

function openConfirm(row: RepairOrder): void {
  currentOrder.value = row
  confirmRemark.value = ''
  confirmVisible.value = true
}

async function submitConfirm(): Promise<void> {
  if (!currentOrder.value) return
  submitting.value = true
  try {
    await confirmRepairFee(currentOrder.value.id, confirmRemark.value)
    ElMessage.success('费用已确认并归集到账单')
    confirmVisible.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

onMounted(loadData)
</script>
