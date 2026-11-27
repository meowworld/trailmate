import http, { unwrapApi, type ApiResult } from './http'

export interface HealthStatus {
  status: string
  application: string
  database: string
  serverTime: string
}

/**
 * 查询应用和数据库健康状态。
 *
 * @returns 后端服务与数据库连通性
 */
export function fetchHealth(): Promise<HealthStatus> {
  return unwrapApi(http.get<ApiResult<HealthStatus>>('/system/health'))
}
