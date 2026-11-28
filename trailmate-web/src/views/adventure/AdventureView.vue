<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  endAdventure,
  executeAction,
  fetchActiveAdventure,
  fetchAdventure,
  fetchSceneDetail,
  pauseAdventure,
  resumeAdventure,
  startAdventure,
  type AdventureLog,
  type AdventureView,
  type AvailableAction,
  type JourneyRouteNode,
  type SceneDetail,
} from '@/api/adventure'
import JourneyRouteMap from '@/components/adventure/JourneyRouteMap.vue'
import LocationGallery from '@/components/adventure/LocationGallery.vue'
import { actionMoment } from '@/data/actionMoments'
import {
  fetchAiStatus,
  fetchGearAdvice,
  streamLeaderChat,
  type AiStatus,
  type AiStreamTool,
  type GearAdvice,
} from '@/api/ai'

const route = useRoute()
const router = useRouter()

const SCENE_CODE = 'haizigou'

const actionLabels: Record<string, string> = {
  MOVE: '行进',
  REST: '休息',
  DRINK: '饮水',
  EAT: '进食',
  EXPLORE: '探索',
  OBSERVE: '观察',
}

const statusLabels: Record<string, string> = {
  ACTIVE: '进行中',
  PAUSED: '已暂停',
  COMPLETED: '已完成',
  ABORTED: '已安全结束',
}

const adventure = ref<AdventureView | null>(null)
const scene = ref<SceneDetail | null>(null)
const selectedRouteLocationId = ref<number | null>(null)
const pendingMomentAction = ref<AvailableAction | null>(null)
const momentDialogVisible = ref(false)
const loading = ref(false)
const starting = ref(false)
const actionLoading = ref(false)
const lifecycleLoading = ref(false)

const aiStatus = ref<AiStatus | null>(null)
const chatMessage = ref('')
const chatReply = ref('')
const chatSafetyTip = ref('')
const chatError = ref('')
const chatDegraded = ref(false)
const chatTruncated = ref(false)
const chatTools = ref<AiStreamTool[]>([])
const chatStreaming = ref(false)
const gearAdvice = ref<GearAdvice | null>(null)
const gearLoading = ref(false)
let chatAbortController: AbortController | null = null

const aiAvailable = computed(() => aiStatus.value?.available === true)

const statusTagType = computed<'success' | 'warning' | 'primary' | 'info'>(() => {
  if (adventure.value?.status === 'ACTIVE') return 'success'
  if (adventure.value?.status === 'PAUSED') return 'warning'
  if (adventure.value?.status === 'COMPLETED') return 'primary'
  return 'info'
})

const isActive = computed(() => adventure.value?.status === 'ACTIVE')
const isPaused = computed(() => adventure.value?.status === 'PAUSED')
const isFinished = computed(() => ['COMPLETED', 'ABORTED'].includes(adventure.value?.status ?? ''))

const routeNodes = computed(() => adventure.value?.routeNodes ?? [])
const movementActions = computed(
  () => adventure.value?.availableActions.filter((action) => action.type === 'MOVE') ?? [],
)
const recoveryActions = computed(
  () => adventure.value?.availableActions.filter((action) => action.type !== 'MOVE') ?? [],
)

const selectedRouteNode = computed(() => {
  const selected = routeNodes.value.find(
    (node) => node.location.id === selectedRouteLocationId.value,
  )
  if (selected) return selected
  return routeNodes.value.find((node) => node.current) ?? null
})

const selectedRouteNumber = computed(() => {
  const index = routeNodes.value.findIndex(
    (node) => node.location.id === selectedRouteNode.value?.location.id,
  )
  return index < 0 ? 0 : index + 1
})

const selectedNarrativeLabel = computed(() =>
  selectedRouteNode.value?.current ? '此刻' : '地点印象',
)

const selectedNarrative = computed(() => {
  const node = selectedRouteNode.value
  if (!node) return adventure.value?.narrative ?? ''
  if (node.current) return adventure.value?.narrative ?? node.location.description ?? ''
  return node.location.description ?? `${node.location.name}的游戏路线节点。`
})

const pendingMoment = computed(() =>
  pendingMomentAction.value ? actionMoment(pendingMomentAction.value.type) : null,
)

const introRouteNodes = computed<JourneyRouteNode[]>(() =>
  (scene.value?.locations ?? []).map((location) => ({
    location,
    visited: false,
    current: false,
    explored: false,
  })),
)

const energyPercent = computed(() => {
  const state = adventure.value?.playerState
  if (!state || state.maxEnergy <= 0) return 0
  return Math.round((state.energy / state.maxEnergy) * 100)
})

const energyColor = computed(() => (energyPercent.value > 40 ? '#3f7d5f' : '#c27c3a'))
const timeText = computed(() => formatMinutes(adventure.value?.playerState.timeRemainingMin ?? 0))

/**
 * 将剩余分钟格式化为中文小时/分钟文本。
 *
 * @param total 总分钟数
 * @returns 面向用户的时间文本
 */
function formatMinutes(total: number) {
  const hours = Math.floor(total / 60)
  const minutes = total % 60
  return hours > 0 ? `${hours} 小时 ${minutes} 分` : `${minutes} 分钟`
}

/**
 * 为状态增量添加正负号和可选单位。
 *
 * @param value 增量值
 * @param unit 可选单位
 * @returns 带符号的展示文本
 */
function formatDelta(value: number, unit = '') {
  if (value === 0) return `0${unit}`
  return `${value > 0 ? '+' : ''}${value}${unit}`
}

/**
 * 生成一次行动的幂等请求 ID。
 *
 * 优先使用浏览器加密随机 UUID；旧浏览器回退到时间戳与随机数组合。
 *
 * @returns 请求幂等标识
 */
