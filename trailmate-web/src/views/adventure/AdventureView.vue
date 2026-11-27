<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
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
  type SceneDetail,
} from '@/api/adventure'
import {
  chatWithLeader,
  fetchAiStatus,
  fetchGearAdvice,
  type AiStatus,
  type GearAdvice,
  type LeaderChatResult,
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
const loading = ref(false)
const starting = ref(false)
const actionLoading = ref(false)
const lifecycleLoading = ref(false)

const aiStatus = ref<AiStatus | null>(null)
const chatMessage = ref('')
const chatResult = ref<LeaderChatResult | null>(null)
const gearAdvice = ref<GearAdvice | null>(null)
const chatLoading = ref(false)
const gearLoading = ref(false)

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
    } else {
      adventure.value = await fetchActiveAdventure()
      if (adventure.value) {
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
async function runAction(action: AvailableAction) {
  if (!adventure.value || actionLoading.value) return
  actionLoading.value = true
  try {
    const result = await executeAction(adventure.value.instanceId, {
      actionType: action.type,
      targetLocationId: action.targetLocationId,
      requestId: newRequestId(),
      expectedVersion: adventure.value.playerState.version,
    })
    adventure.value = result.adventure
    if (result.adventure.status === 'COMPLETED') {
      ElMessage.success('你已抵达旅程终点，旅程完成。')
    } else if (result.adventure.status === 'ABORTED') {
      ElMessage.warning('体力或时间耗尽，旅程已安全结束。')
    } else {
      ElMessage.success(result.summary)
    }
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : '行动失败，请刷新后重试')
    await refresh()
  } finally {
    actionLoading.value = false
  }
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
 * 向 AI 领队发送当前输入并展示服务端回复。
 *
 * 问题为空或已有请求进行中时不会重复提交；成功后清空输入框。
 */
async function askLeader() {
  const message = chatMessage.value.trim()
  if (!message || chatLoading.value) return
  chatLoading.value = true
  try {
    chatResult.value = await chatWithLeader(message)
    chatMessage.value = ''
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : 'AI 领队暂时不可用')
  } finally {
    chatLoading.value = false
  }
}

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
        <p class="narrative-label">此刻</p>
        <p class="narrative-text">{{ adventure.narrative }}</p>
      </section>

      <section class="stats">
        <div class="stat stat-wide">
          <div class="stat-head">
            <span>体力</span>
            <strong>{{ adventure.playerState.energy }} / {{ adventure.playerState.maxEnergy }}</strong>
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

      <section v-if="isActive" class="actions">
        <h2>可以选择</h2>
        <div class="action-grid">
          <el-button
            v-for="action in adventure.availableActions"
            :key="`${action.type}-${action.targetLocationId ?? 'self'}`"
            :type="action.type === 'MOVE' ? 'primary' : 'default'"
            :plain="action.type !== 'MOVE'"
            :loading="actionLoading"
            @click="runAction(action)"
          >
            <span class="action-label">{{ action.label }}</span>
            <span v-if="actionHint(action)" class="action-hint">{{ actionHint(action) }}</span>
          </el-button>
        </div>
        <p class="action-note">行动结果由服务端规则结算，页面展示的是游戏内虚拟状态。</p>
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
            placeholder="问问领队：接下来怎么走？"
          />
          <el-button
            type="primary"
            :loading="chatLoading"
            :disabled="!chatMessage.trim()"
            @click="askLeader"
          >
            向领队提问
          </el-button>
        </div>
        <div v-if="chatResult" class="ai-reply">
          <div class="ai-reply-head">
            <strong>领队回复</strong>
            <el-tag v-if="chatResult.degraded" size="small" type="warning" round>降级</el-tag>
          </div>
          <p>{{ chatResult.reply }}</p>
          <p class="ai-tip">{{ chatResult.safetyTip }}</p>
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
    </section>

    <section v-else class="intro-card">
      <p class="eyebrow">Adventure</p>
      <h1>{{ scene?.scene.name ?? '四姑娘山 · 海子沟' }}</h1>
      <p class="intro-text">
        {{ scene?.scene.description ?? '正在读取场景信息…' }}
      </p>

      <ol v-if="scene" class="location-list">
        <li v-for="location in scene.locations" :key="location.id">
          <div class="location-head">
            <strong>{{ location.name }}</strong>
            <el-tag v-if="location.start" size="small" round>起点</el-tag>
            <el-tag v-if="location.end" size="small" type="success" round>终点</el-tag>
            <span v-if="location.altitudeM" class="location-altitude">
              游戏设定海拔 {{ location.altitudeM }} m
            </span>
          </div>
          <p>{{ location.description }}</p>
        </li>
      </ol>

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
    </section>
  </main>
</template>

<style scoped>
.adventure-page {
  flex: 1;
  width: min(980px, 100%);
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

@media (max-width: 640px) {
  .stat-wide {
    grid-column: span 1;
  }
}
</style>
