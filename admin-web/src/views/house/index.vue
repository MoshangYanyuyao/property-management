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
          <el-select v-model="query.communityId" placeholder="全部小区" clearable style="width: 180px" @change="onCommunityChange">
            <el-option v-for="item in communities" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="楼栋">
          <el-select v-model="query.buildingId" placeholder="全部楼栋" clearable style="width: 140px">
            <el-option v-for="item in buildings" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键字">
          <el-input v-model="query.keyword" placeholder="房屋编号 / 业主姓名" clearable style="width: 220px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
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
        <el-table-column label="车位号" width="160">
          <template #default="{ row }">
            <template v-if="row.parkingNo">
              <span class="parking-no">{{ row.parkingNo }}</span>
              <span v-if="row.parkingCount > 1" class="parking-more">等 {{ row.parkingCount }} 个</span>
              <el-button link type="primary" size="small" @click="viewParking(row)">查看</el-button>
            </template>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>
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
              <el-select v-model="form.communityId" placeholder="请选择小区" disabled>
                <el-option v-for="item in communities" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
              <div class="form-tip">单小区部署，小区信息已锁定</div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="楼栋" prop="buildingId">
              <el-select v-model="form.buildingId" placeholder="由房屋编号自动识别" disabled>
                <el-option v-for="item in formBuildings" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
              <div class="form-tip">现有楼栋：{{ buildingNames || '暂无' }}</div>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="房屋编号" prop="houseNo">
              <el-input
                v-model="form.houseNo"
                placeholder="YGHY-001-1201"
                clearable
                @input="onHouseNoInput"
                @blur="onHouseNoInput"
              />
              <div class="form-tip">
                规则：小区码-3位楼栋号-房号，例如 {{ houseCodeSample }}；楼栋、楼层由编号自动识别
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="单元" prop="unitNo">
              <el-input v-model="form.unitNo" placeholder="如 1" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="房号" prop="roomNo">
              <el-input v-model="form.roomNo" placeholder="如 1201" @input="onRoomNoInput" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="楼层" prop="floorNo">
              <el-input :model-value="form.floorNo ? form.floorNo + ' 层' : ''" disabled placeholder="按房号自动识别" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="面积(㎡)" prop="area">
              <el-input-number v-model="form.area" :min="0" :precision="2" :step="1" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="户型" prop="houseType">
              <el-select
                v-model="form.houseType"
                placeholder="选择或输入，如 三室"
                filterable
                style="width: 100%"
              >
                <el-option v-for="item in houseTypeOptions" :key="item" :label="item" :value="item" />
              </el-select>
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
              <el-input v-model="form.parkingNo" placeholder="如 P-A-303" />
              <div class="form-tip">保存后自动登记到车位管理，可在那里追加其他车位</div>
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

        <div class="detail-section__title" style="margin-top: 20px">
          业主列表
          <span class="detail-section__hint">点击卡片选中后可编辑或解绑</span>
        </div>
        <el-empty v-if="!houseOwners.length" description="该房屋暂未绑定业主" :image-size="72" />
        <div v-else class="owner-list">
          <div
            v-for="row in houseOwners"
            :key="row.ownerId"
            class="owner-item"
            :class="{ 'is-active': selectedOwnerId === row.ownerId }"
            @click="selectedOwnerId = row.ownerId"
          >
            <div class="owner-grid">
              <div class="owner-field">
                <span class="owner-field__label">业主姓名</span>
                <span class="owner-field__value">{{ row.ownerName }}</span>
              </div>
              <div class="owner-field">
                <span class="owner-field__label">关系</span>
                <span class="owner-field__value">{{ labelOf(relationOptions, row.relation) }}</span>
              </div>
              <div class="owner-field">
                <span class="owner-field__label">联系电话</span>
                <span class="owner-field__value">
                  <span class="phone-text">{{ revealedPhone[row.ownerId] && row.phone ? row.phone : '***********' }}</span>
                  <el-button
                    v-if="row.phone"
                    link
                    type="primary"
                    size="small"
                    class="phone-eye"
                    :icon="View"
                    :title="revealedPhone[row.ownerId] ? '隐藏号码' : '查看完整号码'"
                    @click.stop="togglePhone(row.ownerId)"
                  />
                  <span v-else class="phone-eye phone-eye--placeholder" />
                </span>
              </div>
              <div class="owner-field">
                <span class="owner-field__label">主业主</span>
                <span class="owner-field__value">
                  <el-tag v-if="row.primaryFlag" type="success" size="small">是</el-tag>
                  <span v-else class="text-muted">否</span>
                </span>
              </div>
            </div>
          </div>
        </div>

        <div class="owner-actions">
          <el-button v-perm="'owner:save'" type="primary" :disabled="!selectedOwner" @click="openOwnerEdit(selectedOwner as HouseOwner)">
            编辑业主
          </el-button>
          <el-button
            v-perm="'owner:bind'"
            type="danger"
            plain
            :disabled="!selectedOwner"
            @click="unbindOwner(selectedOwner as HouseOwner)"
          >
            解绑房屋
          </el-button>
        </div>
      </div>
    </el-drawer>

    <el-dialog v-model="parkingVisible" title="房屋车位" width="560px" destroy-on-close>
      <div v-loading="parkingLoading">
        <div class="text-muted parking-dialog__head">
          {{ parkingHouse?.houseNo }} · 共 {{ parkingRows.length }} 个车位（一户可多车位）
        </div>
        <el-table :data="parkingRows" border size="small" empty-text="该房屋暂未绑定车位">
          <el-table-column prop="spaceNo" label="车位号" width="120" />
          <el-table-column prop="parkingTypeLabel" label="类型" width="100" />
          <el-table-column label="月租(元)" width="100" align="right">
            <template #default="{ row }">{{ formatAmount(row.monthlyFee) }}</template>
          </el-table-column>
          <el-table-column prop="statusLabel" label="状态" width="90" align="center" />
        </el-table>
      </div>
      <template #footer>
        <el-button @click="parkingVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="ownerFormVisible" title="编辑业主信息" width="460px" destroy-on-close>
      <el-form ref="ownerFormRef" :model="ownerForm" :rules="ownerRules" label-width="80px">
        <el-form-item label="姓名" prop="name">
          <el-input v-model="ownerForm.name" placeholder="业主姓名" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="ownerForm.phone" placeholder="11 位手机号" maxlength="11" />
        </el-form-item>
        <el-form-item label="身份证">
          <el-input v-model="ownerForm.idCard" placeholder="选填" maxlength="18" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="ownerForm.remark" type="textarea" :rows="2" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="ownerFormVisible = false">取消</el-button>
        <el-button type="primary" :loading="ownerSubmitting" @click="submitOwnerEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Plus, RefreshRight, Search, View } from '@element-plus/icons-vue'
