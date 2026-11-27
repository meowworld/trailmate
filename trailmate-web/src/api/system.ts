import http, { unwrapApi, type ApiResult } from './http'

export interface HealthStatus {
  status: string
  application: string
  database: string
  serverTime: string
}

export function fetchHealth(): Promise<HealthStatus> {
  return unwrapApi(http.get<ApiResult<HealthStatus>>('/system/health'))
}
