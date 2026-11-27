import http, { unwrapApi, type ApiResult } from './http'

export interface HikerProfile {
  id: number
  experienceLevel: string
  fitnessLevel: string
  adventureStyle: string
  personality: string | null
  profileCompleted: boolean
  createTime: string
  updateTime: string
}

export interface SaveHikerProfilePayload {
  experienceLevel: string
  fitnessLevel: string
  adventureStyle: string
  personality?: string
}

/**
 * 查询当前用户档案。
 *
 * @returns 档案；首次使用尚未建档时返回 `null`
 */
export function fetchProfile(): Promise<HikerProfile | null> {
  return unwrapApi(http.get<ApiResult<HikerProfile | null>>('/hikers/profile'))
}

/**
 * 创建当前用户的徒步者主档案。
 *
 * @param payload 受控枚举与可选性格描述
 * @returns 新建档案
 */
export function createProfile(payload: SaveHikerProfilePayload): Promise<HikerProfile> {
  return unwrapApi(http.post<ApiResult<HikerProfile>>('/hikers/profile', payload))
}

/**
 * 更新当前用户已有的徒步者档案。
 *
 * @param payload 受控枚举与可选性格描述
 * @returns 更新后的档案
 */
export function updateProfile(payload: SaveHikerProfilePayload): Promise<HikerProfile> {
  return unwrapApi(http.put<ApiResult<HikerProfile>>('/hikers/profile', payload))
}