import TablePager from '@/components/TablePager.vue'
import {
  createHouse,
  deleteHouse,
  fetchBuildings,
  fetchCommunities,
  fetchHouseDetail,
  fetchHouses,
  fetchOwners,
  unbindOwnerHouse,
  updateHouse,
  updateOwner
} from '@/api/base'
import { fetchParkingSpaces } from '@/api/parking'
import type { Building, Community, House, HouseForm, HouseOwner, HouseQuery, Parking } from '@/types/base'
import { formatAmount } from '@/utils/format'
import { houseStatusOptions, houseTypeOptions, labelOf, relationOptions, tagTypeOf } from '@/utils/dict'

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
  buildingId: [{ required: true, message: '该楼栋不存在，请先在楼栋资料中维护', trigger: 'change' }],
  houseNo: [
    { required: true, message: '请输入房屋编号', trigger: 'blur' },
    {
      pattern: /^[A-Za-z]{2,8}-\d{3}-\d{3,4}$/,
      message: '格式应为 YGHY-001-1201（小区码-3位楼栋号-房号）',
      trigger: 'blur'
    }
  ],
  unitNo: [{ required: true, message: '请填写单元', trigger: 'blur' }],
  roomNo: [{ pattern: /^\d{3,4}$/, message: '房号应为 3~4 位数字，如 1201', trigger: 'blur' }],
  area: [{ required: true, message: '请输入房屋面积', trigger: 'blur' }],
  houseType: [{ required: true, message: '请选择户型', trigger: 'change' }],
  parkingNo: [{ required: true, message: '请填写车位号', trigger: 'blur' }],
  status: [{ required: true, message: '请选择房屋状态', trigger: 'change' }]
}

