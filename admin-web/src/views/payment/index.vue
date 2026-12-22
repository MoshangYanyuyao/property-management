<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2 class="page-header__title">缴费登记</h2>
        <p class="page-header__desc">登记现金收款、查询缴费流水，支持退款与收据跳转</p>
      </div>
    </div>

    <div class="pm-card filter-bar">
      <el-form :inline="true" @submit.prevent>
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
        <el-form-item label="收款方式">
          <el-select v-model="payMethod" placeholder="全部方式" clearable style="width: 140px">
            <el-option v-for="item in payMethodOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="收款状态">
          <el-select v-model="payStatus" placeholder="全部状态" clearable style="width: 140px">
            <el-option v-for="item in payStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键字">
          <el-input
            v-model="keyword"
            placeholder="流水号 / 账单号 / 房屋 / 业主"
            clearable
            style="width: 220px"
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
          <span class="text-muted">共 {{ total }} 笔流水，合计 {{ formatMoney(totalAmount) }}</span>
        </div>
        <div class="table-toolbar__right">
          <el-button v-perm="'payment:cash'" type="primary" :icon="Plus" @click="openCashDialog">
            现金收款登记
          </el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="paymentNo" label="流水号" min-width="170" show-overflow-tooltip />
        <el-table-column prop="billNo" label="账单号" min-width="150" show-overflow-tooltip />
        <el-table-column prop="houseNo" label="房屋" min-width="110" />
        <el-table-column prop="ownerName" label="业主" min-width="100" />
        <el-table-column label="收款金额" width="120" align="right">
          <template #default="{ row }">
            <span class="money">{{ formatMoney(row.amount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="收款方式" width="100">
          <template #default="{ row }">
            {{ row.payMethodLabel || labelOf(payMethodOptions, row.payMethod) }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(payStatusOptions, row.payStatus)" size="small">
              {{ row.payStatusLabel || labelOf(payStatusOptions, row.payStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="收款时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.payTime) }}</template>
        </el-table-column>
        <el-table-column prop="payerName" label="付款人" width="100" />
        <el-table-column prop="operatorName" label="操作人" width="100" />
        <el-table-column label="退款" width="110" align="right">
          <template #default="{ row }">
            <span :class="row.refundedAmount > 0 ? 'text-danger' : 'text-muted'">
              {{ formatMoney(row.refundedAmount) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="goReceipt(row)">收据</el-button>
            <el-button
              v-perm="'payment:refund'"
              link
              type="danger"
              :disabled="row.payStatus === 'REFUNDED' || row.amount - row.refundedAmount <= 0"
              @click="openRefundDialog(row)"
            >
              退款
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <TablePager v-model:page="page" v-model:size="size" :total="total" @change="loadData" />
    </div>

    <el-dialog v-model="cashVisible" title="现金收款登记" width="560px" destroy-on-close>
      <el-form ref="cashFormRef" :model="cashForm" :rules="cashRules" label-width="100px">
        <el-form-item label="选择账单" prop="billId">
          <el-select
            v-model="cashForm.billId"
            filterable
            remote
            :remote-method="searchBills"
            :loading="billLoading"
            placeholder="输入账单号 / 房屋 / 业主搜索"
            style="width: 100%"
            @change="onBillChange"
          >
            <el-option
              v-for="bill in billOptions"
              :key="bill.id"
              :label="`${bill.billNo}｜${bill.houseNo}｜${bill.ownerName}｜待收 ${formatMoney(bill.pendingAmount)}`"
              :value="bill.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="selectedBill" label="账单信息">
          <div class="bill-info">
            <span>{{ selectedBill.feeItemName }} · {{ selectedBill.period }}</span>
            <span class="text-muted">
              应收 {{ formatMoney(selectedBill.receivableAmount) }}，待收
              {{ formatMoney(selectedBill.pendingAmount) }}
            </span>
          </div>
        </el-form-item>
        <el-form-item label="收款金额" prop="amount">
          <el-input-number
            v-model="cashForm.amount"
            :min="0.01"
            :precision="2"
            :step="10"
            controls-position="right"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="收款时间" prop="payTime">
          <el-date-picker
            v-model="cashForm.payTime"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择收款时间"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="付款人" prop="payerName">
          <el-input v-model="cashForm.payerName" placeholder="实际付款人姓名" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="cashForm.remark" type="textarea" :rows="2" placeholder="备注信息（选填）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="cashVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitCash">确认收款</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="refundVisible" title="缴费退款" width="480px" destroy-on-close>
      <el-form ref="refundFormRef" :model="refundForm" :rules="refundRules" label-width="100px">
        <el-form-item label="流水号">
          <el-input :model-value="currentPayment?.paymentNo" disabled />
        </el-form-item>
        <el-form-item label="可退金额">
          <el-input :model-value="formatMoney(refundableAmount)" disabled />
        </el-form-item>
        <el-form-item label="退款金额" prop="amount">
          <el-input-number
            v-model="refundForm.amount"
            :min="0.01"
            :max="refundableAmount"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="退款原因" prop="reason">
          <el-input v-model="refundForm.reason" type="textarea" :rows="3" placeholder="请填写退款原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="refundVisible = false">取消</el-button>
        <el-button type="danger" :loading="submitting" @click="submitRefund">确认退款</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Plus, RefreshRight, Search } from '@element-plus/icons-vue'
import TablePager from '@/components/TablePager.vue'
import { createCashPayment, fetchPayments, refundPayment } from '@/api/payment'
import { fetchBills } from '@/api/fee'
import type { Bill, Payment, PaymentQuery } from '@/types/fee'
import { formatDateTime, formatMoney, nowDateTime, toNumber } from '@/utils/format'
import { labelOf, payMethodOptions, payStatusOptions, tagTypeOf } from '@/utils/dict'

const router = useRouter()
const loading = ref(false)
const submitting = ref(false)
const rows = ref<Payment[]>([])
const total = ref(0)
const totalAmount = ref(0)
const page = ref(1)
const size = ref(10)
const keyword = ref('')
const payMethod = ref('')
const payStatus = ref('')
const dateRange = ref<[string, string] | null>(null)

const cashVisible = ref(false)
const cashFormRef = ref<FormInstance>()
const billOptions = ref<Bill[]>([])
const billLoading = ref(false)
const selectedBill = ref<Bill | null>(null)
const cashForm = reactive({
  billId: null as number | null,
  amount: 0,
  payTime: nowDateTime(),
  payerName: '',
  remark: ''
})

const cashRules: FormRules = {
  billId: [{ required: true, message: '请选择要收款的账单', trigger: 'change' }],
  amount: [{ required: true, message: '请输入收款金额', trigger: 'blur' }],
  payTime: [{ required: true, message: '请选择收款时间', trigger: 'change' }],
  payerName: [{ required: true, message: '请输入付款人', trigger: 'blur' }]
}

const refundVisible = ref(false)
const refundFormRef = ref<FormInstance>()
const currentPayment = ref<Payment | null>(null)
const refundForm = reactive({ amount: 0, reason: '' })

const refundRules: FormRules = {
  amount: [{ required: true, message: '请输入退款金额', trigger: 'blur' }],
  reason: [{ required: true, message: '请填写退款原因', trigger: 'blur' }]
}

const refundableAmount = computed(() => {
  if (!currentPayment.value) return 0
  return Math.max(toNumber(currentPayment.value.amount) - toNumber(currentPayment.value.refundedAmount), 0)
})

async function loadData(): Promise<void> {
  loading.value = true
  const params: PaymentQuery = {
    start: dateRange.value?.[0],
    end: dateRange.value?.[1],
    payMethod: payMethod.value || undefined,
    payStatus: payStatus.value || undefined,
    keyword: keyword.value,
    page: page.value,
    size: size.value
  }
  try {
    const result = await fetchPayments(params)
    rows.value = result.records
    total.value = result.total
    totalAmount.value = result.records.reduce((sum, row) => sum + toNumber(row.amount), 0)
  } catch {
    rows.value = []
    total.value = 0
    totalAmount.value = 0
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
  payMethod.value = ''
  payStatus.value = ''
  dateRange.value = null
  page.value = 1
  loadData()
}

async function searchBills(text: string): Promise<void> {
  billLoading.value = true
  try {
    const result = await fetchBills({ keyword: text, page: 1, size: 20 })
    billOptions.value = result.records.filter(
      (bill) => bill.status !== 'VOID' && bill.status !== 'PAID' && toNumber(bill.pendingAmount) > 0
    )
  } catch {
    billOptions.value = []
  } finally {
    billLoading.value = false
  }
}

function onBillChange(id: number): void {
  const bill = billOptions.value.find((item) => item.id === id) ?? null
  selectedBill.value = bill
  if (bill) {
    cashForm.amount = toNumber(bill.pendingAmount)
  }
}

function openCashDialog(): void {
  cashForm.billId = null
  cashForm.amount = 0
  cashForm.payTime = nowDateTime()
  cashForm.payerName = ''
  cashForm.remark = ''
  selectedBill.value = null
  billOptions.value = []
  cashVisible.value = true
  searchBills('')
}

async function submitCash(): Promise<void> {
  if (!cashFormRef.value) return
  const valid = await cashFormRef.value.validate().catch(() => false)
  if (!valid || !cashForm.billId) return
  submitting.value = true
  try {
    const result = await createCashPayment({
      billId: cashForm.billId,
      amount: cashForm.amount,
      payTime: cashForm.payTime,
      payerName: cashForm.payerName,
      remark: cashForm.remark
    })
    cashVisible.value = false
    loadData()
    try {
      await ElMessageBox.confirm(
        `收款成功，流水号 ${result.paymentNo}。是否前往收据管理打印收据？`,
        '收款成功',
        { type: 'success', confirmButtonText: '去打印收据', cancelButtonText: '稍后处理' }
      )
      router.push({ path: '/receipts', query: { keyword: result.paymentNo } })
    } catch {
      ElMessage.success('收款已登记')
    }
  } finally {
    submitting.value = false
  }
}

function openRefundDialog(row: Payment): void {
  currentPayment.value = row
  refundForm.amount = refundableAmount.value
  refundForm.reason = ''
  refundVisible.value = true
}

async function submitRefund(): Promise<void> {
  if (!refundFormRef.value || !currentPayment.value) return
  const valid = await refundFormRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await refundPayment(currentPayment.value.id, { ...refundForm })
    ElMessage.success('退款已处理')
    refundVisible.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

function goReceipt(row: Payment): void {
  router.push({ path: '/receipts', query: { keyword: row.paymentNo } })
}

onMounted(loadData)
</script>

<style scoped>
.bill-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-size: 13px;
  line-height: 1.6;
}
</style>
