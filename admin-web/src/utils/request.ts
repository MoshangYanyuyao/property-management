import axios, { type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import type { ApiResponse } from '@/types/common'

const TOKEN_KEY = 'pm_token'

export function getToken(): string {
  return localStorage.getItem(TOKEN_KEY) ?? ''
}

export function setToken(token: string): void {
  localStorage.setItem(TOKEN_KEY, token)
}

export function removeToken(): void {
  localStorage.removeItem(TOKEN_KEY)
}

const service = axios.create({
  baseURL: '/api',
  timeout: 20000
})

let redirecting = false

function redirectToLogin(): void {
  removeToken()
  localStorage.removeItem('pm_user')
  if (redirecting) return
  redirecting = true
  const current = window.location.pathname + window.location.search
  const target = current.startsWith('/login') ? '/login' : `/login?redirect=${encodeURIComponent(current)}`
  window.location.replace(target)
}

service.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = getToken()
  if (token) {
    config.headers.set('Authorization', `Bearer ${token}`)
  }
  return config
})

service.interceptors.response.use(
  (response: AxiosResponse) => {
    // 文件流直接返回原始响应，交由 download 处理
    if (response.config.responseType === 'blob') {
      return response
    }
    const body = response.data as ApiResponse<unknown>
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 200) {
        return body.data as unknown as AxiosResponse
      }
      ElMessage.error(body.message || '请求失败')
      if (body.code === 401) {
        redirectToLogin()
      }
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return response.data as unknown as AxiosResponse
  },
  (error: unknown) => {
    const err = error as {
      response?: { status?: number; data?: { message?: string } }
      message?: string
      config?: { silent?: boolean }
    }
    const status = err.response?.status
    let message = err.response?.data?.message || err.message || '网络异常，请稍后重试'
    if (status === 401) {
      message = '登录状态已失效，请重新登录'
      ElMessage.error(message)
      redirectToLogin()
      return Promise.reject(new Error(message))
    }
    if (status === 403) {
      message = '没有权限执行该操作'
    }
    if (!err.config?.silent) {
      ElMessage.error(message)
    }
    return Promise.reject(new Error(message))
  }
)

export function get<T>(url: string, params?: Record<string, unknown>): Promise<T> {
  return service.get(url, { params }) as unknown as Promise<T>
}

export function post<T>(url: string, data?: unknown): Promise<T> {
  return service.post(url, data) as unknown as Promise<T>
}

export function put<T>(url: string, data?: unknown): Promise<T> {
  return service.put(url, data) as unknown as Promise<T>
}

export function del<T>(url: string, params?: Record<string, unknown>): Promise<T> {
  return service.delete(url, { params }) as unknown as Promise<T>
}

function parseFileName(disposition: string | undefined, fallback: string): string {
  if (!disposition) return fallback
  const utf8Match = disposition.match(/filename\*=UTF-8''([^;]+)/i)
  if (utf8Match?.[1]) {
    try {
      return decodeURIComponent(utf8Match[1])
    } catch {
      return fallback
    }
  }
  const match = disposition.match(/filename="?([^";]+)"?/i)
  return match?.[1] ? decodeURIComponent(match[1]) : fallback
}

/** 下载 CSV 等文件流，返回是否成功 */
export async function download(
  url: string,
  params?: Record<string, unknown>,
  fallbackName = 'export.csv'
): Promise<void> {
  const response = (await service.get(url, {
    params,
    responseType: 'blob'
  })) as unknown as AxiosResponse<Blob>
  const blobData = response.data
  if (blobData.type.includes('application/json')) {
    const text = await blobData.text()
    let message = '导出失败'
    try {
      const parsed = JSON.parse(text) as { message?: string }
      message = parsed.message || message
    } catch {
      message = text || message
    }
    ElMessage.error(message)
    return
  }
  const headers = response.headers as unknown as Record<string, string>
  const fileName = parseFileName(headers['content-disposition'], fallbackName)
  const blob = new Blob([blobData], { type: 'text/csv;charset=utf-8' })
  const link = document.createElement('a')
  const href = URL.createObjectURL(blob)
  link.href = href
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(href)
}

export default service