const buildingNames = computed(() => formBuildings.value.map((item) => item.name).filter(Boolean).join('、'))

/** 房屋编号示例（单小区码，可在 application.yaml property.community.code 配置） */
const houseCodeSample = 'YGHY-001-1201'

const ownerDrawerVisible = ref(false)
const ownerLoading = ref(false)
const currentHouse = ref<House | null>(null)
const houseOwners = ref<HouseOwner[]>([])
/** 车位查看弹窗（一户可多车位） */
const parkingVisible = ref(false)
const parkingLoading = ref(false)
const parkingHouse = ref<House | null>(null)
const parkingRows = ref<Parking[]>([])
/** 管理员可见完整手机号，通过小眼睛逐个切换 */
const revealedPhone = reactive<Record<number, boolean>>({})
const selectedOwnerId = ref<number | null>(null)
const selectedOwner = computed(() => houseOwners.value.find((item) => item.ownerId === selectedOwnerId.value) ?? null)

const ownerFormVisible = ref(false)
const ownerSubmitting = ref(false)
const ownerFormRef = ref<FormInstance>()
const editingOwnerId = ref<number | null>(null)
const ownerForm = reactive({ name: '', phone: '', idCard: '', remark: '' })
const ownerRules: FormRules = {
  name: [{ required: true, message: '请输入业主姓名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的 11 位手机号', trigger: 'blur' }
  ]
}


function togglePhone(ownerId: number): void {
  revealedPhone[ownerId] = !revealedPhone[ownerId]
}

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

const HOUSE_NO_PATTERN = /^([A-Za-z]{2,8})-(\d{3})-(\d{3,4})$/

/** 房号推导楼层：1201 → 12 层，101 → 1 层 */
function floorOf(roomNo: string): number {
  const digits = (roomNo || '').replace(/\D/g, '')
  const value = Number(digits || '0')
  return digits.length >= 3 ? Math.max(1, Math.floor(value / 100)) : Math.max(1, value)
}

/** 输入房屋编号后自动识别楼栋、房号与楼层 */
function onHouseNoInput(): void {
  form.houseNo = (form.houseNo || '').trim().toUpperCase()
  const matched = form.houseNo.match(HOUSE_NO_PATTERN)
  if (!matched) return
  const buildingNo = Number(matched[2])
  form.roomNo = matched[3]
  form.floorNo = floorOf(matched[3])
  const hit = formBuildings.value.find((item) => (item.name || '').trim().startsWith(buildingNo + '栋'))
  form.buildingId = hit ? hit.id : formBuildings.value[buildingNo - 1]?.id ?? null
}

/** 修改房号时同步回写编号与楼层 */
function onRoomNoInput(): void {
  const roomNo = (form.roomNo || '').trim()
  const matched = (form.houseNo || '').match(HOUSE_NO_PATTERN)
  if (!matched || !/^\d{3,4}$/.test(roomNo)) return
  form.floorNo = floorOf(roomNo)
  form.houseNo = `${matched[1]}-${matched[2]}-${roomNo}`
}

