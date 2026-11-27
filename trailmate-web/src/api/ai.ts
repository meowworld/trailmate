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

export function fetchAiStatus(): Promise<AiStatus> {
  return unwrapApi(http.get<ApiResult<AiStatus>>('/ai/status'))
}

/** 领队问答；后端默认超时 15s，这里放宽到 20s 避免前端先超时 */
export function chatWithLeader(message: string): Promise<LeaderChatResult> {
  return unwrapApi(
    http.post<ApiResult<LeaderChatResult>>('/ai/leader/chat', { message }, { timeout: 20000 }),
  )
}

export function fetchGearAdvice(): Promise<GearAdvice> {
  return unwrapApi(http.post<ApiResult<GearAdvice>>('/ai/gear/advice', undefined, { timeout: 20000 }))
}

export function fetchJourneyNarrative(instanceId: number): Promise<JourneyNarrative> {
  return unwrapApi(
    http.post<ApiResult<JourneyNarrative>>(
      '/ai/journey/summary',
      { instanceId },
      { timeout: 20000 },
    ),
  )
}
