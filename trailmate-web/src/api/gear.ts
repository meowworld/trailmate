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

export function fetchGearCatalog(): Promise<GearCatalog> {
  return unwrapApi(http.get<ApiResult<GearCatalog>>('/gear/catalog'))
}

export function fetchGearChecklist(): Promise<GearChecklist> {
  return unwrapApi(http.get<ApiResult<GearChecklist>>('/gear/checklist'))
}

export function updateGearPrepared(gearItemId: number, prepared: boolean): Promise<GearChecklist> {
  return unwrapApi(http.put<ApiResult<GearChecklist>>(`/gear/checklist/${gearItemId}`, { prepared }))
}