function newRequestId() {
  return (
    globalThis.crypto?.randomUUID?.() ??
    `${Date.now()}-${Math.random().toString(16).slice(2)}`
  )
}

/**
 * 加载路由指定的旅程，或在无实例参数时恢复当前活动旅程。
 *
 * 无活动旅程时加载场景介绍；访问异常时回退到冒险入口介绍，避免白屏。
 */
async function load() {
  loading.value = true
  adventure.value = null
  try {
    const param = route.params.instanceId
    const instanceId = Array.isArray(param) ? Number(param[0]) : Number(param)
    if (instanceId && Number.isFinite(instanceId)) {
      adventure.value = await fetchAdventure(instanceId)
      selectedRouteLocationId.value = adventure.value.currentLocation.id
    } else {
      adventure.value = await fetchActiveAdventure()
      if (adventure.value) {
        selectedRouteLocationId.value = adventure.value.currentLocation.id
        await router.replace(`/adventure/${adventure.value.instanceId}`)
      } else {
        await loadScene()
      }
    }
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : '旅程加载失败')
    await loadScene()
  } finally {
    loading.value = false
  }
}

/**
 * 加载冒险场景介绍与地点列表，已加载时不重复请求。
 */
async function loadScene() {
  if (scene.value) return
  try {
    scene.value = await fetchSceneDetail(SCENE_CODE)
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : '场景加载失败')
  }
}

/**
 * 静默刷新当前旅程。
 *
 * 操作失败时保留现有页面内容，通常用于版本冲突或网络错误后的状态重同步。
 */
async function refresh() {
  if (!adventure.value) return
  try {
    adventure.value = await fetchAdventure(adventure.value.instanceId)
  } catch {
    // 刷新失败时保留当前画面，下一次操作会再次校验。
  }
}

/**
 * 开始海子沟旅程并跳转到服务端返回的实例地址。
 *
 * 后端对同一用户同一场景的活动旅程保持幂等，可能直接返回已存在实例。
 */
async function start() {
  if (starting.value) return
  starting.value = true
  try {
    const view = await startAdventure(SCENE_CODE, newRequestId())
    adventure.value = view
    selectedRouteLocationId.value = view.currentLocation.id
    await router.replace(`/adventure/${view.instanceId}`)
    ElMessage.success('旅程已开始，按照自己的节奏前进。')
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : '开始旅程失败')
  } finally {
    starting.value = false
  }
}

/**
 * 提交服务端下发的行动，并使用响应中的权威旅程状态替换当前页面。
 *
 * 客户端携带随机幂等键和当前状态版本，不提交任何最终体力、时间或物资值。
 *
 * @param action 服务端允许执行的行动
 */
async function runAction(action: AvailableAction): Promise<boolean> {
  if (!adventure.value || actionLoading.value) return false
  actionLoading.value = true
  try {
    const previousLocationId = adventure.value.currentLocation.id
    const result = await executeAction(adventure.value.instanceId, {
      actionType: action.type,
      targetLocationId: action.targetLocationId,
      requestId: newRequestId(),
      expectedVersion: adventure.value.playerState.version,
    })
    adventure.value = result.adventure
    selectedRouteLocationId.value = result.adventure.currentLocation.id
    if (result.adventure.status === 'COMPLETED') {
      ElMessage.success(`抵达「${result.adventure.currentLocation.name}」，终点节点已点亮。`)
    } else if (result.adventure.status === 'ABORTED') {
      ElMessage.warning('体力或时间耗尽，旅程已安全结束。')
    } else if (result.adventure.currentLocation.id !== previousLocationId) {
      ElMessage.success(`抵达「${result.adventure.currentLocation.name}」，新节点已点亮。`)
    } else {
      ElMessage.success(result.summary)
    }
    return true
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : '行动失败，请刷新后重试')
    await refresh()
    return false
  } finally {
    actionLoading.value = false
  }
}

/**
 * 移动动作立即执行；非移动动作先打开萌图弹窗，由用户确认后再结算。
 *
 * @param action 服务端下发的可用行动
 */
function chooseAction(action: AvailableAction) {
  if (actionLoading.value) return
  if (!actionMoment(action.type)) {
    void runAction(action)
    return
  }
  pendingMomentAction.value = action
  momentDialogVisible.value = true
}

/**
 * 在动作演出弹窗内确认执行，并在服务端结算成功后关闭弹窗。
 */
async function confirmMomentAction() {
  const action = pendingMomentAction.value
  if (!action) return
  const succeeded = await runAction(action)
  if (succeeded) {
    momentDialogVisible.value = false
    pendingMomentAction.value = null
  }
}

/**
 * 打开已到达地点的相册；未到达节点仅提示解锁条件，不改变服务端状态。
 *
 * @param node 用户点击的路线节点
 */
function selectRouteNode(node: JourneyRouteNode) {
  if (!node.visited && !node.current) {
    ElMessage.info(`继续前行，到达「${node.location.name}」后会自动解锁相册。`)
    return
  }
  selectedRouteLocationId.value = node.location.id
}

/**
 * 在暂停和继续之间切换旅程生命周期。
 */
async function togglePause() {
  if (!adventure.value || lifecycleLoading.value) return
  const wasPaused = isPaused.value
  lifecycleLoading.value = true
  try {
    adventure.value = wasPaused
      ? await resumeAdventure(adventure.value.instanceId)
      : await pauseAdventure(adventure.value.instanceId)
    ElMessage.success(wasPaused ? '旅程已继续' : '旅程已暂停')
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : '操作失败，请刷新后重试')
    await refresh()
  } finally {
    lifecycleLoading.value = false
  }
}

/**
 * 经用户确认后安全结束旅程。
 *
 * 取消确认框不会触发后端请求；结束失败时重新拉取服务端状态。
 */
