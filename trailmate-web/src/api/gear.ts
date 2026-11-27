import http, { unwrapApi, type ApiResult } from './http'

export interface GearItem {
  gearItemId: number
  code: string
  name: string
  category: string
  description: string | null
  required: boolean
  prepared: boolean
}

export interface GearCatalog {
  items: GearItem[]
}

export interface GearChecklistSummary {
  total: number
  prepared: number
  requiredTotal: number
  requiredPrepared: number
  requiredMissing: string[]
  ready: boolean
}

export interface GearChecklist {
  items: GearItem[]
  summary: GearChecklistSummary
}

/**
 * 查询当前用户可见的装备目录。
 *
 * @returns 装备目录及每项准备状态
 */
export function fetchGearCatalog(): Promise<GearCatalog> {
  return unwrapApi(http.get<ApiResult<GearCatalog>>('/gear/catalog'))
}

/**
 * 查询完整装备清单和必需项汇总。
 *
 * @returns 装备清单与 Java 规则计算出的准备度
 */
export function fetchGearChecklist(): Promise<GearChecklist> {
  return unwrapApi(http.get<ApiResult<GearChecklist>>('/gear/checklist'))
}

/**
 * 幂等更新单件装备的准备状态。
 *
 * @param gearItemId 装备字典主键
 * @param prepared 是否已准备
 * @returns 更新后的完整清单
 */
export function updateGearPrepared(gearItemId: number, prepared: boolean): Promise<GearChecklist> {
  return unwrapApi(http.put<ApiResult<GearChecklist>>(`/gear/checklist/${gearItemId}`, { prepared }))
}
