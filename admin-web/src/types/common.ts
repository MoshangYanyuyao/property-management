/** 统一响应结构 */
export interface ApiResponse<T = unknown> {
  code: number
  message: string
  data: T
}

/** 分页结构 */
export interface PageResult<T> {
  total: number
  page: number
  size: number
  records: T[]
}

/** 分页查询参数 */
export interface PageQuery {
  page: number
  size: number
}

/** 登录用户 */
export interface UserInfo {
  id: number
  username: string
  realName: string
  phone?: string
  roles: string[]
  permissions: string[]
  ownerId?: number | null
}

export interface LoginParams {
  username: string
  password: string
}

export interface LoginResult {
  token: string
  tokenType: string
  expiresIn: number
  user: UserInfo
}