async function finish() {
  if (!adventure.value || lifecycleLoading.value) return
  try {
    await ElMessageBox.confirm(
      '旅程会以“安全结束”收束，不记录失败惩罚；之后可以随时重新开始。',
      '安全结束旅程',
      { confirmButtonText: '安全结束', cancelButtonText: '继续旅程', type: 'warning' },
    )
  } catch {
    return
  }
  lifecycleLoading.value = true
  try {
    adventure.value = await endAdventure(adventure.value.instanceId, 'user_abort')
    ElMessage.success('旅程已安全结束')
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : '结束旅程失败')
    await refresh()
  } finally {
    lifecycleLoading.value = false
  }
}

/**
 * 生成行动按钮上的耗时和体力提示。
 *
 * @param action 可用行动
 * @returns 以中点分隔的简短提示；无可展示信息时返回空字符串
 */
function actionHint(action: AvailableAction) {
  const parts: string[] = []
  if (action.durationMin) parts.push(`耗时 ${action.durationMin} 分`)
  if (action.energyCost) parts.push(`体力 -${action.energyCost}`)
  return parts.join(' · ')
}

/**
 * 将行动日志中的资源增量转换为可展示的多个文本片段。
 *
 * @param log 行动日志
 * @returns 体力、时间及非零饮水/食物增量
 */
function logDeltas(log: AdventureLog) {
  const parts = [`体力 ${formatDelta(log.energyDelta)}`, `时间 ${formatDelta(log.timeDelta)} 分`]
  if (log.waterDelta !== 0) parts.push(`饮水 ${formatDelta(log.waterDelta)}`)
  if (log.foodDelta !== 0) parts.push(`食物 ${formatDelta(log.foodDelta)}`)
  return parts
}

/**
 * 读取 AI 可用性；失败时保持主旅程功能可用。
 */
async function loadAiStatus() {
  try {
    aiStatus.value = await fetchAiStatus()
  } catch {
    // 状态读取失败不阻塞旅程主流程。
  }
}

/**
 * 流式向 AI 领队提问：增量展示文本，done 事件到达后用服务端最终文本覆盖。
 *
 * 停止生成或组件卸载时通过 AbortController 取消请求；失败时只提示，
 * 不影响旅程状态与已有行动。
 */
async function askLeader() {
  const message = chatMessage.value.trim()
  if (!message || chatStreaming.value) return
  chatStreaming.value = true
  chatReply.value = ''
  chatSafetyTip.value = ''
  chatError.value = ''
  chatDegraded.value = false
  chatTruncated.value = false
  chatTools.value = []
  const controller = new AbortController()
  chatAbortController = controller
  let doneReceived = false
  try {
    await streamLeaderChat(
      message,
      {
        onMeta: (meta) => {
          chatSafetyTip.value = meta.safetyTip
          if (!meta.available) chatDegraded.value = true
        },
        onTool: (tool) => {
          if (!chatTools.value.some((item) => item.name === tool.name)) {
            chatTools.value.push(tool)
          }
        },
        onDelta: (delta) => {
          chatReply.value += delta.text
        },
        onDone: (done) => {
          doneReceived = true
          chatReply.value = done.reply
          chatSafetyTip.value = done.safetyTip
          chatDegraded.value = done.degraded
          chatTruncated.value = done.truncated
          chatError.value = done.error ?? ''
          for (const label of done.tools) {
            if (!chatTools.value.some((item) => item.label === label)) {
              chatTools.value.push({ name: label, label, ok: true })
            }
          }
        },
      },
      controller.signal,
    )
    if (!doneReceived && !controller.signal.aborted) {
      chatError.value = '流式响应未完整结束，请重试。'
    } else if (doneReceived) {
      chatMessage.value = ''
    }
  } catch (err) {
    if (controller.signal.aborted) {
      chatError.value = '已停止生成。'
    } else {
      chatError.value = err instanceof Error ? err.message : 'AI 领队暂时不可用'
      ElMessage.error(chatError.value)
    }
  } finally {
    chatStreaming.value = false
    if (chatAbortController === controller) chatAbortController = null
  }
}

/**
 * 停止当前流式生成；已收到的增量文本保留，服务端不会因此修改任何游戏状态。
 */
function stopLeader() {
  chatAbortController?.abort()
}

onBeforeUnmount(() => {
  chatAbortController?.abort()
})

/**
 * 请求装备建议并展示模型建议或规则降级结果。
 */
async function loadGearAdvice() {
  if (gearLoading.value) return
  gearLoading.value = true
  try {
    gearAdvice.value = await fetchGearAdvice()
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : '装备建议暂时不可用')
  } finally {
    gearLoading.value = false
  }
}

onMounted(() => {
  load()
  loadAiStatus()
})
</script>

