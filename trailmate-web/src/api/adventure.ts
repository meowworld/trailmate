import http, { unwrapApi, type ApiResult } from './http'

/** 场景摘要 */
export interface SceneSummary {
  id: number
  code: string
  name: string
  description: string | null
  difficulty: string
}

/** 场景地点；海拔与距离均为游戏设定 */
export interface SceneLocation {
  id: number
  code: string
  name: string
  description: string | null
  altitudeM: number | null
  start: boolean
  end: boolean
}

export interface SceneList {
  items: SceneSummary[]
}

export interface SceneDetail {
  scene: SceneSummary
  locations: SceneLocation[]
  safetyTip: string
}

/** 玩家状态；version 用于行动请求的乐观锁校验 */
export interface PlayerState {
  energy: number
  maxEnergy: number
  timeRemainingMin: number
  waterUnits: number
  foodUnits: number
  version: number
}

export type ActionType = 'MOVE' | 'REST' | 'DRINK' | 'EAT' | 'EXPLORE' | 'OBSERVE'

/** 服务端下发的可用行动 */
export interface AvailableAction {
  type: ActionType
  targetLocationId: number | null
  targetLocationName: string | null
  label: string
  durationMin: number | null
  energyCost: number | null
}

export interface AdventureLog {
  id: number
  actionType: string
  fromLocationName: string | null
  toLocationName: string | null
  energyDelta: number
  timeDelta: number
  waterDelta: number
  foodDelta: number
  summary: string | null
  createTime: string
}

/** 主线任务进度；progress 由后端规则计算 */
export interface MissionProgress {
  missionId: number
  code: string
  name: string
  description: string | null
  objectiveType: 'REACH_END' | 'EXPLORE_COUNT' | string
  objectiveValue: number
  progress: number
  completed: boolean
  rewardText: string | null
}

/** 已触发事件；地点名称已由后端补齐 */
export interface TriggeredEvent {
  recordId: number
  eventId: number
  code: string
  title: string
  triggerType: 'ARRIVE' | 'EXPLORE' | string
  locationId: number
  locationName: string | null
  narrative: string
  safetyNote: string | null
  triggeredAt: string
}

/** 当前地点 NPC 静态资料 */
export interface NpcProfile {
  id: number
  code: string
  name: string
  role: string
  description: string | null
  safetyNote: string | null
}

export interface AdventureView {
  instanceId: number
  status: string
  scene: SceneSummary
  currentLocation: SceneLocation
  playerState: PlayerState
  availableActions: AvailableAction[]
  latestLogs: AdventureLog[]
  missions: MissionProgress[]
  currentNpcs: NpcProfile[]
  latestEvents: TriggeredEvent[]
  startedAt: string
  endedAt: string | null
  endReason: string | null
  narrative: string
  safetyTip: string
}

export interface ActionExecution {
  adventure: AdventureView
  summary: string
}

export interface AdventureLogPage {
  items: AdventureLog[]
  total: number
  page: number
  pageSize: number
}

export interface JourneyStats {
  actionCount: number
  moveCount: number
  restCount: number
  drinkCount: number
  eatCount: number
  exploreCount: number
  observeCount: number
}

/** 旅程总结；进行中的旅程 durationMinutes 为 null */
export interface JourneySummary {
  instanceId: number
  status: string
  scene: SceneSummary
  finalLocation: SceneLocation | null
  playerState: PlayerState
  startedAt: string
  endedAt: string | null
  endReason: string | null
  durationMinutes: number | null
  visitedLocations: SceneLocation[]
  exploredLocationCount: number
  missions: MissionProgress[]
  events: TriggeredEvent[]
  stats: JourneyStats
  endingNarrative: string
  safetyTip: string
}

export interface ActionPayload {
  actionType: ActionType
  targetLocationId?: number | null
  requestId: string
  expectedVersion: number
}

export function fetchScenes(): Promise<SceneList> {
  return unwrapApi(http.get<ApiResult<SceneList>>('/scenes'))
}

export function fetchSceneDetail(code: string): Promise<SceneDetail> {
  return unwrapApi(http.get<ApiResult<SceneDetail>>(`/scenes/${code}`))
}

/** 开始旅程；已有活动实例时后端幂等返回 */
export function startAdventure(sceneCode: string, requestId?: string): Promise<AdventureView> {
  return unwrapApi(http.post<ApiResult<AdventureView>>('/adventures', { sceneCode, requestId }))
}

/** 当前活动旅程；无进行中/暂停中旅程时返回 null */
export function fetchActiveAdventure(): Promise<AdventureView | null> {
  return unwrapApi(http.get<ApiResult<AdventureView | null>>('/adventures/active'))
}

export function fetchAdventure(instanceId: number): Promise<AdventureView> {
  return unwrapApi(http.get<ApiResult<AdventureView>>(`/adventures/${instanceId}`))
}

/** 执行行动；重复 requestId 不重复结算，版本冲突返回业务码 409 */
export function executeAction(instanceId: number, payload: ActionPayload): Promise<ActionExecution> {
  return unwrapApi(http.post<ApiResult<ActionExecution>>(`/adventures/${instanceId}/actions`, payload))
}

export function fetchAdventureLogs(
  instanceId: number,
  page = 1,
  pageSize = 20,
): Promise<AdventureLogPage> {
  return unwrapApi(
    http.get<ApiResult<AdventureLogPage>>(`/adventures/${instanceId}/logs`, {
      params: { page, pageSize },
    }),
  )
}

export function pauseAdventure(instanceId: number): Promise<AdventureView> {
  return unwrapApi(http.post<ApiResult<AdventureView>>(`/adventures/${instanceId}/pause`))
}

export function resumeAdventure(instanceId: number): Promise<AdventureView> {
  return unwrapApi(http.post<ApiResult<AdventureView>>(`/adventures/${instanceId}/resume`))
}

/** 安全结束旅程；默认原因 user_abort */
export function endAdventure(instanceId: number, reason = 'user_abort'): Promise<AdventureView> {
  return unwrapApi(http.post<ApiResult<AdventureView>>(`/adventures/${instanceId}/end`, { reason }))
}

/** 旅程总结：足迹、任务、事件与行动统计 */
export function fetchJourneySummary(instanceId: number): Promise<JourneySummary> {
  return unwrapApi(http.get<ApiResult<JourneySummary>>(`/adventures/${instanceId}/summary`))
}
