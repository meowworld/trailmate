import type { ActionType } from '@/api/adventure'

/** 非移动动作的身心调节插画。图片仅用于本地同人练习展示。 */
export interface ActionMoment {
  imageUrl: string
  kicker: string
  title: string
  caption: string
}

export const ACTION_MOMENTS: Partial<Record<ActionType, ActionMoment>> = {
  REST: {
    imageUrl: '/actions/tsunade/rest.webp',
    kicker: '舒展一下',
    title: '元气伸展',
    caption: '停一停，活动肩颈，把呼吸和脚步都放慢。',
  },
  DRINK: {
    imageUrl: '/actions/tsunade/drink.webp',
    kicker: '补一点水',
    title: '小憩补水',
    caption: '坐稳，慢慢补水，让身体重新找回节奏。',
  },
  EAT: {
    imageUrl: '/actions/tsunade/eat.webp',
    kicker: '补充能量',
    title: '饱餐补给',
    caption: '认真吃点东西，恢复精力后再继续旅程。',
  },
  EXPLORE: {
    imageUrl: '/actions/tsunade/explore.webp',
    kicker: '轻装看看',
    title: '整装探索',
    caption: '整理心绪，看看身边还有什么新的发现。',
  },
  OBSERVE: {
    imageUrl: '/actions/tsunade/observe.webp',
    kicker: '调节身心',
    title: '静心观察',
    caption: '不急着赶路，先观察风向、天色和自己的状态。',
  },
}

/**
 * 读取非移动动作的展示插画；MOVE 返回 `null`，继续走地点相册联动。
 *
 * @param type 服务端下发的行动类型
 * @returns 对应插画配置或空值
 */
export function actionMoment(type: ActionType): ActionMoment | null {
  return ACTION_MOMENTS[type] ?? null
}
