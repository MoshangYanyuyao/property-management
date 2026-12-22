<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2 class="page-header__title">工单管理</h2>
        <p class="page-header__desc">受理业主报修、派单转派、跟踪处理进度与费用</p>
      </div>
    </div>

    <div class="pm-card filter-bar">
      <el-form :inline="true" @submit.prevent>
        <el-form-item label="工单状态">
          <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px">
            <el-option v-for="item in repairStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="紧急程度">
          <el-select v-model="query.urgency" placeholder="全部" clearable style="width: 110px">
            <el-option v-for="item in urgencyOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="报修类型">
          <el-select v-model="query.repairType" placeholder="全部类型" clearable style="width: 140px">
            <el-option v-for="item in repairTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="维修工">
          <el-select v-model="query.assigneeId" placeholder="全部维修工" clearable style="width: 140px">
            <el-option v-for="item in workers" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="报修时间">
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
        <el-form-item label="关键字">
          <el-input
            v-model="query.keyword"
            placeholder="工单号 / 房屋 / 业主"
            clearable
            style="width: 190px"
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
          <span class="text-muted">共 {{ total }} 个工单</span>
        </div>
        <div class="table-toolbar__right">
          <el-button v-perm="'repair:create'" type="primary" :icon="Plus" @click="openCreate">代报修</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="orderNo" label="工单号" min-width="160" show-overflow-tooltip />
        <el-table-column prop="houseNo" label="房屋" min-width="110" />
        <el-table-column label="业主" min-width="110">
          <template #default="{ row }">
            <div>{{ row.ownerName }}</div>
            <div class="text-muted small">{{ row.maskedPhone }}</div>
          </template>
        </el-table-column>
        <el-table-column label="报修类型" width="120">
          <template #default="{ row }">
            {{ labelOf(repairTypeOptions, row.repairType) }}
          </template>
        </el-table-column>
        <el-table-column prop="description" label="问题描述" min-width="180" show-overflow-tooltip />
        <el-table-column label="紧急" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(urgencyOptions, row.urgency)" size="small" effect="dark">
              {{ row.urgencyLabel || labelOf(urgencyOptions, row.urgency) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(repairStatusOptions, row.status)" size="small">
              {{ row.statusLabel || labelOf(repairStatusOptions, row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="维修工" width="100">
          <template #default="{ row }">
            <span v-if="row.assigneeName">{{ row.assigneeName }}</span>
            <span v-else class="text-muted">未派单</span>
          </template>
        </el-table-column>
        <el-table-column label="工单费用" width="110" align="right">
          <template #default="{ row }">{{ formatMoney(row.totalFee) }}</template>
        </el-table-column>
        <el-table-column label="关联账单" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.billNo">{{ row.billNo }}</span>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>
        <el-table-column label="报修时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button
              v-perm="'repair:assign'"
              link
              type="primary"
              :disabled="row.status !== 'PENDING'"
              @click="openAssign(row)"
            >
              受理派单
            </el-button>
            <el-button
              v-perm="'repair:status'"
              link
              type="warning"
              :disabled="!canTransfer(row.status)"
              @click="openTransfer(row)"
            >
              转派
            </el-button>
            <el-dropdown trigger="click" @command="(command: string) => onMoreCommand(command, row)">
              <el-button link type="info">更多<el-icon><ArrowDown /></el-icon></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item
                    command="reject"
                    :disabled="!['PENDING', 'ASSIGNED'].includes(row.status)"
                  >
                    驳回工单
                  </el-dropdown-item>
                  <el-dropdown-item
                    command="cancel"
                    :disabled="['FINISHED', 'CANCELLED', 'REJECTED'].includes(row.status)"
                  >
                    取消工单
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </el-table-column>
      </el-table>

      <TablePager v-model:page="query.page" v-model:size="query.size" :total="total" @change="loadData" />
    </div>

    <el-dialog v-model="assignVisible" :title="assignMode === 'transfer' ? '转派工单' : '受理派单'" width="520px" destroy-on-close>
      <el-form ref="assignFormRef" :model="assignForm" :rules="assignRules" label-width="100px">
        <el-form-item label="工单号">
          <el-input :model-value="currentOrder?.orderNo" disabled />
        </el-form-item>
        <el-form-item label="维修工" prop="assigneeId">
          <el-select v-model="assignForm.assigneeId" placeholder="请选择维修工" style="width: 100%">
            <el-option
              v-for="item in workers"
              :key="item.id"
              :label="`${item.name}（${item.phone}${item.external ? ' · 外协' : ''}）`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="派单说明">
          <el-input v-model="assignForm.remark" type="textarea" :rows="3" placeholder="派单备注 / 注意事项" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitAssign">
          {{ assignMode === 'transfer' ? '确认转派' : '确认派单' }}
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="reasonVisible" :title="reasonTitle" width="480px" destroy-on-close>
      <el-form ref="reasonFormRef" :model="reasonForm" :rules="reasonRules" label-width="90px">
        <el-form-item label="工单号">
          <el-input :model-value="currentOrder?.orderNo" disabled />
        </el-form-item>
        <el-form-item :label="reasonLabel" prop="remark">
          <el-input v-model="reasonForm.remark" type="textarea" :rows="3" :placeholder="`请填写${reasonLabel}`" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reasonVisible = false">取消</el-button>
        <el-button type="danger" :loading="submitting" @click="submitReason">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="createVisible" title="代业主报修" width="640px" destroy-on-close>
      <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-width="100px">
        <el-form-item label="报修房屋" prop="houseId">
          <HouseSelect v-model="createForm.houseId" style="width: 100%" />
        </el-form-item>
        <el-form-item label="联系人" prop="contactName">
          <el-input v-model="createForm.contactName" placeholder="联系人姓名" />
        </el-form-item>
        <el-form-item label="联系电话" prop="contactPhone">
          <el-input v-model="createForm.contactPhone" placeholder="联系电话" maxlength="11" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="报修类型" prop="repairType">
              <el-select v-model="createForm.repairType" style="width: 100%">
                <el-option v-for="item in repairTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="紧急程度" prop="urgency">
              <el-select v-model="createForm.urgency" style="width: 100%">
                <el-option v-for="item in urgencyOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="期望上门">
          <el-date-picker
            v-model="createForm.expectTime"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="期望上门时间"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="问题描述" prop="description">
          <el-input v-model="createForm.description" type="textarea" :rows="3" placeholder="请描述报修问题" />
        </el-form-item>
        <el-form-item label="现场图片">
          <div class="upload-box">
            <div v-for="(url, index) in createForm.images" :key="url" class="upload-item">
              <el-image :src="url" fit="cover" :preview-src-list="createForm.images" :initial-index="index" />
              <el-icon class="upload-item__remove" @click="createForm.images.splice(index, 1)">
                <CircleClose />
              </el-icon>
            </div>
            <el-upload
              :show-file-list="false"
              :http-request="handleUpload"
              accept="image/*"
              :disabled="createForm.images.length >= 6"
            >
              <div class="upload-trigger">
                <el-icon><Plus /></el-icon>
              </div>
            </el-upload>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitCreate">提交报修</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="工单详情" size="820px" destroy-on-close>
      <div v-loading="detailLoading">
        <template v-if="detail">
          <el-descriptions :column="3" border size="small">
            <el-descriptions-item label="工单号">{{ detail.orderNo }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="tagTypeOf(repairStatusOptions, detail.status)" size="small">
                {{ detail.statusLabel || labelOf(repairStatusOptions, detail.status) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="紧急程度">
              <el-tag :type="tagTypeOf(urgencyOptions, detail.urgency)" size="small" effect="dark">
                {{ detail.urgencyLabel || labelOf(urgencyOptions, detail.urgency) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="房屋">{{ detail.houseNo }}</el-descriptions-item>
            <el-descriptions-item label="业主">{{ detail.ownerName }}</el-descriptions-item>
            <el-descriptions-item label="联系电话">{{ detail.contactPhone || detail.maskedPhone }}</el-descriptions-item>
            <el-descriptions-item label="报修类型">{{ labelOf(repairTypeOptions, detail.repairType) }}</el-descriptions-item>
            <el-descriptions-item label="维修工">{{ detail.assigneeName || '未派单' }}</el-descriptions-item>
            <el-descriptions-item label="报修时间">{{ formatDateTime(detail.createdAt) }}</el-descriptions-item>
            <el-descriptions-item label="期望上门">{{ formatDateTime(detail.expectTime) }}</el-descriptions-item>
            <el-descriptions-item label="完成时间">{{ formatDateTime(detail.finishTime) }}</el-descriptions-item>
            <el-descriptions-item label="业主评分">{{ detail.rating ? `${detail.rating} 星` : '-' }}</el-descriptions-item>
            <el-descriptions-item label="问题描述" :span="3">{{ detail.description }}</el-descriptions-item>
            <el-descriptions-item label="派单说明" :span="3">{{ detail.dispatchRemark || '-' }}</el-descriptions-item>
            <el-descriptions-item v-if="detail.rejectReason" label="驳回原因" :span="3">
              {{ detail.rejectReason }}
            </el-descriptions-item>
            <el-descriptions-item v-if="detail.acceptComment" label="验收意见" :span="3">
              {{ detail.acceptComment }}
            </el-descriptions-item>
          </el-descriptions>

          <div v-if="detail.images && detail.images.length" class="detail-section">
            <div class="detail-section__title">现场图片</div>
            <div class="image-list">
              <el-image
                v-for="(url, index) in detail.images"
                :key="url"
                :src="url"
                fit="cover"
                class="image-item"
                :preview-src-list="detail.images"
                :initial-index="index"
                preview-teleported
              />
            </div>
          </div>

          <div class="detail-section">
            <div class="detail-section__title">工单费用</div>
            <template v-if="detail.fee">
              <el-descriptions :column="4" border size="small">
                <el-descriptions-item label="材料费">{{ formatMoney(detail.fee.materialFee) }}</el-descriptions-item>
                <el-descriptions-item label="人工费">{{ formatMoney(detail.fee.laborFee) }}</el-descriptions-item>
                <el-descriptions-item label="其他费用">{{ formatMoney(detail.fee.otherFee) }}</el-descriptions-item>
                <el-descriptions-item label="合计">
                  <span class="money">{{ formatMoney(detail.fee.totalFee) }}</span>
                </el-descriptions-item>
                <el-descriptions-item label="费用说明" :span="2">{{ detail.fee.itemDesc || '-' }}</el-descriptions-item>
                <el-descriptions-item label="确认状态">
                  <el-tag :type="detail.fee.confirmed ? 'success' : 'warning'" size="small">
                    {{ detail.fee.confirmed ? '已确认' : '待确认' }}
                  </el-tag>
                </el-descriptions-item>
                <el-descriptions-item label="确认人">
                  {{ detail.fee.confirmName || '-' }}
                </el-descriptions-item>
              </el-descriptions>
              <div class="fee-bill">
                <span>关联账单：</span>
                <span v-if="detail.billNo">{{ detail.billNo }}</span>
                <span v-else class="text-muted">暂无（费用确认后自动生成）</span>
              </div>
            </template>
            <el-empty v-else description="维修工尚未提交费用" :image-size="60" />
          </div>

          <div class="detail-section">
            <div class="detail-section__title">处理记录</div>
            <el-timeline v-if="detail.logs && detail.logs.length">
              <el-timeline-item
                v-for="(log, index) in detail.logs"
                :key="index"
                :timestamp="formatDateTime(log.createdAt)"
                placement="top"
              >
                <div class="log-title">
                  {{ log.action }}
                  <span class="text-muted small">
                    {{ log.fromStatus ? `${log.fromStatus} → ` : '' }}{{ log.toStatus }}
                  </span>
                </div>
                <div class="text-muted small">
                  操作人：{{ log.operatorName || '-' }}
                  <span v-if="log.remark">｜{{ log.remark }}</span>
                </div>
              </el-timeline-item>
            </el-timeline>
            <el-empty v-else description="暂无处理记录" :image-size="60" />
          </div>

          <div v-if="detail.attachments && detail.attachments.length" class="detail-section">
            <div class="detail-section__title">附件</div>
            <div class="image-list">
              <el-image
                v-for="(item, index) in detail.attachments"
                :key="item.id"
                :src="item.fileUrl"
                fit="cover"
                class="image-item"
                :preview-src-list="detail.attachments.map((att) => att.fileUrl)"
                :initial-index="index"
                preview-teleported
              />
            </div>
          </div>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, type FormInstance, type FormRules, type UploadRequestOptions } from 'element-plus'
import { ArrowDown, CircleClose, Plus, RefreshRight, Search } from '@element-plus/icons-vue'
import TablePager from '@/components/TablePager.vue'
import HouseSelect from '@/components/HouseSelect.vue'
import {
  assignRepairOrder,
  changeRepairStatus,
  createRepairOrder,
  fetchRepairOrderDetail,
  fetchRepairOrders,
  fetchWorkers
} from '@/api/repair'
import { uploadFile } from '@/api/system'
import type { RepairOrder, RepairOrderDetail, RepairQuery, RepairWorker } from '@/types/repair'
import { formatDateTime, formatMoney, nowDateTime } from '@/utils/format'
import {
  labelOf,
  repairStatusOptions,
  repairTypeOptions,
  tagTypeOf,
  urgencyOptions
} from '@/utils/dict'

const loading = ref(false)
const submitting = ref(false)
const rows = ref<RepairOrder[]>([])
const total = ref(0)
const workers = ref<RepairWorker[]>([])
const dateRange = ref<[string, string] | null>(null)

const query = reactive<RepairQuery>({
  status: '',
  urgency: '',
  repairType: '',
  assigneeId: null,
  keyword: '',
  page: 1,
  size: 10
})

const assignVisible = ref(false)
const assignMode = ref<'assign' | 'transfer'>('assign')
const assignFormRef = ref<FormInstance>()
const currentOrder = ref<RepairOrder | null>(null)
const assignForm = reactive<{ assigneeId: number | null; remark: string }>({
  assigneeId: null,
  remark: ''
})

const assignRules: FormRules = {
  assigneeId: [{ required: true, message: '请选择维修工', trigger: 'change' }]
}

const reasonVisible = ref(false)
const reasonMode = ref<'reject' | 'cancel'>('reject')
const reasonFormRef = ref<FormInstance>()
const reasonForm = reactive({ remark: '' })
const reasonRules: FormRules = {
  remark: [{ required: true, message: '请填写原因', trigger: 'blur' }]
}

const reasonTitle = ref('驳回工单')
const reasonLabel = ref('驳回原因')

const createVisible = ref(false)
const createFormRef = ref<FormInstance>()
const createForm = reactive({
  houseId: null as number | null,
  contactName: '',
  contactPhone: '',
  repairType: 'WATER_ELECTRIC',
  urgency: 'NORMAL',
  expectTime: nowDateTime(),
  description: '',
  images: [] as string[]
})

const createRules: FormRules = {
  houseId: [{ required: true, message: '请选择报修房屋', trigger: 'change' }],
  contactName: [{ required: true, message: '请输入联系人', trigger: 'blur' }],
  contactPhone: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  repairType: [{ required: true, message: '请选择报修类型', trigger: 'change' }],
  description: [{ required: true, message: '请填写问题描述', trigger: 'blur' }]
}

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<RepairOrderDetail | null>(null)

function canTransfer(status: string): boolean {
  return ['ASSIGNED', 'ACCEPTED', 'PROCESSING'].includes(status)
}

async function loadData(): Promise<void> {
  loading.value = true
  const params: RepairQuery = {
    ...query,
    start: dateRange.value?.[0],
    end: dateRange.value?.[1]
  }
  try {
    const result = await fetchRepairOrders(params)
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
  query.status = ''
  query.urgency = ''
  query.repairType = ''
  query.assigneeId = null
  query.keyword = ''
  dateRange.value = null
  query.page = 1
  loadData()
}

function openAssign(row: RepairOrder): void {
  currentOrder.value = row
  assignMode.value = 'assign'
  assignForm.assigneeId = null
  assignForm.remark = ''
  assignVisible.value = true
}

function openTransfer(row: RepairOrder): void {
  currentOrder.value = row
  assignMode.value = 'transfer'
  assignForm.assigneeId = row.assigneeId ?? null
  assignForm.remark = ''
  assignVisible.value = true
}

async function submitAssign(): Promise<void> {
  if (!assignFormRef.value || !currentOrder.value) return
  const valid = await assignFormRef.value.validate().catch(() => false)
  if (!valid || !assignForm.assigneeId) return
  submitting.value = true
  try {
    if (assignMode.value === 'assign') {
      await assignRepairOrder(currentOrder.value.id, {
        assigneeId: assignForm.assigneeId,
        dispatchRemark: assignForm.remark
      })
      ElMessage.success('派单成功')
    } else {
      await changeRepairStatus(currentOrder.value.id, {
        status: 'ASSIGNED',
        assigneeId: assignForm.assigneeId,
        remark: assignForm.remark
      })
      ElMessage.success('转派成功')
    }
    assignVisible.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

function openReason(row: RepairOrder, mode: 'reject' | 'cancel'): void {
  currentOrder.value = row
  reasonMode.value = mode
  reasonTitle.value = mode === 'reject' ? '驳回工单' : '取消工单'
  reasonLabel.value = mode === 'reject' ? '驳回原因' : '取消原因'
  reasonForm.remark = ''
  reasonVisible.value = true
}

async function submitReason(): Promise<void> {
  if (!reasonFormRef.value || !currentOrder.value) return
  const valid = await reasonFormRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await changeRepairStatus(currentOrder.value.id, {
      status: reasonMode.value === 'reject' ? 'REJECTED' : 'CANCELLED',
      remark: reasonForm.remark
    })
    ElMessage.success(reasonMode.value === 'reject' ? '工单已驳回' : '工单已取消')
    reasonVisible.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

function onMoreCommand(command: string, row: RepairOrder): void {
  if (command === 'reject') openReason(row, 'reject')
  if (command === 'cancel') openReason(row, 'cancel')
}

function openCreate(): void {
  createForm.houseId = null
  createForm.contactName = ''
  createForm.contactPhone = ''
  createForm.repairType = 'WATER_ELECTRIC'
  createForm.urgency = 'NORMAL'
  createForm.expectTime = nowDateTime()
  createForm.description = ''
  createForm.images = []
  createVisible.value = true
}

async function handleUpload(options: UploadRequestOptions): Promise<void> {
  try {
    const url = await uploadFile(options.file)
    createForm.images.push(url)
    ElMessage.success('图片上传成功')
  } catch {
    ElMessage.error('图片上传失败')
  }
}

async function submitCreate(): Promise<void> {
  if (!createFormRef.value) return
  const valid = await createFormRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await createRepairOrder({ ...createForm })
    ElMessage.success('报修工单已提交')
    createVisible.value = false
    query.page = 1
    loadData()
  } finally {
    submitting.value = false
  }
}

async function openDetail(row: RepairOrder): Promise<void> {
  detailVisible.value = true
  detailLoading.value = true
  detail.value = null
  try {
    detail.value = await fetchRepairOrderDetail(row.id)
  } finally {
    detailLoading.value = false
  }
}

onMounted(async () => {
  workers.value = await fetchWorkers().catch(() => [] as RepairWorker[])
  loadData()
})
</script>

<style scoped>
.small {
  font-size: 12px;
}

.image-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.image-item {
  width: 96px;
  height: 96px;
  border-radius: 8px;
  border: 1px solid var(--pm-border);
  cursor: pointer;
}

.fee-bill {
  margin-top: 10px;
  font-size: 13px;
}

.log-title {
  font-size: 13.5px;
  font-weight: 600;
}

.upload-box {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.upload-item {
  position: relative;
  width: 88px;
  height: 88px;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid var(--pm-border);
}

.upload-item :deep(.el-image) {
  width: 100%;
  height: 100%;
}

.upload-item__remove {
  position: absolute;
  top: 2px;
  right: 2px;
  color: #f56c6c;
  background: #fff;
  border-radius: 50%;
  cursor: pointer;
  font-size: 16px;
}

.upload-trigger {
  width: 88px;
  height: 88px;
  border: 1px dashed var(--el-border-color);
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--pm-text-secondary);
  transition: border-color 0.2s;
}

.upload-trigger:hover {
  border-color: var(--pm-primary);
  color: var(--pm-primary);
}
</style>
