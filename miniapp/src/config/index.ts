/**
 * 全局配置：接口地址、本地存储 key、分页大小
 * 若需切换后端地址，可直接修改 BASE_URL，或通过环境变量 VITE_API_BASE_URL 覆盖
 */
export const BASE_URL: string =
  (import.meta.env && import.meta.env.VITE_API_BASE_URL) || 'http://localhost:8080/api'

/** 本地存储 key */
export const TOKEN_KEY = 'token'
export const USER_KEY = 'userInfo'
export const HOUSE_KEY = 'currentHouseId'

/** 登录页路径（401 时跳转） */
export const LOGIN_PAGE = '/pages/login/login'

/** 列表默认分页大小 */
export const PAGE_SIZE = 10

/** 业务成功状态码 */
export const CODE_SUCCESS = 200

/** 请求超时时间（毫秒） */
export const REQUEST_TIMEOUT = 15000
