import { get, post, put } from '@/utils/request'
import type { LoginParams, LoginResult, UserInfo } from '@/types/common'

/** 账号密码登录 */
export function loginApi(data: LoginParams): Promise<LoginResult> {
  return post<LoginResult>('/auth/login', data)
}

/** 退出登录 */
export function logoutApi(): Promise<void> {
  return post<void>('/auth/logout')
}

/** 获取当前登录用户信息 */
export function fetchInfoApi(): Promise<UserInfo> {
  return get<UserInfo>('/auth/info')
}

/** 修改密码 */
export function changePasswordApi(data: { oldPassword: string; newPassword: string }): Promise<void> {
  return put<void>('/auth/password', data)
}

/** 小程序微信登录（后台未使用，保留接口封装） */
export function wechatLoginApi(data: { code: string; phone: string }): Promise<LoginResult> {
  return post<LoginResult>('/auth/wechat-login', data)
}
