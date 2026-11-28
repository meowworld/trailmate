import http, { TOKEN_KEY, unwrapApi, type ApiResult } from './http'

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

/** SSE 首个事件：模型可用性与安全提示 */
export interface AiStreamMeta {
  model: string
  available: boolean
  safetyTip: string
}

/** SSE 工具事件：只暴露工具名称、展示标签与成功标记 */
export interface AiStreamTool {
  name: string
  label: string
  ok: boolean
}

/** SSE 增量文本 */
export interface AiStreamDelta {
  text: string
}

/** SSE 结束事件：reply 是服务端校验后的最终文本，应覆盖增量内容 */
export interface AiStreamDone {
  reply: string
  degraded: boolean
  truncated: boolean
  safetyTip: string
  tools: string[]
  latencyMs: number
  promptTokens: number | null
  completionTokens: number | null
  error: string | null
}

/** 流式领队事件回调；所有回调按服务端事件顺序触发 */
export interface LeaderStreamHandlers {
  onMeta?: (meta: AiStreamMeta) => void
  onTool?: (tool: AiStreamTool) => void
  onDelta?: (delta: AiStreamDelta) => void
  onDone?: (done: AiStreamDone) => void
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

/**
 * 以 SSE 流式方式向 AI 领队提问。
 *
 * 使用 fetch + ReadableStream 而不是 EventSource，因为接口需要 POST 与
 * `Authorization` 头。服务端事件顺序为 meta →（tool）→ delta → done；
 * 客户端必须用 done.reply 覆盖已显示的增量文本，以服务端校验结果为准。
 *
 * @param message  用户问题（1-500 字，前端输入框已限制）
 * @param handlers 事件回调
 * @param signal   用于停止生成或页面卸载时取消请求
 * @returns 流结束或请求失败时 resolve/reject
 */
export async function streamLeaderChat(
  message: string,
  handlers: LeaderStreamHandlers,
  signal?: AbortSignal,
): Promise<void> {
  const token = localStorage.getItem(TOKEN_KEY)
  const response = await fetch('/api/ai/leader/stream', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'text/event-stream, application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: JSON.stringify({ message }),
    signal,
  })
  if (!response.ok) {
    const errorText = await response.text().catch(() => '')
    throw new Error(parseErrorMessage(errorText) || `AI 领队请求失败（HTTP ${response.status}）`)
  }
  if (!response.body) {
    throw new Error('当前浏览器不支持流式响应')
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  try {
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      if (value) {
        buffer += decoder.decode(value, { stream: true })
      }
      buffer = buffer.replace(/\r\n/g, '\n')
      let boundary = buffer.indexOf('\n\n')
      while (boundary >= 0) {
        dispatchStreamEvent(buffer.slice(0, boundary), handlers)
        buffer = buffer.slice(boundary + 2)
        boundary = buffer.indexOf('\n\n')
      }
    }
    if (buffer.trim()) {
      dispatchStreamEvent(buffer, handlers)
    }
  } finally {
    reader.releaseLock()
  }
}

/**
 * 解析单个 SSE 事件块。
 *
 * 支持 `event:` 与一个或多个 `data:` 行；忽略注释、空块与无法解析的 JSON。
 * 返回 `null` 表示该块不应分发给业务回调。
 *
 * @param raw 不含结尾空行的事件块
 * @returns 事件名与解析后的 JSON 数据
 */
export function parseSseEvent(raw: string): { name: string; payload: unknown } | null {
  let eventName = 'message'
  const dataLines: string[] = []
  for (const line of raw.split(/\r?\n/)) {
    if (line.startsWith('event:')) {
      eventName = line.slice(6).trim()
    } else if (line.startsWith('data:')) {
      dataLines.push(line.slice(5).trimStart())
    }
  }
  if (!dataLines.length) return null
  try {
    return { name: eventName, payload: JSON.parse(dataLines.join('\n')) }
  } catch {
    return null
  }
}

/**
 * 解析单个 SSE 事件并分发到对应回调。
 *
 * 忽略未知事件与无法解析的 JSON，避免服务端新增事件导致前端报错。
 */
function dispatchStreamEvent(raw: string, handlers: LeaderStreamHandlers): void {
  const event = parseSseEvent(raw)
  if (!event) return
  switch (event.name) {
    case 'meta':
      handlers.onMeta?.(event.payload as AiStreamMeta)
      break
    case 'tool':
      handlers.onTool?.(event.payload as AiStreamTool)
      break
    case 'delta':
      handlers.onDelta?.(event.payload as AiStreamDelta)
      break
    case 'done':
      handlers.onDone?.(event.payload as AiStreamDone)
      break
    default:
      break
  }
}

/**
 * 从非 2xx 响应体中提取统一错误文案；不是 JSON 时使用纯文本。
 */
function parseErrorMessage(text: string): string {
  if (!text) return ''
  try {
    const parsed = JSON.parse(text) as { message?: string }
    return parsed.message ?? ''
  } catch {
    return text.slice(0, 200)
  }
}
