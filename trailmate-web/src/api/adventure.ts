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
  sortOrder: number
  photos: LocationPhoto[]
}

/** 地点相册图；motionUrl 存在时可切换本地动态影像 */
export interface LocationPhoto {
  id: number
  imageUrl: string
  motionUrl: string | null
  caption: string | null
  altText: string | null
  sortOrder: number
}

/** 服务端计算出的路线节点激活状态 */
export interface JourneyRouteNode {
  location: SceneLocation
  visited: boolean
  current: boolean
  explored: boolean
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
  routeNodes: JourneyRouteNode[]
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

/**
 * 查询所有开放场景。
 *
 * @returns 场景摘要列表
 */
export function fetchScenes(): Promise<SceneList> {
  return unwrapApi(http.get<ApiResult<SceneList>>('/scenes'))
}

/**
 * 按编码查询场景详情与地点列表。
 *
 * @param code 场景编码
 * @returns 场景详情及安全提示
 */
export function fetchSceneDetail(code: string): Promise<SceneDetail> {
  return unwrapApi(http.get<ApiResult<SceneDetail>>(`/scenes/${code}`))
}

/**
 * 开始一段旅程；同一场景已有活动实例时后端幂等返回原实例。
 *
 * @param sceneCode 目标场景编码
 * @param requestId 可选的请求幂等标识
 * @returns 服务端权威旅程视图
 */
export function startAdventure(sceneCode: string, requestId?: string): Promise<AdventureView> {
  return unwrapApi(http.post<ApiResult<AdventureView>>('/adventures', { sceneCode, requestId }))
}

/**
 * 查询当前用户最近的活动旅程。
 *
 * @returns ACTIVE/PAUSED 旅程；不存在时返回 `null`
 */
export function fetchActiveAdventure(): Promise<AdventureView | null> {
  return unwrapApi(http.get<ApiResult<AdventureView | null>>('/adventures/active'))
}

/**
 * 查询指定旅程的完整服务端状态。
 *
 * @param instanceId 旅程实例主键
 * @returns 旅程视图
 */
export function fetchAdventure(instanceId: number): Promise<AdventureView> {
  return unwrapApi(http.get<ApiResult<AdventureView>>(`/adventures/${instanceId}`))
}

/**
 * 提交一次受控行动。
 *
 * 客户端只提交行动意图、幂等键和期望版本；最终数值由 Java 规则计算。
 *
 * @param instanceId 旅程实例主键
 * @param payload 行动请求
 * @returns 本次结算摘要与更新后的旅程
 */
export function executeAction(instanceId: number, payload: ActionPayload): Promise<ActionExecution> {
  return unwrapApi(http.post<ApiResult<ActionExecution>>(`/adventures/${instanceId}/actions`, payload))
}

/**
 * 分页查询行动日志。
 *
 * @param instanceId 旅程实例主键
 * @param page 页码，默认 1
 * @param pageSize 页大小，默认 20
 * @returns 倒序排列的日志分页
 */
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

/**
 * 暂停进行中的旅程。
 *
 * @param instanceId 旅程实例主键
 * @returns 暂停后的旅程
 */
export function pauseAdventure(instanceId: number): Promise<AdventureView> {
  return unwrapApi(http.post<ApiResult<AdventureView>>(`/adventures/${instanceId}/pause`))
}

/**
 * 继续暂停中的旅程。
 *
 * @param instanceId 旅程实例主键
 * @returns 继续后的旅程
 */
export function resumeAdventure(instanceId: number): Promise<AdventureView> {
  return unwrapApi(http.post<ApiResult<AdventureView>>(`/adventures/${instanceId}/resume`))
}

/**
 * 主动安全结束旅程。
 *
 * @param instanceId 旅程实例主键
 * @param reason 结束原因，默认 `user_abort`
 * @returns 已结束的旅程
 */
export function endAdventure(instanceId: number, reason = 'user_abort'): Promise<AdventureView> {
  return unwrapApi(http.post<ApiResult<AdventureView>>(`/adventures/${instanceId}/end`, { reason }))
}

/**
 * 查询旅程总结。
 *
 * @param instanceId 旅程实例主键
 * @returns 足迹、任务、事件和行动统计
 */
export function fetchJourneySummary(instanceId: number): Promise<JourneySummary> {
  return unwrapApi(http.get<ApiResult<JourneySummary>>(`/adventures/${instanceId}/summary`))
}
