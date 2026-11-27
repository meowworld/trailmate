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

export function login(payload: LoginPayload): Promise<AuthResult> {
  return unwrapApi(http.post<ApiResult<AuthResult>>('/auth/login', payload))
}

export function register(payload: RegisterPayload): Promise<AuthResult> {
  return unwrapApi(http.post<ApiResult<AuthResult>>('/auth/register', payload))
}

export function fetchMe(): Promise<UserInfo> {
  return unwrapApi(http.get<ApiResult<UserInfo>>('/auth/me'))
}

export async function logout(): Promise<void> {
  await http.post<ApiResult<void>>('/auth/logout')
}
