<template>
  <el-container class="layout">
    <el-aside :width="appStore.sidebarCollapsed ? '64px' : '220px'" class="layout-aside">
      <div class="brand">
        <div class="brand__logo">物</div>
        <span v-show="!appStore.sidebarCollapsed" class="brand__name">物业管理系统</span>
      </div>
      <el-scrollbar class="menu-scroll">
        <el-menu
          :default-active="activeMenu"
          :collapse="appStore.sidebarCollapsed"
          :collapse-transition="false"
          router
          unique-opened
          class="layout-menu"
        >
          <template v-for="entry in visibleMenus" :key="entry.title">
            <el-sub-menu v-if="entry.children && entry.children.length" :index="entry.title">
              <template #title>
                <el-icon><component :is="entry.icon" /></el-icon>
                <span>{{ entry.title }}</span>
              </template>
              <el-menu-item
                v-for="child in entry.children"
                :key="child.path"
                :index="child.path ?? ''"
              >
                <el-icon><component :is="child.icon" /></el-icon>
                <template #title>{{ child.title }}</template>
              </el-menu-item>
            </el-sub-menu>
            <el-menu-item v-else :index="entry.path ?? ''">
              <el-icon><component :is="entry.icon" /></el-icon>
              <template #title>{{ entry.title }}</template>
            </el-menu-item>
          </template>
        </el-menu>
      </el-scrollbar>
    </el-aside>

    <el-container class="layout-body">
      <el-header class="layout-header">
        <div class="header-left">
          <el-button text class="collapse-btn" @click="appStore.toggleSidebar()">
            <el-icon :size="18">
              <Expand v-if="appStore.sidebarCollapsed" />
              <Fold v-else />
            </el-icon>
          </el-button>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/dashboard' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item v-for="(item, index) in breadcrumbs" :key="index">
              {{ item }}
            </el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <el-tag type="info" effect="plain" class="role-tag">{{ roleText }}</el-tag>
          <el-dropdown trigger="click" @command="onCommand">
            <div class="user-entry">
              <el-avatar :size="28" class="user-avatar">{{ avatarText }}</el-avatar>
              <span class="user-name">{{ userStore.displayName }}</span>
              <el-icon><CaretBottom /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="layout-main">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAppStore } from '@/stores/app'
import { useUserStore } from '@/stores/user'
import { menuEntries, type MenuEntry } from './menu'
import { roleOptions, labelOf } from '@/utils/dict'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()
const userStore = useUserStore()

const activeMenu = computed(() => route.path)

const visibleMenus = computed<MenuEntry[]>(() => {
  return menuEntries
    .map((entry) => {
      if (entry.children) {
        return { ...entry, children: entry.children.filter((child) => userStore.hasPerm(child.perm)) }
      }
      return entry
    })
    .filter((entry) => (entry.children ? entry.children.length > 0 : userStore.hasPerm(entry.perm)))
})

const breadcrumbs = computed<string[]>(() => {
  for (const entry of menuEntries) {
    if (entry.path === route.path) return [entry.title]
    const child = entry.children?.find((item) => item.path === route.path)
    if (child) return [entry.title, child.title]
  }
  return [String(route.meta.title ?? '')]
})

const roleText = computed(() => {
  const roles = userStore.roles
  if (!roles.length) return '普通用户'
  return roles.map((role) => labelOf(roleOptions, role)).join(' / ')
})

const avatarText = computed(() => (userStore.displayName || '用').slice(0, 1))

async function onCommand(command: string): Promise<void> {
  if (command === 'profile') {
    router.push('/profile')
    return
  }
  try {
    await ElMessageBox.confirm('确定退出登录吗？', '提示', {
      type: 'warning',
      confirmButtonText: '退出',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  await userStore.logout()
  ElMessage.success('已退出登录')
  router.replace('/login')
}
</script>

<style scoped>
.layout {
  height: 100vh;
}

.layout-aside {
  background: #fff;
  border-right: 1px solid var(--pm-border);
  transition: width 0.2s ease;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.brand {
  height: 60px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 16px;
  border-bottom: 1px solid var(--pm-border);
  white-space: nowrap;
}

.brand__logo {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  background: linear-gradient(135deg, #2f6bff, #6d97ff);
  color: #fff;
  font-size: 16px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.brand__name {
  font-size: 15px;
  font-weight: 600;
  color: var(--pm-text);
}

.menu-scroll {
  flex: 1;
}

.layout-menu {
  border-right: none;
  padding: 8px;
}

.layout-menu:not(.el-menu--collapse) {
  width: 100%;
}

.layout-menu :deep(.el-menu-item),
.layout-menu :deep(.el-sub-menu__title) {
  border-radius: 8px;
  margin-bottom: 2px;
  height: 44px;
  line-height: 44px;
}

.layout-menu :deep(.el-menu-item.is-active) {
  background: var(--pm-primary-soft);
  font-weight: 600;
}

.layout-body {
  min-width: 0;
}

.layout-header {
  height: 60px;
  background: #fff;
  border-bottom: 1px solid var(--pm-border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.collapse-btn {
  color: var(--pm-text-secondary);
}

.header-right {
  display: flex;
  align-items: center;
  gap: 14px;
}

.role-tag {
  border-radius: 6px;
}

.user-entry {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: var(--pm-text);
  outline: none;
}

.user-avatar {
  background: var(--pm-primary-soft);
  color: var(--pm-primary);
  font-weight: 600;
}

.user-name {
  font-size: 14px;
}

.layout-main {
  padding: 0;
  background: var(--pm-bg);
  overflow-y: auto;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.15s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
