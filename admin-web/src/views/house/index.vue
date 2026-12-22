<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2 class="page-header__title">房屋管理</h2>
        <p class="page-header__desc">维护小区楼栋房屋台账，支持业主绑定关系查看</p>
      </div>
    </div>

    <div class="pm-card filter-bar">
      <el-form :inline="true" :model="query" @submit.prevent>
        <el-form-item label="小区">
          <el-select v-model="query.communityId" placeholder="全部小区" clearable @change="onCommunityChange">
            <el-option v-for="item in communities" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="楼栋">
          <el-select v-model="query.buildingId" placeholder="全部楼栋" clearable>
            <el-option v-for="item in buildings" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键字">
          <el-input v-model="query.keyword" placeholder="房屋编号 / 业主姓名" clearable @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部状态" clearable>
            <el-option v-for="item in houseStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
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
          <span class="text-muted">共 {{ total }} 套房屋</span>
        </div>
        <div class="table-toolbar__right">
          <el-button v-perm="'house:save'" type="primary" :icon="Plus" @click="openCreate">新增房屋</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="houseNo" label="房屋编号" min-width="140" show-overflow-tooltip />
        <el-table-column prop="communityName" label="小区" min-width="130" show-overflow-tooltip />
        <el-table-column prop="buildingName" label="楼栋" min-width="90" />
        <el-table-column label="单元/房号" min-width="110">
          <template #default="{ row }">{{ row.unitNo || '-' }} / {{ row.roomNo || '-' }}</template>
        </el-table-column>
        <el-table-column prop="floorNo" label="楼层" width="80" align="center" />
        <el-table-column label="面积(㎡)" width="100" align="right">
          <template #default="{ row }">{{ formatAmount(row.area) }}</template>
        </el-table-column>
        <el-table-column prop="houseType" label="户型" width="110" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="tagTypeOf(houseStatusOptions, row.status)" effect="light">
              {{ row.statusLabel || labelOf(houseStatusOptions, row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="parkingNo" label="车位号" width="100" />
        <el-table-column prop="ownerNames" label="绑定业主" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.ownerNames">{{ row.ownerNames }}</span>
            <span v-else class="text-muted">未绑定</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="viewOwners(row)">查看业主</el-button>
            <el-button v-perm="'house:save'" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-perm="'house:delete'" link type="danger" @click="removeHouse(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <TablePager v-model:page="query.page" v-model:size="query.size" :total="total" @change="loadData" />
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑房屋' : '新增房屋'"
      width="640px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="小区" prop="communityId">
              <el-select v-model="form.communityId" placeholder="请选择小区" @change="onFormCommunityChange">
                <el-option v-for="item in communities" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="楼栋" prop="buildingId">
              <el-select v-model="form.buildingId" placeholder="请选择楼栋">
                <el-option v-for="item in formBuildings" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="房屋编号" prop="houseNo">
              <el-input v-model="form.houseNo" placeholder="如 A-1-101" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="单元" prop="unitNo">
              <el-input v-model="form.unitNo" placeholder="如 1单元" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="楼层" prop="floorNo">
              <el-input-number v-model="form.floorNo" :min="1" :max="99" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="房号" prop="roomNo">
              <el-input v-model="form.roomNo" placeholder="如 101" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="面积(㎡)" prop="area">
              <el-input-number v-model="form.area" :min="0" :precision="2" :step="1" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="户型" prop="houseType">
              <el-input v-model="form.houseType" placeholder="如 三室两厅" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="房屋状态" prop="status">
              <el-select v-model="form.status" placeholder="请选择状态">
                <el-option v-for="item in houseStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="车位号" prop="parkingNo">
              <el-input v-model="form.parkingNo" placeholder="如 P-0231" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="ownerDrawerVisible" title="绑定业主" size="560px" destroy-on-close>
      <div v-loading="ownerLoading">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="房屋编号">{{ currentHouse?.houseNo || '-' }}</el-descriptions-item>
          <el-descriptions-item label="小区">{{ currentHouse?.communityName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="楼栋/单元">{{ currentHouse?.buildingName || '-' }} / {{ currentHouse?.unitNo || '-' }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ currentHouse?.statusLabel || labelOf(houseStatusOptions, currentHouse?.status) }}</el-descriptions-item>
        </el-descriptions>

        <div class="detail-section__title" style="margin-top: 20px">业主列表</div>
        <el-table :data="houseOwners" border size="small" empty-text="该房屋暂未绑定业主">
          <el-table-column prop="ownerName" label="业主姓名" min-width="110" />
          <el-table-column prop="phone" label="联系电话" min-width="130" />
          <el-table-column label="关系" width="100">
            <template #default="{ row }">{{ labelOf(relationOptions, row.relation) }}</template>
          </el-table-column>
          <el-table-column label="主业主" width="90" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.primaryFlag" type="success" size="small">是</el-tag>
              <span v-else class="text-muted">否</span>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Plus, RefreshRight, Search } from '@element-plus/icons-vue'
import TablePager from '@/components/TablePager.vue'
import {
  createHouse,
  deleteHouse,
  fetchBuildings,
  fetchCommunities,
  fetchHouseDetail,
  fetchHouses,
  updateHouse
} from '@/api/base'
import type { Building, Community, House, HouseForm, HouseOwner, HouseQuery } from '@/types/base'
import { formatAmount } from '@/utils/format'
import { houseStatusOptions, labelOf, relationOptions, tagTypeOf } from '@/utils/dict'

const loading = ref(false)
const submitting = ref(false)
const communities = ref<Community[]>([])
const buildings = ref<Building[]>([])
const formBuildings = ref<Building[]>([])
const rows = ref<House[]>([])
const total = ref(0)

const query = reactive<HouseQuery>({
  communityId: null,
  buildingId: null,
  keyword: '',
  status: '',
  page: 1,
  size: 10
})

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()

const defaultForm = (): HouseForm => ({
  communityId: null,
  buildingId: null,
  houseNo: '',
  unitNo: '',
  floorNo: 1,
  roomNo: '',
  area: null,
  houseType: '',
  status: 'VACANT',
  parkingNo: ''
})

const form = reactive<HouseForm>(defaultForm())

const rules: FormRules = {
  communityId: [{ required: true, message: '请选择小区', trigger: 'change' }],
  buildingId: [{ required: true, message: '请选择楼栋', trigger: 'change' }],
  houseNo: [{ required: true, message: '请输入房屋编号', trigger: 'blur' }],
  area: [{ required: true, message: '请输入房屋面积', trigger: 'blur' }],
  status: [{ required: true, message: '请选择房屋状态', trigger: 'change' }]
}

const ownerDrawerVisible = ref(false)
const ownerLoading = ref(false)
const currentHouse = ref<House | null>(null)
const houseOwners = ref<HouseOwner[]>([])

async function loadCommunities(): Promise<void> {
  try {
    communities.value = await fetchCommunities()
  } catch {
    communities.value = []
  }
}

async function loadBuildings(communityId: number | null): Promise<void> {
  if (!communityId) {
    buildings.value = []
    return
  }
  try {
    buildings.value = await fetchBuildings(communityId)
  } catch {
    buildings.value = []
  }
}

async function loadData(): Promise<void> {
  loading.value = true
  try {
    const result = await fetchHouses(query)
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
  query.communityId = null
  query.buildingId = null
  query.keyword = ''
  query.status = ''
  query.page = 1
  buildings.value = []
  loadData()
}

function onCommunityChange(value: number | null): void {
  query.buildingId = null
  loadBuildings(value)
  search()
}

async function onFormCommunityChange(value: number | null): Promise<void> {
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
  formBuildings.value = buildings.value
  dialogVisible.value = true
}

async function openEdit(row: House): Promise<void> {
  editingId.value = row.id
  Object.assign(form, {
    communityId: row.communityId,
    buildingId: row.buildingId,
    houseNo: row.houseNo,
    unitNo: row.unitNo,
    floorNo: row.floorNo,
    roomNo: row.roomNo,
    area: row.area,
    houseType: row.houseType,
    status: row.status,
    parkingNo: row.parkingNo ?? ''
  })
  formBuildings.value = await fetchBuildings(row.communityId).catch(() => [])
  dialogVisible.value = true
}

async function submitForm(): Promise<void> {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    if (editingId.value) {
      await updateHouse(editingId.value, { ...form })
      ElMessage.success('房屋信息已更新')
    } else {
      await createHouse({ ...form })
      ElMessage.success('房屋已创建')
    }
    dialogVisible.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

async function removeHouse(row: House): Promise<void> {
  try {
    await ElMessageBox.confirm(`确定删除房屋「${row.houseNo}」吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  await deleteHouse(row.id)
  ElMessage.success('删除成功')
  if (rows.value.length === 1 && query.page > 1) query.page -= 1
  loadData()
}

async function viewOwners(row: House): Promise<void> {
  currentHouse.value = row
  ownerDrawerVisible.value = true
  ownerLoading.value = true
  houseOwners.value = []
  try {
    const detail = await fetchHouseDetail(row.id)
    currentHouse.value = { ...detail }
    houseOwners.value = detail.owners ?? []
  } finally {
    ownerLoading.value = false
  }
}

onMounted(async () => {
  await loadCommunities()
  loadData()
})
</script>
