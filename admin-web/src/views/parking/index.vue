<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2 class="page-header__title">车位管理</h2>
        <p class="page-header__desc">一户一车位：车位与房屋绑定，绑定后自动回写房屋的车位号</p>
      </div>
    </div>

    <div class="pm-card filter-bar">
      <el-form :inline="true" :model="query" @submit.prevent>
        <el-form-item label="车位编号">
          <el-input v-model="query.keyword" placeholder="如 P-A-101" clearable style="width: 180px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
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
          <span class="text-muted">共 {{ total }} 个车位</span>
        </div>
        <div class="table-toolbar__right">
          <el-button v-perm="'parking:save'" type="primary" :icon="Plus" @click="openCreate">新增车位</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="spaceNo" label="车位编号" width="130" />
        <el-table-column prop="communityName" label="小区" min-width="120" show-overflow-tooltip />
        <el-table-column prop="houseNo" label="绑定房屋" min-width="150" show-overflow-tooltip />
        <el-table-column label="业主" min-width="130">
          <template #default="{ row }">
            <span v-if="row.ownerName">{{ row.ownerName }}（{{ row.ownerPhoneMasked }}）</span>
            <span v-else class="text-muted">未绑定</span>
          </template>
        </el-table-column>
        <el-table-column prop="parkingTypeLabel" label="车位类型" width="110" />
        <el-table-column label="月租(元)" width="110" align="right">
          <template #default="{ row }">{{ formatMoney(row.monthlyFee) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'IN_USE' ? 'success' : row.status === 'IDLE' ? 'info' : 'warning'">
              {{ row.statusLabel }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button v-perm="'parking:save'" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-perm="'parking:save'" link type="danger" @click="removeSpace(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <TablePager v-model:page="query.page" v-model:size="query.size" :total="total" @change="loadData" />
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑车位' : '新增车位'" width="520px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="绑定房屋" prop="houseId">
          <HouseSelect v-model="form.houseId" style="width: 100%" />
          <div class="form-tip">一个房屋只能绑定一个车位，已分配车位的房屋无法重复选择</div>
        </el-form-item>
        <el-form-item label="车位编号" prop="spaceNo">
          <el-input v-model="form.spaceNo" placeholder="如 P-A-101" />
        </el-form-item>
        <el-form-item label="车位类型" prop="parkingType">
          <el-select v-model="form.parkingType" style="width: 100%">
            <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="月租(元)" prop="monthlyFee">
          <el-input-number v-model="form.monthlyFee" :min="0" :precision="2" :step="10" controls-position="right" style="width: 100%" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" style="width: 100%">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="选填" />
        </el-form-item>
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
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Plus, RefreshRight, Search } from '@element-plus/icons-vue'
import TablePager from '@/components/TablePager.vue'
import HouseSelect from '@/components/HouseSelect.vue'
import { createParkingSpace, deleteParkingSpace, fetchParkingSpaces, updateParkingSpace } from '@/api/parking'
import type { Parking, ParkingForm, ParkingQuery } from '@/types/base'
import { formatMoney } from '@/utils/format'

const loading = ref(false)
const submitting = ref(false)
const rows = ref<Parking[]>([])
const total = ref(0)

const typeOptions = [
  { label: '固定车位', value: 'FIXED' },
  { label: '地面车位', value: 'GROUND' },
  { label: '地下车位', value: 'UNDERGROUND' },
  { label: '临停车位', value: 'TEMP' }
]
const statusOptions = [
  { label: '使用中', value: 'IN_USE' },
  { label: '空闲', value: 'IDLE' },
  { label: '已锁定', value: 'LOCKED' }
]

const query = reactive<ParkingQuery>({ keyword: '', status: '', page: 1, size: 10 })
const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()

const defaultForm = (): ParkingForm => ({
  houseId: null,
  spaceNo: '',
  parkingType: 'FIXED',
  monthlyFee: 80,
  status: 'IN_USE',
  remark: ''
})
const form = reactive<ParkingForm>(defaultForm())

const rules: FormRules = {
  houseId: [{ required: true, message: '请选择绑定房屋', trigger: 'change' }],
  spaceNo: [{ required: true, message: '请输入车位编号', trigger: 'blur' }],
  parkingType: [{ required: true, message: '请选择车位类型', trigger: 'change' }],
  status: [{ required: true, message: '请选择车位状态', trigger: 'change' }]
}

async function loadData(): Promise<void> {
  loading.value = true
  try {
    const result = await fetchParkingSpaces(query)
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
  query.keyword = ''
  query.status = ''
  query.page = 1
  loadData()
}

function openCreate(): void {
  editingId.value = null
  Object.assign(form, defaultForm())
  dialogVisible.value = true
}

function openEdit(row: Parking): void {
  editingId.value = row.id
  Object.assign(form, {
    houseId: row.houseId,
    spaceNo: row.spaceNo,
    parkingType: row.parkingType,
    monthlyFee: row.monthlyFee,
    status: row.status,
    remark: row.remark ?? ''
  })
  dialogVisible.value = true
}

async function submitForm(): Promise<void> {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    if (editingId.value) {
      await updateParkingSpace(editingId.value, { ...form })
      ElMessage.success('车位信息已更新')
    } else {
      await createParkingSpace({ ...form })
      ElMessage.success('车位已创建')
    }
    dialogVisible.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

async function removeSpace(row: Parking): Promise<void> {
  try {
    await ElMessageBox.confirm(`确定删除车位「${row.spaceNo}」吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  await deleteParkingSpace(row.id)
  ElMessage.success('删除成功')
  if (rows.value.length === 1 && query.page > 1) query.page -= 1
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.form-tip {
  margin-top: 2px;
  font-size: 12px;
  line-height: 1.5;
  color: var(--pm-text-secondary);
}
</style>
