<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2 class="page-header__title">个人中心</h2>
        <p class="page-header__desc">查看账号信息、修改登录密码</p>
      </div>
    </div>

    <el-row :gutter="16">
      <el-col :xs="24" :md="9">
        <div class="pm-card profile-card">
          <el-avatar :size="64" class="profile-avatar">{{ avatarText }}</el-avatar>
          <div class="profile-name">{{ userStore.displayName }}</div>
          <div class="profile-username">@{{ userStore.user?.username }}</div>
          <div class="profile-roles">
            <el-tag v-for="role in userStore.roles" :key="role" type="primary" effect="plain" class="role-tag">
              {{ roleName(role) }}
            </el-tag>
          </div>
          <el-descriptions :column="1" border size="small" class="profile-desc">
            <el-descriptions-item label="手机号">{{ userStore.user?.phone || '-' }}</el-descriptions-item>
            <el-descriptions-item label="账号 ID">{{ userStore.user?.id ?? '-' }}</el-descriptions-item>
            <el-descriptions-item label="业主 ID">
              {{ userStore.user?.ownerId || '未关联业主' }}
            </el-descriptions-item>
            <el-descriptions-item label="权限点数量">
              {{ userStore.isAdmin ? '全部权限（管理员）' : userStore.permissions.length }}
            </el-descriptions-item>
          </el-descriptions>
          <el-button type="danger" plain class="logout-btn" @click="handleLogout">退出登录</el-button>
        </div>
      </el-col>

      <el-col :xs="24" :md="15">
        <div class="pm-card">
          <div class="pm-card__title"><h3>修改密码</h3></div>
          <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" class="password-form">
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="form.oldPassword" type="password" show-password placeholder="请输入原密码" />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="form.newPassword" type="password" show-password placeholder="至少 6 位字符" />
            </el-form-item>
            <el-form-item label="确认新密码" prop="confirmPassword">
              <el-input v-model="form.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="submitting" @click="submitPassword">保存修改</el-button>
              <el-button @click="resetForm">重置</el-button>
            </el-form-item>
          </el-form>
        </div>

        <div class="pm-card">
          <div class="pm-card__title"><h3>当前拥有的权限点</h3></div>
          <div v-if="userStore.isAdmin" class="text-muted">管理员账号默认拥有全部权限点。</div>
          <div v-else class="perm-list">
            <el-tag v-for="code in userStore.permissions" :key="code" size="small" effect="plain">
              {{ code }}
            </el-tag>
            <span v-if="!userStore.permissions.length" class="text-muted">暂无权限点</span>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { changePasswordApi } from '@/api/auth'
import { useUserStore } from '@/stores/user'
import { labelOf, roleOptions } from '@/utils/dict'

const router = useRouter()
const userStore = useUserStore()
const submitting = ref(false)
const formRef = ref<FormInstance>()

const form = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const rules: FormRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '新密码长度不能少于 6 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) => {
        if (value !== form.newPassword) {
          callback(new Error('两次输入的新密码不一致'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

const avatarText = computed(() => (userStore.displayName || '用').slice(0, 1))

function roleName(code: string): string {
  return labelOf(roleOptions, code)
}

function resetForm(): void {
  formRef.value?.resetFields()
}

async function submitPassword(): Promise<void> {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await changePasswordApi({ oldPassword: form.oldPassword, newPassword: form.newPassword })
    ElMessage.success('密码修改成功，请重新登录')
    await userStore.logout()
    router.replace('/login')
  } finally {
    submitting.value = false
  }
}

async function handleLogout(): Promise<void> {
  await userStore.logout()
  ElMessage.success('已退出登录')
  router.replace('/login')
}
</script>

<style scoped>
.profile-card {
  text-align: center;
}

.profile-avatar {
  background: var(--pm-primary-soft);
  color: var(--pm-primary);
  font-size: 24px;
  font-weight: 600;
}

.profile-name {
  margin-top: 12px;
  font-size: 18px;
  font-weight: 600;
}

.profile-username {
  margin: 4px 0 10px;
  font-size: 13px;
  color: var(--pm-text-secondary);
}

.profile-roles {
  margin-bottom: 16px;
}

.role-tag {
  margin: 0 4px;
}

.profile-desc {
  text-align: left;
}

.logout-btn {
  width: 100%;
  margin-top: 16px;
}

.password-form {
  max-width: 460px;
}

.perm-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
</style>
