import { del, get, post, put } from '@/utils/request'
import type { PageResult } from '@/types/common'
import type {
  LogQuery,
  OperationLog,
  PermissionItem,
  Role,
  SysUser,
  SysUserForm
} from '@/types/system'

export function fetchUsers(params: {
  keyword?: string
  roleCode?: string
  page: number
  size: number
}): Promise<PageResult<SysUser>> {
  return get<PageResult<SysUser>>('/users', params)
}

export function createUser(data: SysUserForm): Promise<void> {
  return post<void>('/users', data)
}

export function updateUser(id: number, data: Partial<SysUserForm>): Promise<void> {
  return put<void>(`/users/${id}`, data)
}

export function deleteUser(id: number): Promise<void> {
  return del<void>(`/users/${id}`)
}

export function fetchRoles(): Promise<Role[]> {
  return get<Role[]>('/roles')
}

export function updateRolePermissions(id: number, permissionIds: number[]): Promise<void> {
  return put<void>(`/roles/${id}/permissions`, { permissionIds })
}

export function fetchPermissions(): Promise<PermissionItem[]> {
  return get<PermissionItem[]>('/permissions')
}

export function fetchLogs(params: LogQuery): Promise<PageResult<OperationLog>> {
  return get<PageResult<OperationLog>>('/logs', params as unknown as Record<string, unknown>)
}

/** 附件上传，返回 { url: '/uploads/xxx.png' } 中的 url */
export async function uploadFile(file: File): Promise<string> {
  const formData = new FormData()
  formData.append('file', file)
  const result = await post<{ url: string }>('/files/upload', formData)
  return result.url
}
