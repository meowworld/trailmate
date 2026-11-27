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

export function fetchProfile(): Promise<HikerProfile | null> {
  return unwrapApi(http.get<ApiResult<HikerProfile | null>>('/hikers/profile'))
}

export function createProfile(payload: SaveHikerProfilePayload): Promise<HikerProfile> {
  return unwrapApi(http.post<ApiResult<HikerProfile>>('/hikers/profile', payload))
}

export function updateProfile(payload: SaveHikerProfilePayload): Promise<HikerProfile> {
  return unwrapApi(http.put<ApiResult<HikerProfile>>('/hikers/profile', payload))
}
