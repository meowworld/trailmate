import { existsSync } from 'node:fs'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'
import type { ActionType } from '@/api/adventure'
import { ACTION_MOMENTS, actionMoment } from '../actionMoments'

describe('action moments', () => {
  it('maps every non-move action and leaves movement on the route gallery', () => {
    const expectedTypes: ActionType[] = ['REST', 'DRINK', 'EAT', 'EXPLORE', 'OBSERVE']

    expect(Object.keys(ACTION_MOMENTS).sort()).toEqual(expectedTypes.sort())
    expect(actionMoment('MOVE')).toBeNull()
  })

  it('points every local action image to an existing asset', () => {
    for (const moment of Object.values(ACTION_MOMENTS)) {
      const assetPath = resolve(process.cwd(), 'public', moment.imageUrl.replace(/^\//, ''))
      expect(existsSync(assetPath), assetPath).toBe(true)
    }
  })
})
