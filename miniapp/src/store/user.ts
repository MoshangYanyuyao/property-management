import { computed, reactive } from 'vue'
import { HOUSE_KEY, TOKEN_KEY, USER_KEY } from '@/config'
import { getAuthInfo, logout as logoutApi, wechatLogin } from '@/api/auth'
import { getMyHouses } from '@/api/owner'
import type { House, LoginResult, UserInfo } from '@/types'

const HOUSES_KEY = 'houses'

interface UserState {
  token: string
  user: UserInfo | null
  houses: House[]
  currentHouseId: number | null
  /** 房屋/用户信息是否已从服务端加载过 */
  loaded: boolean
}

export const userState = reactive<UserState>({
  token: '',
  user: null,
  houses: [],
  currentHouseId: null,
  loaded: false
})

/** 是否已登录 */
export const isLogin = computed(() => !!userState.token)

/** 当前选中的房屋 */
export const currentHouse = computed<House | null>(() => {
  if (!userState.houses.length) return null
  return (
    userState.houses.find((item) => item.houseId === userState.currentHouseId) ||
    userState.houses.find((item) => item.primaryFlag) ||
    userState.houses[0]
  )
})

/** 是否已完成业主身份（房屋）绑定 */
export const isOwnerBound = computed(() => !!userState.user?.ownerId && userState.houses.length > 0)

/** 从本地缓存恢复登录态，App 启动/回前台时调用 */
export function initUserState(): void {
  userState.token = (uni.getStorageSync(TOKEN_KEY) as string) || ''
  const cachedUser = uni.getStorageSync(USER_KEY)
  if (cachedUser) {
    userState.user = typeof cachedUser === 'string' ? JSON.parse(cachedUser) : cachedUser
  }
  const cachedHouses = uni.getStorageSync(HOUSES_KEY)
  if (cachedHouses) {
    userState.houses = typeof cachedHouses === 'string' ? JSON.parse(cachedHouses) : cachedHouses
  }
  const cachedHouseId = uni.getStorageSync(HOUSE_KEY)
  userState.currentHouseId = cachedHouseId ? Number(cachedHouseId) : null
}

/** 写入登录态 */
export function setLoginState(result: LoginResult): void {
  userState.token = result.token
  userState.user = result.user
  userState.loaded = true
  uni.setStorageSync(TOKEN_KEY, result.token)
  uni.setStorageSync(USER_KEY, JSON.stringify(result.user))
}

/** 微信登录 */
export async function loginByWechat(code: string, phone: string): Promise<LoginResult> {
  const result = await wechatLogin(code, phone)
  setLoginState(result)
  return result
}

/** 拉取当前用户信息 */
export async function loadUserInfo(): Promise<UserInfo> {
  const info = await getAuthInfo()
  userState.user = info
  uni.setStorageSync(USER_KEY, JSON.stringify(info))
  return info
}

/** 拉取业主名下房屋，并初始化当前房屋 */
export async function loadHouses(): Promise<House[]> {
  const houses = (await getMyHouses()) || []
  userState.houses = houses
  uni.setStorageSync(HOUSES_KEY, JSON.stringify(houses))

  const hasCurrent = houses.some((item) => item.houseId === userState.currentHouseId)
  if (!hasCurrent) {
    const primary = houses.find((item) => item.primaryFlag) || houses[0]
    userState.currentHouseId = primary ? primary.houseId : null
    if (primary) uni.setStorageSync(HOUSE_KEY, primary.houseId)
  }
  userState.loaded = true
  return houses
}

/** 切换当前房屋 */
export function switchHouse(houseId: number): void {
  userState.currentHouseId = houseId
  uni.setStorageSync(HOUSE_KEY, houseId)
}

/** 清空本地登录态 */
export function clearLoginState(): void {
  userState.token = ''
  userState.user = null
  userState.houses = []
  userState.currentHouseId = null
  userState.loaded = false
  uni.removeStorageSync(TOKEN_KEY)
  uni.removeStorageSync(USER_KEY)
  uni.removeStorageSync(HOUSES_KEY)
  uni.removeStorageSync(HOUSE_KEY)
}

/** 退出登录（先通知后端，失败也清理本地） */
export async function logoutAction(): Promise<void> {
  try {
    await logoutApi()
  } catch (e) {
    // 忽略退出接口异常，保证本地登录态一定被清理
  }
  clearLoginState()
}

/** 未登录时跳转登录页，返回是否已登录 */
export function ensureLogin(): boolean {
  initUserState()
  if (!userState.token) {
    uni.reLaunch({ url: '/pages/login/login' })
    return false
  }
  return true
}
