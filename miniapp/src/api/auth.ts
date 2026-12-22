import { http } from '@/utils/request'
import type { LoginResult, UserInfo } from '@/types'

/** 微信登录：code 为 uni.login 获取的临时凭证，phone 用于匹配业主身份 */
export function wechatLogin(code: string, phone: string) {
  return http.post<LoginResult>(
    '/auth/wechat-login',
    { code, phone },
    { auth: false, loading: true, loadingText: '登录中' }
  )
}

/** 获取当前登录用户信息 */
export function getAuthInfo() {
  return http.get<UserInfo>('/auth/info')
}

/** 退出登录 */
export function logout() {
  return http.post<void>('/auth/logout', undefined, { showError: false })
}

/** 修改密码 */
export function updatePassword(oldPassword: string, newPassword: string) {
  return http.put<void>(
    '/auth/password',
    { oldPassword, newPassword },
    { loading: true, loadingText: '提交中' }
  )
}
