import http, { unwrapApi, type ApiResult } from './http'

export interface UserInfo {
  id: number
  username: string
  nickname: string
}

export interface AuthResult {
  token: string
  user: UserInfo
}

export interface LoginPayload {
  username: string
  password: string
}

export interface RegisterPayload extends LoginPayload {
  nickname?: string
}

/**
 * 使用账号密码登录，并返回服务端签发的新 SaToken。
 *
 * @param payload 登录凭证
 * @returns 访问令牌与当前用户信息
 */
export function login(payload: LoginPayload): Promise<AuthResult> {
  return unwrapApi(http.post<ApiResult<AuthResult>>('/auth/login', payload))
}

/**
 * 注册账号；后端注册成功后会自动建立登录会话。
 *
 * @param payload 注册资料
 * @returns 访问令牌与当前用户信息
 */
export function register(payload: RegisterPayload): Promise<AuthResult> {
  return unwrapApi(http.post<ApiResult<AuthResult>>('/auth/register', payload))
}

/**
 * 查询当前令牌对应的用户，用于刷新页面后恢复会话。
 *
 * @returns 当前用户概要
 */
export function fetchMe(): Promise<UserInfo> {
  return unwrapApi(http.get<ApiResult<UserInfo>>('/auth/me'))
}

/**
 * 注销服务端当前 SaToken 会话。
 *
 * 本地令牌的清理由 auth store 负责，即使该请求失败也要允许用户退出页面。
 *
 * @returns 请求完成 Promise
 */
export async function logout(): Promise<void> {
  await http.post<ApiResult<void>>('/auth/logout')
}
