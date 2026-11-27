import http, { unwrapApi, type ApiResult } from './http'

/** AI 可用性；未配置模型时 available=false，degradedMessage 为固定提示 */
export interface AiStatus {
  available: boolean
  model: string
  capabilities: string[]
  degradedMessage: string | null
}

/** AI 领队单轮回复；degraded=true 时为固定安全兜底 */
export interface LeaderChatResult {
  reply: string
  degraded: boolean
  safetyTip: string
}

/** 装备建议条目：code 已通过后端装备字典白名单校验 */
export interface GearAdviceItem {
  code: string
  name: string
  reason: string
}

export interface GearAdvice {
  summary: string
  items: GearAdviceItem[]
  safetyTip: string
  degraded: boolean
}

/** AI 旅程解读：只读展示，不改动旅程状态 */
export interface JourneyNarrative {
  summary: string
  highlights: string[]
  safetyTip: string
  degraded: boolean
}

/**
 * 查询 AI 模型与能力可用性。
 *
 * @returns 当前模型状态及降级提示
 */
export function fetchAiStatus(): Promise<AiStatus> {
  return unwrapApi(http.get<ApiResult<AiStatus>>('/ai/status'))
}

/**
 * 向 AI 领队发送一轮问题。
 *
 * 后端默认超时为 15s，前端放宽到 20s，使服务端有机会返回安全降级结果。
 *
 * @param message 用户问题
 * @returns 领队回复、安全提示及降级标记
 */
export function chatWithLeader(message: string): Promise<LeaderChatResult> {
  return unwrapApi(
    http.post<ApiResult<LeaderChatResult>>('/ai/leader/chat', { message }, { timeout: 20000 }),
  )
}

/**
 * 根据当前用户装备清单请求 AI 装备建议。
 *
 * @returns 建议摘要、白名单装备条目及降级标记
 */
export function fetchGearAdvice(): Promise<GearAdvice> {
  return unwrapApi(http.post<ApiResult<GearAdvice>>('/ai/gear/advice', undefined, { timeout: 20000 }))
}

/**
 * 请求指定旅程的 AI 解读。
 *
 * @param instanceId 当前用户拥有的旅程实例主键
 * @returns 旅程摘要、要点及降级标记
 */
export function fetchJourneyNarrative(instanceId: number): Promise<JourneyNarrative> {
  return unwrapApi(
    http.post<ApiResult<JourneyNarrative>>(
      '/ai/journey/summary',
      { instanceId },
      { timeout: 20000 },
    ),
  )
}
