import axios from 'axios'

/** 后端统一响应结构 */
export interface ApiResult<T> {
  code: number
  message: string
  data: T
}

export const TOKEN_KEY = 'trailmate_token'

/** 统一 Axios 实例：自动携带 SaToken Bearer 令牌 */
const http = axios.create({
  baseURL: '/api',
  timeout: 10000,
})

/**
 * 为每次后端请求附加本地保存的 SaToken。
 *
 * @param config Axios 请求配置
 * @returns 已补充 Authorization 头的请求配置
 */
http.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.set('Authorization', `Bearer ${token}`)
  }
  return config
})

/**
 * 解包后端 `Result<T>`。
 *
 * 业务错误统一在这里转换为 `Error`，页面只需处理可展示的异常消息。
 *
 * @param request Axios 请求 Promise
 * @returns 成功响应中的业务数据
 */
export async function unwrapApi<T>(request: Promise<{ data: ApiResult<T> }>): Promise<T> {
  const { data } = await request
  if (data.code !== 0) {
    throw new Error(data.message || '请求失败')
  }
  return data.data
}

export default http