<template>
  <main v-loading="loading" class="adventure-page">
    <section v-if="adventure" class="adventure-card">
      <header class="adventure-head">
        <div>
          <p class="eyebrow">Adventure</p>
          <h1>{{ adventure.scene.name }}</h1>
          <p class="subtitle">
            {{ adventure.currentLocation.name }}
            <span v-if="adventure.currentLocation.altitudeM">
              · 游戏设定海拔 {{ adventure.currentLocation.altitudeM }} m
            </span>
          </p>
        </div>
        <el-tag :type="statusTagType" round>
          {{ statusLabels[adventure.status] ?? adventure.status }}
        </el-tag>
      </header>

      <div class="journey-layout">
        <aside class="route-column">
          <JourneyRouteMap
            :nodes="adventure.routeNodes"
            :selected-location-id="selectedRouteNode?.location.id ?? null"
            @select="selectRouteNode"
          />
          <p class="route-side-help">路线与右侧相册保持联动。</p>
        </aside>

        <div class="journey-main">
          <LocationGallery
            :node="selectedRouteNode"
            :unlocked="true"
            :node-number="selectedRouteNumber"
          />

          <el-alert
            v-if="isPaused"
            type="info"
            :closable="false"
            title="旅程已暂停"
            description="可以继续旅程，也可以随时安全结束。"
            show-icon
          />
          <el-alert
            v-else-if="isFinished"
            :type="adventure.status === 'COMPLETED' ? 'success' : 'warning'"
            :closable="false"
            :title="adventure.status === 'COMPLETED' ? '旅程完成' : '旅程已安全结束'"
            :description="adventure.narrative"
            show-icon
          />

          <section class="narrative">
            <p class="narrative-label">{{ selectedNarrativeLabel }}</p>
            <p class="narrative-text">{{ selectedNarrative }}</p>
          </section>

      <section v-if="adventure.missions.length" class="missions">
        <h2>主线任务</h2>
        <ul class="mission-list">
          <li v-for="mission in adventure.missions" :key="mission.missionId" class="mission-row">
            <div class="mission-head">
              <strong>{{ mission.name }}</strong>
              <el-tag :type="mission.completed ? 'success' : 'info'" size="small" round>
                {{ mission.completed ? '已完成' : `${mission.progress} / ${mission.objectiveValue}` }}
              </el-tag>
            </div>
            <p v-if="mission.description" class="mission-desc">{{ mission.description }}</p>
          </li>
        </ul>
      </section>

      <section class="ai-panel">
        <div class="ai-head">
          <h2>AI 领队</h2>
          <el-tag v-if="aiAvailable" type="success" size="small" round>在线</el-tag>
          <el-tag v-else-if="aiStatus" type="info" size="small" round>降级模式</el-tag>
        </div>
        <el-alert
          v-if="aiStatus && !aiAvailable"
          type="info"
          :closable="false"
          :title="aiStatus.degradedMessage ?? 'AI 当前不可用'"
          description="你仍可正常行动；AI 内容仅是游戏化体验，不替代真实户外判断。"
          show-icon
        />
        <div class="ai-chat">
          <el-input
            v-model="chatMessage"
            type="textarea"
            :rows="2"
            maxlength="500"
            show-word-limit
            :disabled="chatStreaming"
            placeholder="问问领队：接下来怎么走？"
          />
          <div class="ai-chat-actions">
            <el-button
              v-if="chatStreaming"
              type="danger"
              plain
              @click="stopLeader"
            >
              停止生成
            </el-button>
            <el-button
              v-else
              type="primary"
              :disabled="!chatMessage.trim()"
              @click="askLeader"
            >
              向领队提问
            </el-button>
          </div>
        </div>
        <div v-if="chatTools.length" class="ai-tools">
          <span class="ai-tools-label">已查询</span>
          <el-tag
            v-for="tool in chatTools"
            :key="tool.name"
            size="small"
            :type="tool.ok ? 'success' : 'danger'"
            round
          >
            {{ tool.label }}{{ tool.ok ? '' : '（失败）' }}
          </el-tag>
        </div>
        <div v-if="chatReply || chatError || chatStreaming" class="ai-reply">
          <div class="ai-reply-head">
            <strong>领队回复</strong>
            <el-tag v-if="chatDegraded" size="small" type="warning" round>降级</el-tag>
            <el-tag v-else-if="chatStreaming" size="small" type="info" round>生成中</el-tag>
            <el-tag v-if="chatTruncated" size="small" type="info" round>已截断</el-tag>
          </div>
          <p class="ai-reply-text">
            {{ chatReply }}<span v-if="chatStreaming" class="ai-cursor">▍</span>
          </p>
          <el-alert
            v-if="chatError"
            :title="chatError"
            type="warning"
            :closable="false"
            show-icon
          />
          <p v-if="chatSafetyTip" class="ai-tip">{{ chatSafetyTip }}</p>
        </div>
        <div class="ai-gear">
          <el-button plain :loading="gearLoading" @click="loadGearAdvice">获取装备建议</el-button>
          <div v-if="gearAdvice" class="ai-gear-result">
            <div class="ai-reply-head">
              <strong>装备建议</strong>
              <el-tag v-if="gearAdvice.degraded" size="small" type="warning" round>降级</el-tag>
            </div>
            <p>{{ gearAdvice.summary }}</p>
            <ul v-if="gearAdvice.items.length" class="ai-gear-list">
              <li v-for="item in gearAdvice.items" :key="item.code">
                <strong>{{ item.name }}</strong>
                <span>{{ item.reason }}</span>
              </li>
            </ul>
            <p class="ai-tip">{{ gearAdvice.safetyTip }}</p>
          </div>
        </div>
      </section>

      <section v-if="adventure.currentNpcs.length" class="npcs">
        <h2>此地人物</h2>
        <div class="npc-grid">
          <article v-for="npc in adventure.currentNpcs" :key="npc.id" class="npc-card">
            <div class="npc-head">
              <strong>{{ npc.name }}</strong>
              <el-tag size="small" round>{{ npc.role }}</el-tag>
            </div>
            <p>{{ npc.description }}</p>
            <p v-if="npc.safetyNote" class="npc-note">{{ npc.safetyNote }}</p>
          </article>
        </div>
      </section>

      <section v-if="adventure.latestEvents.length" class="events">
        <h2>最近见闻</h2>
        <ul class="event-list">
          <li v-for="event in adventure.latestEvents" :key="event.recordId" class="event-row">
            <div class="event-head">
              <strong>{{ event.title }}</strong>
              <span>{{ event.locationName }} · {{ event.triggerType === 'EXPLORE' ? '探索' : '到达' }}</span>
            </div>
            <p>{{ event.narrative }}</p>
            <p v-if="event.safetyNote" class="event-note">{{ event.safetyNote }}</p>
          </li>
        </ul>
      </section>

      <section class="lifecycle">
        <el-button
          v-if="isActive || isPaused"
          :loading="lifecycleLoading"
          @click="togglePause"
        >
          {{ isPaused ? '继续旅程' : '暂停旅程' }}
        </el-button>
        <el-button
          v-if="isActive || isPaused"
          type="danger"
          plain
          :loading="lifecycleLoading"
          @click="finish"
        >
          安全结束
        </el-button>
        <el-button v-if="isFinished" type="primary" plain @click="router.push(`/journey/${adventure.instanceId}/summary`)">
          查看旅程总结
        </el-button>
        <el-button v-if="isFinished" type="primary" :loading="starting" @click="start">
          重新开始旅程
        </el-button>
        <el-button v-if="isFinished" plain @click="router.push('/preparation')">
          检查行前准备
        </el-button>
      </section>

      <section class="logs">
        <h2>旅程日志</h2>
        <ul v-if="adventure.latestLogs.length" class="log-list">
          <li v-for="log in adventure.latestLogs" :key="log.id" class="log-row">
            <div class="log-head">
              <strong>{{ actionLabels[log.actionType] ?? log.actionType }}</strong>
              <span>{{ new Date(log.createTime).toLocaleString() }}</span>
            </div>
            <p class="log-summary">{{ log.summary }}</p>
            <div class="log-deltas">
              <span v-for="delta in logDeltas(log)" :key="delta">{{ delta }}</span>
            </div>
          </li>
        </ul>
        <p v-else class="logs-empty">还没有行动记录，迈出第一步吧。</p>
      </section>

          <p class="safety-tip">{{ adventure.safetyTip }}</p>
        </div>

        <aside class="action-column">
          <section v-if="isActive" class="side-panel actions">
            <div class="side-panel-head">
              <span>NEXT STEP</span>
              <strong>下一步选择</strong>
            </div>

            <div v-if="movementActions.length" class="action-group">
              <p class="action-group-label">选择地点</p>
              <div class="action-grid">
                <el-button
                  v-for="action in movementActions"
                  :key="`${action.type}-${action.targetLocationId ?? 'self'}`"
                  type="primary"
                  :loading="actionLoading"
                  @click="chooseAction(action)"
                >
                  <span class="action-visual move">↗</span>
                  <span class="action-copy">
                    <span class="action-label">{{ action.label }}</span>
                    <span v-if="actionHint(action)" class="action-hint">
                      {{ actionHint(action) }}
                    </span>
                  </span>
                  <span class="action-arrow">→</span>
                </el-button>
              </div>
            </div>

            <div v-if="recoveryActions.length" class="action-group">
              <p class="action-group-label">调节身心</p>
              <div class="action-grid">
                <el-button
                  v-for="action in recoveryActions"
                  :key="action.type"
                  plain
                  :loading="actionLoading"
                  @click="chooseAction(action)"
                >
                  <span class="action-visual">
                    <img
                      :src="actionMoment(action.type)?.imageUrl"
                      :alt="actionMoment(action.type)?.title"
                    />
                  </span>
                  <span class="action-copy">
                    <span class="action-label">{{ action.label }}</span>
                    <span v-if="actionHint(action)" class="action-hint">
                      {{ actionHint(action) }}
                    </span>
                  </span>
                  <span class="action-arrow">→</span>
                </el-button>
              </div>
            </div>
            <p class="action-note">行动由服务端规则结算，展示的是游戏内虚拟状态。</p>
          </section>

          <section v-else class="side-panel action-paused">
            <div class="side-panel-head">
              <span>行动</span>
              <strong>{{ isPaused ? '旅程暂停中' : '旅程已结束' }}</strong>
            </div>
            <p>{{ isPaused ? '继续旅程后可再次选择行动。' : '可在下方查看总结或重新开始。' }}</p>
          </section>

          <section class="side-panel status-panel">
            <div class="side-panel-head">
              <span>当前位置</span>
              <strong>{{ adventure.currentLocation.name }}</strong>
            </div>
            <section class="stats">
              <div class="stat stat-wide">
                <div class="stat-head">
                  <span>体力</span>
                  <strong>
                    {{ adventure.playerState.energy }} / {{ adventure.playerState.maxEnergy }}
                  </strong>
                </div>
                <el-progress
                  :percentage="energyPercent"
                  :stroke-width="8"
                  :show-text="false"
                  :color="energyColor"
                />
              </div>
              <div class="stat">
                <span>剩余时间</span>
                <strong>{{ timeText }}</strong>
              </div>
              <div class="stat">
                <span>饮水</span>
                <strong>{{ adventure.playerState.waterUnits }} 份</strong>
              </div>
              <div class="stat">
                <span>食物</span>
                <strong>{{ adventure.playerState.foodUnits }} 份</strong>
              </div>
            </section>
          </section>
        </aside>
      </div>

      <el-dialog
        v-model="momentDialogVisible"
        class="action-moment-dialog"
        width="500px"
        append-to-body
        :show-close="!actionLoading"
        :close-on-click-modal="!actionLoading"
        :close-on-press-escape="!actionLoading"
        @closed="pendingMomentAction = null"
      >
        <template #header>
          <div class="moment-dialog-title">
            <span>ACTION MOMENT</span>
            <strong>{{ pendingMomentAction?.label ?? '动作演出' }}</strong>
          </div>
        </template>

        <div v-if="pendingMoment" class="moment-dialog-body">
          <div class="moment-dialog-art">
            <img :src="pendingMoment.imageUrl" :alt="pendingMoment.title" />
            <div class="moment-dialog-shade"></div>
            <span>纲手 · 本地同人参考</span>
            <div>
              <small>{{ pendingMoment.kicker }}</small>
              <h3>{{ pendingMoment.title }}</h3>
            </div>
          </div>
          <p class="moment-dialog-caption">{{ pendingMoment.caption }}</p>
          <p v-if="pendingMomentAction && actionHint(pendingMomentAction)" class="moment-dialog-hint">
            {{ actionHint(pendingMomentAction) }}
          </p>
          <p class="moment-dialog-note">
            动作图片只用于游戏氛围；行动结果、体力与时间由服务端规则结算。
          </p>
        </div>

        <template #footer>
          <div class="moment-dialog-actions">
            <el-button :disabled="actionLoading" @click="momentDialogVisible = false">
              再想想
            </el-button>
            <el-button type="primary" :loading="actionLoading" @click="confirmMomentAction">
              确认执行
            </el-button>
          </div>
        </template>
      </el-dialog>
    </section>

    <section v-else class="intro-card">
      <p class="eyebrow">Adventure</p>
      <h1>{{ scene?.scene.name ?? '四姑娘山 · 海子沟' }}</h1>
      <p class="intro-text">
        {{ scene?.scene.description ?? '正在读取场景信息…' }}
      </p>

      <div class="journey-layout intro-layout">
        <aside class="route-column">
          <JourneyRouteMap
            :nodes="introRouteNodes"
            :selected-location-id="null"
            @select="selectRouteNode"
          />
          <p class="route-side-help">出发后，走到哪里就解锁哪里的照片。</p>
        </aside>

        <div class="journey-main">
          <LocationGallery
            v-if="introRouteNodes[0]"
            :node="introRouteNodes[0]"
            :unlocked="false"
            :node-number="1"
          />

          <el-alert
            type="info"
            :closable="false"
            title="开始前请确认"
            description="需要完成徒步者档案，并在行前准备中备齐全部必需装备。"
            show-icon
          />

          <div class="intro-actions">
            <el-button type="primary" size="large" :loading="starting" @click="start">
              开始旅程
            </el-button>
            <el-button size="large" @click="router.push('/profile')">徒步者档案</el-button>
            <el-button size="large" @click="router.push('/preparation')">行前准备</el-button>
          </div>

          <p class="safety-tip">{{ scene?.safetyTip }}</p>
        </div>
      </div>
    </section>
  </main>
