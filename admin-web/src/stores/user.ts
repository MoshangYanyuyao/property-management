import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { fetchInfoApi, loginApi, logoutApi } from '@/api/auth'
import type { LoginParams, UserInfo } from '@/types/common'
import { getToken, removeToken, setToken } from '@/utils/request'

const USER_KEY = 'pm_user'

function readCachedUser(): UserInfo | null {
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw) as UserInfo
  } catch {
    return null
  }
}

export const useUserStore = defineStore('user', () => {
  const token = ref<string>(getToken())
  const user = ref<UserInfo | null>(readCachedUser())

  const roles = computed<string[]>(() => user.value?.roles ?? [])
  const permissions = computed<string[]>(() => user.value?.permissions ?? [])
  /** 管理员兜底：ADMIN 角色或权限为空都视为拥有全部权限 */
  const isAdmin = computed<boolean>(
    () => roles.value.includes('ADMIN') || permissions.value.length === 0
  )
  const displayName = computed<string>(() => user.value?.realName || user.value?.username || '未登录')

  function persist(next: UserInfo | null): void {
    user.value = next
    if (next) {
      localStorage.setItem(USER_KEY, JSON.stringify(next))
    } else {
      localStorage.removeItem(USER_KEY)
    }
  }

  async function login(payload: LoginParams): Promise<UserInfo> {
    const result = await loginApi(payload)
    setToken(result.token)
    token.value = result.token
    persist(result.user)
    return result.user
  }

  async function loadInfo(): Promise<UserInfo> {
    const info = await fetchInfoApi()
    persist(info)
    return info
  }

  function reset(): void {
    removeToken()
    token.value = ''
    persist(null)
  }

  async function logout(): Promise<void> {
    try {
      await logoutApi()
    } catch {
      // 后端会话已失效时忽略退出异常，本地状态照常清理
    }
    reset()
  }

  /** 判断是否拥有某个/某些权限点 */
  function hasPerm(code?: string | string[]): boolean {
    if (!code || (Array.isArray(code) && code.length === 0)) return true
    if (isAdmin.value) return true
    const codes = Array.isArray(code) ? code : [code]
    return codes.some((item) => permissions.value.includes(item))
  }

  return {
    token,
    user,
    roles,
    permissions,
    isAdmin,
    displayName,
    login,
    loadInfo,
    logout,
    reset,
    hasPerm
  }
})
