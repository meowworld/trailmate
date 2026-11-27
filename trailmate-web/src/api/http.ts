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

http.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.set('Authorization', `Bearer ${token}`)
  }
  return config
})

/** 解包统一响应，code 非 0 时抛出业务错误 */
export async function unwrapApi<T>(request: Promise<{ data: ApiResult<T> }>): Promise<T> {
  const { data } = await request
  if (data.code !== 0) {
    throw new Error(data.message || '请求失败')
  }
  return data.data
}

export default http