</template>

<style scoped>
.adventure-page {
  flex: 1;
  width: min(1460px, 100%);
  margin: 0 auto;
  padding: clamp(2rem, 6vw, 4rem) clamp(1.25rem, 4vw, 3rem);
}

.adventure-card,
.intro-card {
  background: #fffdf7;
  border: 1px solid rgba(18, 51, 42, 0.08);
  border-radius: 1.25rem;
  padding: clamp(1.75rem, 4vw, 2.75rem);
  box-shadow: 0 24px 60px rgba(18, 51, 42, 0.12);
}

.adventure-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 1rem;
  margin-bottom: 1.25rem;
}

.eyebrow {
  margin-bottom: 0.5rem;
  font-size: 0.75rem;
  letter-spacing: 0.3em;
  text-transform: uppercase;
  color: var(--tm-forest);
}

h1 {
  margin-bottom: 0.5rem;
  font-size: clamp(1.6rem, 3.5vw, 2.1rem);
  color: var(--tm-forest-deep);
}

.subtitle {
  margin: 0;
  color: #5a6b62;
}

.journey-layout {
  display: grid;
  grid-template-columns: 18.5rem minmax(0, 1fr) 18.5rem;
  align-items: start;
  gap: 1rem;
}

.route-column {
  position: sticky;
  top: 1rem;
  align-self: start;
}

