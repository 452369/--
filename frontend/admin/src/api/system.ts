/** 系统：配置 / 日志 / 消息（docs/03 3.12）与 RBAC（3.2） */
import { del, get, post, put } from './request'
import type { PageQuery, PageResult } from './types'
import type { UserInfo } from './auth'

export interface SysConfigItem {
  id: number
  configKey: string
  configValue: string
  configName: string
  configGroup: string
  valueType: string
  editable: number
  remark?: string | null
}

export interface OperLogItem {
  id: number
  traceId?: string | null
  userId?: number | null
  username?: string | null
  module?: string | null
  operation?: string | null
  method?: string | null
  requestUri?: string | null
  httpMethod?: string | null
  params?: string | null
  resultCode?: number | null
  durationMs?: number | null
  success: number
  errorMsg?: string | null
  ip?: string | null
  createdAt: string
}

export interface RoleItem {
  id: number
  code: string
  name: string
  description?: string | null
  dataScope: number
  sort: number
  status: number
  permissionIds?: number[]
  createdAt?: string
}

export interface PermissionNode {
  id: number
  parentId: number
  code: string
  name: string
  type: number
  module?: string | null
  path?: string | null
  icon?: string | null
  sort: number
  children?: PermissionNode[]
}

export interface UserQuery extends PageQuery {
  keyword?: string
  status?: number
  roleCode?: string
}

export interface LogQuery extends PageQuery {
  traceId?: string
  username?: string
  module?: string
  success?: number
  startDate?: string
  endDate?: string
}

/* ---------------- 用户与 RBAC ---------------- */
export function pageUsers(params: UserQuery): Promise<PageResult<UserInfo>> {
  return get<PageResult<UserInfo>>('/users', params as Record<string, unknown>)
}

export function getUser(id: number | string): Promise<UserInfo> {
  return get<UserInfo>(`/users/${id}`)
}

export function updateUser(id: number | string, data: Partial<UserInfo>): Promise<void> {
  return put<void>(`/users/${id}`, data)
}

export function updateUserStatus(id: number | string, status: number): Promise<void> {
  // 后端是 @RequestParam status
  return put<void>(`/users/${id}/status`, undefined, { params: { status } })
}

export function assignUserRoles(id: number | string, roleIds: number[]): Promise<void> {
  // 后端 @RequestBody List<Long> roleIds，请求体必须是裸数组
  return put<void>(`/users/${id}/roles`, roleIds)
}

export function listRoles(): Promise<RoleItem[]> {
  return get<RoleItem[]>('/roles')
}

export function createRole(data: Partial<RoleItem> & { permissionIds?: number[] }): Promise<number> {
  return post<number>('/roles', data)
}

export function updateRole(
  id: number | string,
  data: Partial<RoleItem> & { permissionIds?: number[] }
): Promise<number> {
  // 后端用 POST /roles 按 id upsert（没有 PUT /roles/{id}）
  return post<number>('/roles', { ...data, id: Number(id) })
}

export function deleteRole(id: number | string): Promise<void> {
  return del<void>(`/roles/${id}`)
}

export function getPermissionTree(): Promise<PermissionNode[]> {
  return get<PermissionNode[]>('/permissions/tree')
}

/* ---------------- 系统配置与日志 ---------------- */
export function listConfigs(group?: string): Promise<SysConfigItem[]> {
  return get<SysConfigItem[]>('/system/configs', group ? { group } : undefined)
}

export function saveConfigs(items: { configKey: string; configValue: string }[]): Promise<void> {
  return put<void>('/system/configs', { items })
}

export function pageOperLogs(params: LogQuery): Promise<PageResult<OperLogItem>> {
  return get<PageResult<OperLogItem>>('/system/logs', params as Record<string, unknown>)
}

export function listMessages(): Promise<Record<string, unknown>[]> {
  return get<Record<string, unknown>[]>('/system/messages')
}

export function readMessage(id: number | string): Promise<void> {
  return put<void>(`/system/messages/${id}/read`)
}

export function getUnreadCount(): Promise<number> {
  return get<number>('/system/messages/unread-count')
}
