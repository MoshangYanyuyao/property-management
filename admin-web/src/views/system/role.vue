<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2 class="page-header__title">角色权限</h2>
        <p class="page-header__desc">为角色勾选菜单与按钮权限点，用户菜单会按权限动态显示</p>
      </div>
    </div>

    <div class="pm-card">
      <el-table v-loading="loading" :data="roles" border stripe>
        <el-table-column prop="code" label="角色编码" min-width="130" />
        <el-table-column prop="name" label="角色名称" min-width="130" />
        <el-table-column prop="remark" label="备注" min-width="220" show-overflow-tooltip />
        <el-table-column label="权限点数量" width="120" align="center">
          <template #default="{ row }">
            <el-tag type="info" size="small">{{ (row.permissionIds || []).length }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button v-perm="'role:save'" link type="primary" @click="openPermission(row)">配置权限</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="`配置权限 · ${currentRole?.name ?? ''}`" width="720px" destroy-on-close>
      <div class="perm-toolbar">
        <el-checkbox v-model="expandAll" @change="toggleExpandAll">展开全部</el-checkbox>
        <el-checkbox v-model="checkAll" @change="toggleCheckAll">全选</el-checkbox>
        <span class="text-muted">勾选菜单权限可控制侧边栏显示，勾选按钮权限可控制操作按钮显示</span>
      </div>
      <div v-loading="permissionLoading" class="perm-tree">
        <el-tree
          ref="treeRef"
          :data="treeData"
          show-checkbox
          node-key="id"
          default-expand-all
          :props="{ label: 'label', children: 'children' }"
          :default-checked-keys="checkedKeys"
        />
      </div>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitPermissions">保存权限</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElTree } from 'element-plus'
import { fetchPermissions, fetchRoles, updateRolePermissions } from '@/api/system'
import type { PermissionItem, Role } from '@/types/system'

interface TreeNode {
  id: number
  label: string
  children?: TreeNode[]
}

const loading = ref(false)
const submitting = ref(false)
const permissionLoading = ref(false)
const roles = ref<Role[]>([])
const permissions = ref<PermissionItem[]>([])
const treeData = ref<TreeNode[]>([])
const checkedKeys = ref<number[]>([])
const currentRole = ref<Role | null>(null)
const dialogVisible = ref(false)
const expandAll = ref(true)
const checkAll = ref(false)
const treeRef = ref<InstanceType<typeof ElTree>>()

function buildTree(items: PermissionItem[]): TreeNode[] {
  const nodeMap = new Map<number, TreeNode>()
  items.forEach((item) => {
    nodeMap.set(item.id, {
      id: item.id,
      label: `${item.name}（${item.code}）`,
      children: []
    })
  })
  const roots: TreeNode[] = []
  items.forEach((item) => {
    const node = nodeMap.get(item.id)
    if (!node) return
    const parent = item.parentId ? nodeMap.get(item.parentId) : undefined
    if (parent) {
      parent.children = parent.children ?? []
      parent.children.push(node)
    } else {
      roots.push(node)
    }
  })
  return roots
}

async function loadData(): Promise<void> {
  loading.value = true
  try {
    roles.value = await fetchRoles()
  } catch {
    roles.value = []
  } finally {
    loading.value = false
  }
}

async function openPermission(role: Role): Promise<void> {
  currentRole.value = role
  checkedKeys.value = role.permissionIds ?? []
  checkAll.value = false
  dialogVisible.value = true
  if (!permissions.value.length) {
    permissionLoading.value = true
    try {
      permissions.value = await fetchPermissions()
      treeData.value = buildTree(permissions.value)
    } finally {
      permissionLoading.value = false
    }
  }
}

function toggleExpandAll(value: boolean): void {
  const nodes = treeRef.value?.store.nodesMap ?? {}
  Object.values(nodes).forEach((node) => {
    node.expanded = value
  })
}

function toggleCheckAll(value: boolean): void {
  if (!treeRef.value) return
  treeRef.value.setCheckedKeys(value ? permissions.value.map((item) => item.id) : [])
}

async function submitPermissions(): Promise<void> {
  if (!currentRole.value || !treeRef.value) return
  const checked = treeRef.value.getCheckedKeys(false) as number[]
  const halfChecked = treeRef.value.getHalfCheckedKeys() as number[]
  submitting.value = true
  try {
    await updateRolePermissions(currentRole.value.id, [...checked, ...halfChecked])
    ElMessage.success('角色权限已更新')
    dialogVisible.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  await loadData()
  permissionLoading.value = true
  try {
    permissions.value = await fetchPermissions()
    treeData.value = buildTree(permissions.value)
  } catch {
    treeData.value = []
  } finally {
    permissionLoading.value = false
  }
})
</script>

<style scoped>
.perm-toolbar {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.perm-tree {
  max-height: 460px;
  overflow: auto;
  border: 1px solid var(--pm-border);
  border-radius: 8px;
  padding: 10px 12px;
}
</style>