.route-side-help {
  margin: 0.65rem 0 0;
  color: #8a9a91;
  font-size: 0.68rem;
  text-align: center;
}

.journey-main {
  min-width: 0;
}

.intro-layout {
  grid-template-columns: 19.5rem minmax(0, 1fr);
  margin-top: 1.2rem;
}

.action-column {
  position: sticky;
  top: 1rem;
  align-self: start;
  display: grid;
  gap: 0.85rem;
}

.side-panel {
  padding: 1rem;
  border: 1px solid rgba(18, 51, 42, 0.11);
  border-radius: 1rem;
  background: rgba(255, 253, 247, 0.94);
  box-shadow: 0 14px 34px rgba(18, 51, 42, 0.07);
}

.side-panel-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 0.75rem;
  margin-bottom: 0.85rem;
  padding-bottom: 0.65rem;
  border-bottom: 1px solid rgba(18, 51, 42, 0.08);
}

.side-panel-head span {
  color: #819088;
  font-size: 0.65rem;
  letter-spacing: 0.08em;
}

.side-panel-head strong {
  color: var(--tm-forest-deep);
  font-size: 0.86rem;
  text-align: right;
}

.action-column .stats {
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0.5rem;
  margin: 0;
}

.action-group + .action-group {
  margin-top: 0.8rem;
  padding-top: 0.75rem;
  border-top: 1px dashed rgba(18, 51, 42, 0.1);
}

.action-group-label {
  margin: 0 0 0.48rem;
  color: #788a80;
  font-size: 0.64rem;
  font-weight: 700;
  letter-spacing: 0.08em;
}

.action-column .stat {
  gap: 0.2rem;
  padding: 0.68rem 0.72rem;
  font-size: 0.7rem;
}

.action-column .stat strong {
  font-size: 0.86rem;
}

.action-column .stat-head {
  margin-bottom: 0.2rem;
}

.action-column .action-grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: 0.5rem;
}

.action-column .action-grid .el-button {
  width: 100%;
  height: auto;
  min-height: 3rem;
  margin-left: 0;
  padding: 0.62rem 0.72rem;
  gap: 0.55rem;
  justify-content: space-between;
  text-align: left;
}