async function openCreate(): Promise<void> {
  editingId.value = null
  Object.assign(form, defaultForm())
  const communityId = communities.value[0]?.id ?? null
  form.communityId = communityId
  formBuildings.value = communityId ? await fetchBuildings(communityId).catch(() => []) : []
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
  if (!form.buildingId) {
    const matched = (form.houseNo || '').match(HOUSE_NO_PATTERN)
    ElMessage.error(
      matched
        ? `未找到 ${Number(matched[2])}栋，当前小区仅有：${buildingNames.value || '暂无楼栋'}，请先维护楼栋资料`
        : '请先按规则输入房屋编号，系统会自动识别楼栋'
    )
    return
  }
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

async function viewParking(row: House): Promise<void> {
  parkingHouse.value = row
  parkingVisible.value = true
  parkingLoading.value = true
  parkingRows.value = []
  try {
    const result = await fetchParkingSpaces({ houseId: row.id, page: 1, size: 50 })
    parkingRows.value = result.records
  } finally {
    parkingLoading.value = false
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
    selectedOwnerId.value = houseOwners.value.find((item) => item.primaryFlag)?.ownerId ?? houseOwners.value[0]?.ownerId ?? null
  } finally {
    ownerLoading.value = false
  }
}

async function reloadCurrentHouse(): Promise<void> {
  if (!currentHouse.value) return
  const detail = await fetchHouseDetail(currentHouse.value.id)
  currentHouse.value = { ...detail }
  houseOwners.value = detail.owners ?? []
  if (!houseOwners.value.some((item) => item.ownerId === selectedOwnerId.value)) {
    selectedOwnerId.value = houseOwners.value.find((item) => item.primaryFlag)?.ownerId ?? houseOwners.value[0]?.ownerId ?? null
  }
}

async function openOwnerEdit(row: HouseOwner): Promise<void> {
  const result = await fetchOwners({ keyword: row.ownerName, page: 1, size: 200 })
  const owner = result.records.find((item) => item.id === row.ownerId)
  editingOwnerId.value = row.ownerId
  Object.assign(ownerForm, {
    name: owner?.name ?? row.ownerName,
    phone: owner?.phone ?? '',
    idCard: '',
    remark: owner?.remark ?? ''
  })
  ownerFormVisible.value = true
}

async function submitOwnerEdit(): Promise<void> {
  if (!ownerFormRef.value || !editingOwnerId.value) return
  const valid = await ownerFormRef.value.validate().catch(() => false)
  if (!valid) return
  ownerSubmitting.value = true
  try {
    await updateOwner(editingOwnerId.value, { ...ownerForm })
    ElMessage.success('业主信息已更新')
    ownerFormVisible.value = false
    await reloadCurrentHouse()
    loadData()
  } finally {
    ownerSubmitting.value = false
  }
}

async function unbindOwner(row: HouseOwner): Promise<void> {
  if (!currentHouse.value) return
  try {
    await ElMessageBox.confirm(
      `确定将业主「${row.ownerName}」与房屋「${currentHouse.value.houseNo}」解绑吗？`,
      '解绑确认',
      { type: 'warning', confirmButtonText: '解绑', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  await unbindOwnerHouse(row.ownerId, currentHouse.value.id)
  ElMessage.success('已解绑')
  await reloadCurrentHouse()
  loadData()
}

onMounted(async () => {
  await loadCommunities()
  loadData()
})
</script>

<style scoped>
.form-tip {
  margin-top: 2px;
  font-size: 12px;
  line-height: 1.5;
  color: var(--pm-text-secondary);
}

.phone-text {
  display: inline-block;
  width: 106px;
  font-family: ui-monospace, Consolas, 'Courier New', monospace;
  font-variant-numeric: tabular-nums;
  letter-spacing: 0.5px;
}

.phone-eye {
  width: 24px;
  padding: 0;
  margin-left: 2px;
}

.phone-eye--placeholder {
  display: inline-block;
}

.detail-section__hint {
  margin-left: 8px;
  font-size: 12px;
  font-weight: 400;
  color: var(--pm-text-secondary);
}

.owner-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.owner-item {
  padding: 10px 12px;
  background: #fafbfd;
  border: 1px solid var(--pm-border);
  border-radius: var(--pm-radius);
  cursor: pointer;
  transition: border-color 0.2s, background 0.2s;
}

.owner-item:hover {
  border-color: #b9cbf5;
}

.owner-item.is-active {
  background: #f2f6ff;
  border-color: var(--el-color-primary);
}

.owner-grid {
  display: grid;
  grid-template-columns: 1fr 0.9fr 1.3fr 0.7fr;
  gap: 8px 12px;
  align-items: center;
}

.owner-field {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.owner-field__label {
  font-size: 12px;
  color: var(--pm-text-secondary);
}

.owner-field__value {
  font-size: 13px;
  color: #16233b;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.owner-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px dashed var(--pm-border);
}

.parking-no {
  font-variant-numeric: tabular-nums;
}

.parking-more {
  margin: 0 4px;
  font-size: 12px;
  color: var(--pm-text-secondary);
}

.parking-dialog__head {
  margin-bottom: 10px;
  font-size: 13px;
}
</style>
