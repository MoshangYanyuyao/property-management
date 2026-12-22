import { BASE_URL, CODE_SUCCESS, LOGIN_PAGE, REQUEST_TIMEOUT, TOKEN_KEY } from '@/config'
import type { ApiResponse } from '@/types'

type Method = 'GET' | 'POST' | 'PUT' | 'DELETE'

export interface RequestOptions {
  /** 接口路径，如 /bills（会自动拼接 baseURL） */
  url: string
  method?: Method
  /** 请求参数：GET 会转成 query，其余作为 body */
  data?: Record<string, any>
  /** 额外请求头 */
  header?: Record<string, string>
  /** 是否展示全屏 loading，默认 false */
  loading?: boolean
  /** loading 文案 */
  loadingText?: string
  /** 是否自动 toast 错误信息，默认 true */
  showError?: boolean
  /** 是否需要登录态，默认 true */
  auth?: boolean
}

let redirectingToLogin = false

function getToken(): string {
  return (uni.getStorageSync(TOKEN_KEY) as string) || ''
}

/** 401 统一处理：清理登录态并跳转登录页 */
function handleUnauthorized(): void {
  uni.removeStorageSync(TOKEN_KEY)
  uni.removeStorageSync('userInfo')
  if (redirectingToLogin) return
  redirectingToLogin = true
  uni.reLaunch({
    url: LOGIN_PAGE,
    complete: () => {
      setTimeout(() => {
        redirectingToLogin = false
      }, 1000)
    }
  })
}

function toast(message: string): void {
  uni.showToast({
    title: message || '请求失败',
    icon: 'none',
    duration: 2000
  })
}

/**
 * uni.request 的 Promise 封装
 * 统一解析 { code, message, data }，code !== 200 时自动提示并 reject
 */
export function request<T = any>(options: RequestOptions): Promise<T> {
  const {
    url,
    method = 'GET',
    data,
    header = {},
    loading = false,
    loadingText = '加载中',
    showError = true,
    auth = true
  } = options

  if (loading) {
    uni.showLoading({ title: loadingText, mask: true })
  }

  const finalHeader: Record<string, string> = {
    'Content-Type': 'application/json',
    ...header
  }
  const token = getToken()
  if (auth && token) {
    finalHeader.Authorization = `Bearer ${token}`
  }

  // GET 请求过滤空参数，避免把 undefined 拼接到 query 中
  let finalData = data
  if (method === 'GET' && data) {
    finalData = Object.keys(data).reduce<Record<string, any>>((acc, key) => {
      const value = data[key]
      if (value !== undefined && value !== null) acc[key] = value
      return acc
    }, {})
  }

  return new Promise<T>((resolve, reject) => {
    uni.request({
      url: `${BASE_URL}${url}`,
      method,
      data: finalData,
      header: finalHeader,
      timeout: REQUEST_TIMEOUT,
      success: (res) => {
        const statusCode = res.statusCode || 0
        if (statusCode === 401) {
          if (showError) toast('登录已过期，请重新登录')
          handleUnauthorized()
          reject(new Error('UNAUTHORIZED'))
          return
        }

        const body = res.data as ApiResponse<T>
        if (!body || typeof body !== 'object' || body.code === undefined) {
          if (showError) toast('服务返回格式异常')
          reject(new Error('INVALID_RESPONSE'))
          return
        }

        if (body.code === CODE_SUCCESS) {
          resolve(body.data)
          return
        }

        if (body.code === 401) {
          if (showError) toast(body.message || '登录已过期，请重新登录')
          handleUnauthorized()
          reject(new Error(body.message || 'UNAUTHORIZED'))
          return
        }

        if (showError) toast(body.message || '请求失败')
        reject(new Error(body.message || '请求失败'))
      },
      fail: (err) => {
        const message = err?.errMsg?.includes('timeout') ? '请求超时，请稍后重试' : '网络异常，请检查网络'
        if (showError) toast(message)
        reject(new Error(message))
      },
      complete: () => {
        if (loading) uni.hideLoading()
      }
    })
  })
}

export const http = {
  get<T = any>(url: string, data?: Record<string, any>, options?: Partial<RequestOptions>) {
    return request<T>({ url, method: 'GET', data, ...options })
  },
  post<T = any>(url: string, data?: Record<string, any>, options?: Partial<RequestOptions>) {
    return request<T>({ url, method: 'POST', data, ...options })
  },
  put<T = any>(url: string, data?: Record<string, any>, options?: Partial<RequestOptions>) {
    return request<T>({ url, method: 'PUT', data, ...options })
  },
  delete<T = any>(url: string, data?: Record<string, any>, options?: Partial<RequestOptions>) {
    return request<T>({ url, method: 'DELETE', data, ...options })
  }
}

/**
 * 文件上传封装（multipart，表单字段名 file）
 * 返回后端保存后的文件地址，如 /uploads/xxx.png
 */
export function uploadFile(filePath: string): Promise<{ url: string }> {
  const token = getToken()
  return new Promise((resolve, reject) => {
    uni.uploadFile({
      url: `${BASE_URL}/files/upload`,
      filePath,
      name: 'file',
      header: token ? { Authorization: `Bearer ${token}` } : {},
      success: (res) => {
        if (res.statusCode === 401) {
          toast('登录已过期，请重新登录')
          handleUnauthorized()
          reject(new Error('UNAUTHORIZED'))
          return
        }
        try {
          const body = JSON.parse(res.data) as ApiResponse<{ url: string }>
          if (body.code === CODE_SUCCESS && body.data?.url) {
            resolve(body.data)
            return
          }
          toast(body.message || '图片上传失败')
          reject(new Error(body.message || '上传失败'))
        } catch (e) {
          toast('图片上传失败')
          reject(new Error('上传失败'))
        }
      },
      fail: () => {
        toast('图片上传失败，请重试')
        reject(new Error('上传失败'))
      }
    })
  })
}