.action-visual {
  display: grid;
  width: 2.45rem;
  height: 2.7rem;
  flex: 0 0 auto;
  overflow: hidden;
  place-items: center;
  border-radius: 0.58rem;
  background: rgba(18, 51, 42, 0.07);
}

.action-visual img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center 20%;
}

.action-visual.move {
  color: var(--tm-forest);
  background: rgba(216, 237, 154, 0.42);
  font-size: 1rem;
}

.action-copy {
  display: block;
  flex: 1;
  min-width: 0;
}

.action-arrow {
  flex: 0 0 auto;
  margin-left: 0.5rem;
  font-size: 1rem;
}

.action-column .action-hint {
  font-size: 0.64rem;
}

.action-column .action-note {
  margin-top: 0.65rem;
  font-size: 0.65rem;
}

.action-paused p {
  margin: 0;
  color: #6f8177;
  font-size: 0.75rem;
  line-height: 1.65;
}

.narrative {
  margin: 1.5rem 0;
  padding: 1.25rem 1.5rem;
  border-left: 4px solid var(--tm-forest);
  border-radius: 0.75rem;
  background: rgba(18, 51, 42, 0.05);
}

.narrative-label {
  margin-bottom: 0.4rem;
  font-size: 0.75rem;
  letter-spacing: 0.25em;
  color: var(--tm-forest);
}

.narrative-text {
  margin: 0;
  line-height: 1.8;
  color: #33473d;
}

.stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 0.9rem;
  margin-bottom: 1.75rem;
}

.stat {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
  padding: 0.9rem 1rem;
  border-radius: 0.9rem;
  background: rgba(18, 51, 42, 0.05);
  color: #5a6b62;
  font-size: 0.85rem;
}

.stat strong {
  color: var(--tm-forest-deep);
  font-size: 1.05rem;
}

.stat-wide {
  grid-column: span 2;
}

.stat-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 0.45rem;
}

.actions h2,
.logs h2,
.missions h2,
.npcs h2,
.events h2 {
  margin-bottom: 0.85rem;
  font-size: 1rem;
  letter-spacing: 0.08em;
  color: var(--tm-forest);
}

.missions,
.npcs,
.events {
  margin-bottom: 1.75rem;
}

.mission-list,
.event-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: grid;
  gap: 0.75rem;
}

.mission-row,
.event-row {
  padding: 0.9rem 1rem;
  border-radius: 0.85rem;
  background: rgba(18, 51, 42, 0.04);
}

.mission-head,
.event-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
  color: var(--tm-forest-deep);
}

.mission-desc,
.event-row p {
  margin: 0.4rem 0 0;
  font-size: 0.85rem;
  line-height: 1.6;
  color: #5a6b62;
}

.event-head span {
  font-size: 0.75rem;
  color: #8a9a91;
}

.event-note,
.npc-note {
  font-size: 0.75rem;
  color: #8a9a91;
}

.npc-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 0.85rem;
}

.npc-card {
  padding: 1rem 1.1rem;
  border-radius: 0.9rem;
  background: rgba(18, 51, 42, 0.04);
}

.npc-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
  color: var(--tm-forest-deep);
}

.npc-card p {
  margin: 0.45rem 0 0;
  font-size: 0.85rem;
  line-height: 1.6;
  color: #5a6b62;
}

.action-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem;
}

.action-grid .el-button {
  height: auto;
  min-height: 2.75rem;
  padding: 0.6rem 1.1rem;
}

.action-label {
  display: block;
}

.action-hint {
  display: block;
  margin-top: 0.15rem;
  font-size: 0.72rem;
  opacity: 0.7;
}

.action-note {
  margin: 0.85rem 0 0;
  font-size: 0.78rem;
  color: #8a9a91;
}

.ai-panel {
  margin-bottom: 1.75rem;
  padding: 1.25rem 1.35rem;
  border: 1px dashed rgba(18, 51, 42, 0.18);
  border-radius: 1rem;
  background: rgba(18, 51, 42, 0.03);
}

.ai-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 0.85rem;
}

.ai-head h2 {
  margin: 0;
  font-size: 1rem;
  letter-spacing: 0.08em;
  color: var(--tm-forest);
}

.ai-chat {
  display: flex;
  align-items: flex-end;
  gap: 0.75rem;
  margin-top: 0.85rem;
}

.ai-chat .el-textarea {
  flex: 1;
}

.ai-chat-actions {
  display: flex;
  align-items: flex-end;
}

.ai-tools {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.4rem;
  margin-top: 0.6rem;
}

.ai-tools-label {
  font-size: 0.75rem;
  color: #8a9a91;
}

.ai-reply-text {
  white-space: pre-wrap;
}

.ai-cursor {
  color: var(--tm-forest);
  animation: ai-blink 1s step-end infinite;
}

@keyframes ai-blink {
  50% {
    opacity: 0;
  }
}

.ai-reply,
.ai-gear-result {
  margin-top: 1rem;
  padding: 0.9rem 1rem;
  border: 1px solid rgba(18, 51, 42, 0.08);
  border-radius: 0.85rem;
  background: #fffdf7;
}

.ai-reply-head {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  margin-bottom: 0.4rem;
  color: var(--tm-forest-deep);
}

.ai-reply p,
.ai-gear-result p {
  margin: 0.4rem 0 0;
  font-size: 0.85rem;
  line-height: 1.7;
  color: #4b5f55;
}

.ai-gear {
  margin-top: 1rem;
}

.ai-gear-list {
  margin: 0.6rem 0 0;
  padding: 0;
  list-style: none;
  display: grid;
  gap: 0.5rem;
}

