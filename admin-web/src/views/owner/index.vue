<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2 class="page-header__title">业主管理</h2>
        <p class="page-header__desc">维护业主档案，支持绑定 / 解绑房屋与查看名下房产</p>
      </div>
    </div>

    <div class="pm-card filter-bar">
      <el-form :inline="true" @submit.prevent>
        <el-form-item label="关键字">
          <el-input
            v-model="keyword"
            placeholder="业主姓名 / 手机号"
            clearable
            style="width: 240px"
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
          <span class="text-muted">共 {{ total }} 位业主</span>
        </div>
        <div class="table-toolbar__right">
          <el-button v-perm="'owner:save'" type="primary" :icon="Plus" @click="openCreate">新增业主</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="name" label="业主姓名" min-width="110" />
        <el-table-column label="联系电话" min-width="130">
          <template #default="{ row }">
            <span class="phone-text">{{ revealedPhone[row.id] && row.phone ? row.phone : '***********' }}</span>
            <el-button
              v-if="row.phone"
              link
              type="primary"
              size="small"
              class="phone-eye"
              :icon="View"
              :title="revealedPhone[row.id] ? '隐藏号码' : '查看完整号码'"
              @click="togglePhone(row.id)"
            />
          </template>
        </el-table-column>
        <el-table-column label="身份证号" min-width="170">
          <template #default="{ row }">
            <span>{{ row.idCardMasked || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="名下房屋" min-width="240">
          <template #default="{ row }">
            <template v-if="row.houses && row.houses.length">
              <el-tag
                v-for="house in row.houses"
                :key="house.houseId"
                size="small"
                type="info"
                class="house-tag"
              >
                {{ house.houseNo }}
              </el-tag>
            </template>
            <span v-else class="text-muted">暂无房屋</span>
          </template>
        </el-table-column>
        <el-table-column prop="houseCount" label="房屋数" width="90" align="center" />
        <el-table-column label="登记时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="viewHouses(row)">名下房屋</el-button>
            <el-button v-perm="'owner:bind'" link type="primary" @click="openBind(row)">绑定房屋</el-button>
            <el-button v-perm="'owner:save'" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-perm="'owner:save'" link type="danger" @click="removeOwner(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <TablePager v-model:page="page" v-model:size="size" :total="total" @change="loadData" />
    </div>

    <el-dialog
      v-model="formVisible"
      :title="editingId ? '编辑业主' : '新增业主'"
      width="520px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="业主姓名" prop="name">
          <el-input v-model="form.name" placeholder="请输入业主姓名" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入 11 位手机号" maxlength="11" />
        </el-form-item>
        <el-form-item label="身份证号" prop="idCard">
          <el-input v-model="form.idCard" placeholder="请输入身份证号（选填）" maxlength="18" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="备注信息" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="bindVisible" title="绑定房屋" width="480px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="业主">
          <el-input :model-value="currentOwner?.name" disabled />
        </el-form-item>
        <el-form-item label="房屋" required>
          <HouseSelect v-model="bindForm.houseId" style="width: 100%" />
        </el-form-item>
        <el-form-item label="与业主关系">
          <el-select v-model="bindForm.relation" style="width: 100%">
            <el-option v-for="item in relationOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="主业主">
          <el-switch v-model="bindForm.primaryFlag" :active-value="1" :inactive-value="0" />
          <span class="text-muted" style="margin-left: 10px">主业主将作为账单默认接收人</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="bindVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitBind">确定绑定</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="housesVisible" title="名下房屋" size="620px" destroy-on-close>
      <div v-loading="housesLoading">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="业主">{{ currentOwner?.name || '-' }}</el-descriptions-item>
          <el-descriptions-item label="联系电话">{{ currentOwner?.phone || '-' }}</el-descriptions-item>
        </el-descriptions>
        <div class="detail-section__title" style="margin-top: 18px">房屋列表</div>
        <el-table :data="ownerHouses" border size="small" empty-text="暂无绑定房屋">
          <el-table-column prop="houseNo" label="房屋编号" min-width="120" />
          <el-table-column prop="communityName" label="小区" min-width="120" />
          <el-table-column label="关系" width="100">
            <template #default="{ row }">{{ labelOf(relationOptions, row.relation) }}</template>
          </el-table-column>
          <el-table-column label="主业主" width="90" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.primaryFlag" type="success" size="small">是</el-tag>
              <span v-else class="text-muted">否</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="90" align="center">
            <template #default="{ row }">
              <el-button v-perm="'owner:bind'" link type="danger" @click="unbind(row)">解绑</el-button>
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
import { Plus, RefreshRight, Search, View } from '@element-plus/icons-vue'
import TablePager from '@/components/TablePager.vue'
import HouseSelect from '@/components/HouseSelect.vue'
import {
  bindOwnerHouse,
  createOwner,
  deleteOwner,
  fetchHouseDetail,
  fetchOwnerHouses,
  fetchOwners,
  unbindOwnerHouse,
  updateOwner
} from '@/api/base'
import type { Owner, OwnerForm, OwnerHouseItem } from '@/types/base'
import { formatDateTime } from '@/utils/format'
import { labelOf, relationOptions } from '@/utils/dict'

const loading = ref(false)
const submitting = ref(false)
const keyword = ref('')
const page = ref(1)
const size = ref(10)
const total = ref(0)
const rows = ref<Owner[]>([])
/** 手机号小眼睛：默认 11 个 *，点击显示完整号码 */
const revealedPhone = reactive<Record<number, boolean>>({})

function togglePhone(ownerId: number): void {
  revealedPhone[ownerId] = !revealedPhone[ownerId]
}

const formVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()
const form = reactive<OwnerForm>({ name: '', phone: '', idCard: '', remark: '' })

const rules: FormRules = {
  name: [{ required: true, message: '请输入业主姓名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ]
}

const bindVisible = ref(false)
const currentOwner = ref<Owner | null>(null)
const bindForm = reactive<{ houseId: number | null; relation: string; primaryFlag: number }>({
  houseId: null,
  relation: 'OWNER',
  primaryFlag: 1
})

const housesVisible = ref(false)
const housesLoading = ref(false)
const ownerHouses = ref<OwnerHouseItem[]>([])

async function loadData(): Promise<void> {
  loading.value = true
  try {
    const result = await fetchOwners({ keyword: keyword.value, page: page.value, size: size.value })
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
  page.value = 1
  loadData()
}

function openCreate(): void {
  editingId.value = null
  Object.assign(form, { name: '', phone: '', idCard: '', remark: '' })
  formVisible.value = true
}

function openEdit(row: Owner): void {
  editingId.value = row.id
  Object.assign(form, {
    name: row.name,
    phone: row.phone,
    idCard: '',
    remark: ''
  })
  formVisible.value = true
}

async function submitForm(): Promise<void> {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    if (editingId.value) {
      await updateOwner(editingId.value, { ...form })
      ElMessage.success('业主信息已更新')
    } else {
      await createOwner({ ...form })
      ElMessage.success('业主已创建')
    }
    formVisible.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

async function removeOwner(row: Owner): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `确定删除业主「${row.name}」吗？其名下房屋绑定关系将一并解除。`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  await deleteOwner(row.id)
  ElMessage.success('删除成功')
  if (rows.value.length === 1 && page.value > 1) page.value -= 1
  loadData()
}

function openBind(row: Owner): void {
  currentOwner.value = row
  bindForm.houseId = null
  bindForm.relation = 'OWNER'
  bindForm.primaryFlag = 1
  bindVisible.value = true
}

async function submitBind(): Promise<void> {
  if (!currentOwner.value) return
  if (!bindForm.houseId) {
    ElMessage.warning('请选择要绑定的房屋')
    return
  }
  const houseId = bindForm.houseId
  const detail = await fetchHouseDetail(houseId).catch(() => null)
  const others = (detail?.owners ?? []).filter((item) => item.ownerId !== currentOwner.value?.id)
  if (others.length) {
    const names = others.map((item) => item.ownerName).filter(Boolean).join('、')
    let replace = false
    try {
      await ElMessageBox.confirm(
        `房屋「${detail?.houseNo ?? ''}」已绑定业主：${names}。请选择处理方式：追加为共同业主，或替换原业主（原业主将被解绑）。`,
        '房屋已有业主',
        {
          distinguishCancelAndClose: true,
          confirmButtonText: '追加为共同业主',
          cancelButtonText: '替换原业主',
          type: 'warning'
        }
      )
    } catch (action) {
      if (action === 'cancel') {
        replace = true
      } else {
        return
      }
    }
    if (replace) {
      submitting.value = true
      try {
        for (const owner of others) {
          await unbindOwnerHouse(owner.ownerId, houseId)
        }
      } finally {
        submitting.value = false
      }
      bindForm.primaryFlag = 1
    }
  }
  submitting.value = true
  try {
    await bindOwnerHouse({
      ownerId: currentOwner.value.id,
      houseId,
      relation: bindForm.relation,
      primaryFlag: bindForm.primaryFlag
    })
    ElMessage.success('绑定成功')
    bindVisible.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

async function viewHouses(row: Owner): Promise<void> {
  currentOwner.value = row
  housesVisible.value = true
  housesLoading.value = true
  ownerHouses.value = []
  try {
    ownerHouses.value = await fetchOwnerHouses(row.id)
  } finally {
    housesLoading.value = false
  }
}

async function unbind(row: OwnerHouseItem): Promise<void> {
  if (!currentOwner.value) return
  try {
    await ElMessageBox.confirm(`确定解绑房屋「${row.houseNo}」吗？`, '解绑确认', {
      type: 'warning',
      confirmButtonText: '解绑',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  await unbindOwnerHouse(currentOwner.value.id, row.houseId)
  ElMessage.success('已解绑')
  housesVisible.value = false
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.house-tag {
  margin: 0 6px 4px 0;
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
</style>
