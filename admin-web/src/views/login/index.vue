<template>
  <div class="login-page">
    <div class="login-panel">
      <div class="login-brand">
        <div class="login-brand__badge">物业</div>
        <h1>社区物业收费与报修<br />工单登记管理系统</h1>
        <p>房屋台账 · 自动出账 · 缴费收据 · 报修工单 · 对账报表</p>
        <ul class="login-brand__points">
          <li>账单自动生成，支持滞纳金与减免调整</li>
          <li>现金 / 线上收款统一登记，收据可打印补打</li>
          <li>报修全流程跟踪，费用可直接归集入账</li>
        </ul>
      </div>

      <el-card class="login-card" shadow="never">
        <h2 class="login-card__title">后台登录</h2>
        <p class="login-card__subtitle">请使用物业员工账号登录系统</p>
        <el-form ref="formRef" :model="form" :rules="rules" size="large" @keyup.enter="submit">
          <el-form-item prop="username">
            <el-input v-model="form.username" placeholder="用户名" :prefix-icon="User" clearable />
          </el-form-item>
          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="密码"
              :prefix-icon="Lock"
              show-password
            />
          </el-form-item>
          <el-button type="primary" class="login-submit" :loading="loading" @click="submit">
            登录
          </el-button>
        </el-form>

        <div class="demo-accounts">
          <div class="demo-accounts__title">演示账号（点击右侧「填充」写入账号密码，再点登录）</div>
          <div class="demo-list">
            <div v-for="account in accounts" :key="account.username" class="demo-item">
              <div class="demo-item__info">
                <span class="demo-item__role">{{ account.label }}</span>
                <span class="demo-item__account">{{ account.username }} / {{ account.password }}</span>
              </div>
              <el-button link type="primary" size="small" @click="fill(account)">填充</el-button>
            </div>
          </div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

interface DemoAccount {
  label: string
  username: string
  password: string
}

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive({
  username: '',
  password: ''
})

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于 6 位', trigger: 'blur' }
  ]
}

const accounts: DemoAccount[] = [
  { label: '系统管理员', username: 'admin', password: '123456' },
  { label: '财务', username: 'finance', password: '123456' },
  { label: '客服', username: 'service', password: '123456' },
  { label: '维修工', username: 'repair01', password: '123456' }
]

function fill(account: DemoAccount): void {
  form.username = account.username
  form.password = account.password
  formRef.value?.clearValidate()
  ElMessage.success(`已填充「${account.label}」账号，请点击登录`)
}

async function submit(): Promise<void> {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await userStore.login({ username: form.username, password: form.password })
    ElMessage.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/dashboard'
    router.replace(redirect)
  } catch {
    // 错误提示已由请求拦截器统一处理
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px 24px;
  background: radial-gradient(circle at 15% 20%, #e8efff 0, #f5f7fb 45%, #eef3ff 100%);
}

.login-panel {
  width: 100%;
  max-width: 1040px;
  display: grid;
  grid-template-columns: 1.1fr 0.9fr;
  gap: 48px;
  align-items: center;
}

.login-brand__badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 6px 14px;
  border-radius: 999px;
  background: var(--pm-primary-soft);
  color: var(--pm-primary);
  font-weight: 600;
  letter-spacing: 2px;
}

.login-brand h1 {
  margin: 20px 0 12px;
  font-size: 32px;
  line-height: 1.35;
  color: #16233b;
}

.login-brand p {
  margin: 0;
  color: var(--pm-text-secondary);
  font-size: 14px;
}

.login-brand__points {
  margin: 26px 0 0;
  padding: 0;
  list-style: none;
  color: #40506b;
  font-size: 13.5px;
  line-height: 2.1;
}

.login-brand__points li::before {
  content: '✓';
  display: inline-flex;
  width: 18px;
  height: 18px;
  margin-right: 8px;
  border-radius: 50%;
  background: var(--pm-primary-soft);
  color: var(--pm-primary);
  align-items: center;
  justify-content: center;
  font-size: 11px;
}

.login-card {
  border-radius: 18px;
  border: 1px solid var(--pm-border);
  box-shadow: 0 18px 48px rgba(32, 74, 156, 0.1);
}

.login-card :deep(.el-card__body) {
  padding: 32px 30px 26px;
}

.login-card__title {
  margin: 0;
  font-size: 22px;
  color: #16233b;
}

.login-card__subtitle {
  margin: 8px 0 24px;
  color: var(--pm-text-secondary);
  font-size: 13px;
}

.login-submit {
  width: 100%;
  margin-top: 4px;
}

.demo-accounts {
  margin-top: 22px;
  padding-top: 16px;
  border-top: 1px dashed var(--pm-border);
}

.demo-accounts__title {
  font-size: 12.5px;
  color: var(--pm-text-secondary);
  margin-bottom: 10px;
}

.demo-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.demo-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 6px 10px;
  border-radius: 8px;
  background: #f7f9ff;
  border: 1px solid #e4eaff;
  transition: all 0.15s ease;
}

.demo-item:hover {
  background: var(--pm-primary-soft);
  border-color: var(--pm-primary);
}

.demo-item__info {
  display: flex;
  align-items: baseline;
  gap: 8px;
  min-width: 0;
}

.demo-item__role {
  color: #16233b;
  font-size: 13px;
  font-weight: 500;
}

.demo-item__account {
  color: var(--pm-text-secondary);
  font-size: 12px;
  font-family: Consolas, Menlo, monospace;
}

@media (max-width: 860px) {
  .login-panel {
    grid-template-columns: 1fr;
    gap: 28px;
    max-width: 460px;
  }

  .login-brand h1 {
    font-size: 24px;
  }

  .login-brand__points {
    display: none;
  }
}
</style>