.ai-gear-list li {
  display: flex;
  gap: 0.5rem;
  font-size: 0.85rem;
  color: #4b5f55;
}

.ai-gear-list strong {
  color: var(--tm-forest-deep);
}

.ai-tip {
  font-size: 0.75rem;
  color: #8a9a91;
}

.lifecycle {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem;
  margin: 1.75rem 0;
  padding-top: 1.5rem;
  border-top: 1px solid rgba(18, 51, 42, 0.08);
}

.logs {
  padding-top: 1.5rem;
  border-top: 1px solid rgba(18, 51, 42, 0.08);
}

.log-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: grid;
  gap: 0.75rem;
}

.log-row {
  padding: 0.9rem 1rem;
  border-radius: 0.85rem;
  background: rgba(18, 51, 42, 0.04);
}

.log-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
  color: var(--tm-forest-deep);
  font-size: 0.9rem;
}

.log-head span {
  font-size: 0.75rem;
  color: #8a9a91;
}

.log-summary {
  margin: 0.4rem 0;
  color: #4b5f55;
  line-height: 1.6;
}

.log-deltas {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem;
  font-size: 0.78rem;
  color: #7a8a81;
}

.logs-empty {
  margin: 0;
  color: #8a9a91;
}

.intro-text {
  margin-bottom: 1.5rem;
  line-height: 1.8;
  color: #43574d;
}

.location-list {
  display: grid;
  gap: 0.85rem;
  margin: 0 0 1.5rem;
  padding: 0;
  list-style: none;
}

.location-list li {
  padding: 0.9rem 1rem;
  border-radius: 0.9rem;
  background: rgba(18, 51, 42, 0.04);
}

.location-head {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 0.5rem;
  color: var(--tm-forest-deep);
}

.location-altitude {
  font-size: 0.75rem;
  color: #8a9a91;
}

.location-list p {
  margin: 0.4rem 0 0;
  font-size: 0.85rem;
  line-height: 1.6;
  color: #7a8a81;
}

.intro-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem;
  margin-top: 1.25rem;
}

.safety-tip {
  margin: 1.5rem 0 0;
  padding-top: 1.25rem;
  border-top: 1px dashed rgba(18, 51, 42, 0.15);
  font-size: 0.78rem;
  line-height: 1.6;
  color: #8a9a91;
}

:global(.action-moment-dialog) {
  overflow: hidden;
  border-radius: 1.2rem;
  background: #fffdf7;
  box-shadow: 0 2rem 5rem rgba(12, 45, 37, 0.25);
}

:global(.action-moment-dialog .el-dialog__header) {
  margin-right: 0;
  padding: 1.1rem 1.25rem 0.65rem;
}

:global(.action-moment-dialog .el-dialog__body) {
  padding: 0.35rem 1.25rem 1rem;
}

:global(.action-moment-dialog .el-dialog__footer) {
  padding: 0.75rem 1.25rem 1.1rem;
  border-top: 1px solid rgba(18, 51, 42, 0.08);
}

:global(.action-moment-dialog .moment-dialog-title) {
  display: flex;
  flex-direction: column;
  gap: 0.16rem;
}

:global(.action-moment-dialog .moment-dialog-title span) {
  color: var(--tm-forest);
  font-size: 0.62rem;
  font-weight: 700;
  letter-spacing: 0.2em;
}

:global(.action-moment-dialog .moment-dialog-title strong) {
  color: var(--tm-forest-deep);
  font-size: 1.18rem;
}

:global(.action-moment-dialog .moment-dialog-art) {
  position: relative;
  height: 20rem;
  overflow: hidden;
  border-radius: 0.9rem;
  background: #1a211d;
}

:global(.action-moment-dialog .moment-dialog-art > img) {
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center 20%;
}

:global(.action-moment-dialog .moment-dialog-shade) {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(8, 28, 22, 0.01) 35%, rgba(8, 28, 22, 0.84) 100%);
}

:global(.action-moment-dialog .moment-dialog-art > span) {
  position: absolute;
  top: 0.8rem;
  right: 0.8rem;
  padding: 0.28rem 0.55rem;
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 999px;
  color: rgba(255, 255, 255, 0.88);
  background: rgba(8, 28, 22, 0.46);
  font-size: 0.6rem;
  backdrop-filter: blur(8px);
}

:global(.action-moment-dialog .moment-dialog-art > div:last-child) {
  position: absolute;
  right: 1rem;
  bottom: 0.9rem;
  left: 1rem;
  color: #fff;
}

:global(.action-moment-dialog .moment-dialog-art small) {
  color: #e5f1c7;
  font-size: 0.65rem;
  letter-spacing: 0.12em;
}

:global(.action-moment-dialog .moment-dialog-art h3) {
  margin: 0.1rem 0 0;
  font-size: 1.7rem;
}

:global(.action-moment-dialog .moment-dialog-caption) {
  margin: 0.85rem 0 0;
  color: #40564a;
  font-size: 0.92rem;
  line-height: 1.75;
}

:global(.action-moment-dialog .moment-dialog-hint) {
  display: inline-block;
  margin: 0.65rem 0 0;
  padding: 0.34rem 0.65rem;
  border-radius: 999px;
  color: var(--tm-forest);
  background: rgba(18, 51, 42, 0.06);
  font-size: 0.72rem;
}

:global(.action-moment-dialog .moment-dialog-note) {
  margin: 0.65rem 0 0;
  color: #8a9a91;
  font-size: 0.68rem;
  line-height: 1.6;
}

:global(.action-moment-dialog .moment-dialog-actions) {
  display: flex;
  justify-content: flex-end;
  gap: 0.6rem;
}

@media (max-width: 640px) {
  .stat-wide {
    grid-column: span 1;
  }
}
</style>
