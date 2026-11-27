<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchJourneySummary, type JourneySummary } from '@/api/adventure'
import { fetchJourneyNarrative, type JourneyNarrative } from '@/api/ai'

const route = useRoute()
const router = useRouter()

const summary = ref<JourneySummary | null>(null)
const loading = ref(false)
const narrative = ref<JourneyNarrative | null>(null)
const narrativeLoading = ref(false)

const statusLabels: Record<string, string> = {
  ACTIVE: '进行中',
  PAUSED: '已暂停',
  COMPLETED: '已完成',
  ABORTED: '已安全结束',
}

const instanceId = computed(() => {
  const param = route.params.instanceId
  return Array.isArray(param) ? Number(param[0]) : Number(param)
})

const statusTagType = computed<'success' | 'warning' | 'primary' | 'info'>(() => {
  if (summary.value?.status === 'ACTIVE') return 'success'
  if (summary.value?.status === 'PAUSED') return 'warning'
  if (summary.value?.status === 'COMPLETED') return 'primary'
  return 'info'
})

const endingLabel = computed(() => {
  if (summary.value?.status === 'COMPLETED') return '游戏主线已收束'
  if (summary.value?.status === 'ABORTED') return '已安全结束'
  return '旅程仍在进行中'
})

const completedMissions = computed(
  () => summary.value?.missions.filter((mission) => mission.completed).length ?? 0,
)

const durationText = computed(() => {
  const minutes = summary.value?.durationMinutes
  if (minutes === null || minutes === undefined) return '进行中'
  const hours = Math.floor(minutes / 60)
  return hours > 0 ? `${hours} 小时 ${minutes % 60} 分` : `${minutes} 分钟`
})

/**
 * 根据路由中的实例 ID 加载服务端旅程总结。
 *
 * 非法 ID 不发请求；加载新实例时清除上一段旅程的 AI 解读，避免展示错配内容。
 */
async function load() {
  if (!Number.isFinite(instanceId.value) || instanceId.value <= 0) return
  loading.value = true
  narrative.value = null
  try {
    summary.value = await fetchJourneySummary(instanceId.value)
  } catch (err) {
    summary.value = null
    ElMessage.error(err instanceof Error ? err.message : '旅程总结加载失败')
  } finally {
    loading.value = false
  }
}

/**
 * 按需请求 AI 旅程解读。
 *
 * 该操作不修改旅程状态，失败只提示用户，现有规则总结仍然可读。
 */
async function loadNarrative() {
  if (!Number.isFinite(instanceId.value) || narrativeLoading.value) return
  narrativeLoading.value = true
  try {
    narrative.value = await fetchJourneyNarrative(instanceId.value)
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : 'AI 解读暂时不可用')
  } finally {
    narrativeLoading.value = false
  }
}

onMounted(load)
watch(() => route.params.instanceId, load)
</script>

<template>
  <main v-loading="loading" class="summary-page">
    <section v-if="summary" class="summary-card">
      <header class="summary-head">
        <div>
          <p class="eyebrow">Journey Summary</p>
          <h1>{{ summary.scene.name }} · 旅程总结</h1>
          <p class="subtitle">实例 #{{ summary.instanceId }} · {{ endingLabel }}</p>
        </div>
        <el-tag :type="statusTagType" round>
          {{ statusLabels[summary.status] ?? summary.status }}
        </el-tag>
      </header>

      <section class="ending">
        <p>{{ summary.endingNarrative }}</p>
      </section>

      <section class="block ai-block">
        <div class="ai-head-row">
          <h2>AI 旅程解读</h2>
          <el-button size="small" type="primary" plain :loading="narrativeLoading" @click="loadNarrative">
            生成 AI 解读
          </el-button>
        </div>
        <el-alert
          v-if="narrative?.degraded"
          type="info"
          :closable="false"
          title="当前为降级模式"
          description="AI 暂不可用，以下为规则生成的旅程摘要；核心结算不受影响。"
          show-icon
        />
        <div v-if="narrative" class="ai-narrative">
          <p>{{ narrative.summary }}</p>
          <ul v-if="narrative.highlights.length" class="ai-highlights">
            <li v-for="item in narrative.highlights" :key="item">{{ item }}</li>
          </ul>
          <p class="note">{{ narrative.safetyTip }}</p>
        </div>
        <p v-else-if="!narrativeLoading" class="muted">
          尚未生成解读；点击按钮后由服务端按当前旅程信息生成。
        </p>
      </section>

      <section class="overview">
        <div class="metric">
          <span>足迹地点</span>
          <strong>{{ summary.visitedLocations.length }}</strong>
        </div>
        <div class="metric">
          <span>探索地点</span>
          <strong>{{ summary.exploredLocationCount }}</strong>
        </div>
        <div class="metric">
          <span>完成任务</span>
          <strong>{{ completedMissions }} / {{ summary.missions.length }}</strong>
        </div>
        <div class="metric">
          <span>行动次数</span>
          <strong>{{ summary.stats.actionCount }}</strong>
        </div>
        <div class="metric">
          <span>游戏时长</span>
          <strong>{{ durationText }}</strong>
        </div>
        <div class="metric">
          <span>结余体力</span>
          <strong>{{ summary.playerState.energy }} / {{ summary.playerState.maxEnergy }}</strong>
        </div>
      </section>

      <section class="block">
        <h2>主线任务</h2>
        <ul v-if="summary.missions.length" class="mission-list">
          <li v-for="mission in summary.missions" :key="mission.missionId" class="mission-row">
            <div class="row-head">
              <strong>{{ mission.name }}</strong>
              <el-tag :type="mission.completed ? 'success' : 'info'" size="small" round>
                {{ mission.completed ? '已完成' : `${mission.progress} / ${mission.objectiveValue}` }}
              </el-tag>
            </div>
            <p v-if="mission.description">{{ mission.description }}</p>
            <p v-if="mission.completed && mission.rewardText" class="reward">{{ mission.rewardText }}</p>
          </li>
        </ul>
        <p v-else class="muted">本场景未配置主线任务。</p>
      </section>

      <section class="block">
        <h2>足迹</h2>
        <ol class="visited-list">
          <li v-for="(location, index) in summary.visitedLocations" :key="location.id">
            <span class="visited-index">{{ index + 1 }}</span>
            <div v-if="location.photos.length" class="visited-photo-strip">
              <img
                v-for="photo in location.photos.slice(0, 3)"
                :key="photo.id"
                :src="photo.imageUrl"
                :alt="photo.altText ?? `${location.name}旅途影像`"
              />
            </div>
            <div class="visited-copy">
              <strong>{{ location.name }}</strong>
              <span v-if="location.altitudeM" class="muted">
                · 游戏设定海拔 {{ location.altitudeM }} m
              </span>
              <el-tag v-if="location.end" type="success" size="small" round>终点</el-tag>
            </div>
          </li>
        </ol>
      </section>

      <section class="block">
        <h2>见闻记录</h2>
        <ul v-if="summary.events.length" class="event-list">
          <li v-for="event in summary.events" :key="event.recordId" class="event-row">
            <div class="row-head">
              <strong>{{ event.title }}</strong>
              <span class="muted">
                {{ event.locationName }} · {{ event.triggerType === 'EXPLORE' ? '探索' : '到达' }}
              </span>
            </div>
            <p>{{ event.narrative }}</p>
            <p v-if="event.safetyNote" class="note">{{ event.safetyNote }}</p>
          </li>
        </ul>
        <p v-else class="muted">本次旅程还没有触发见闻。</p>
      </section>

      <section class="block">
        <h2>行动统计</h2>
        <div class="stats-row">
          <span>行进 {{ summary.stats.moveCount }}</span>
          <span>休息 {{ summary.stats.restCount }}</span>
          <span>饮水 {{ summary.stats.drinkCount }}</span>
          <span>进食 {{ summary.stats.eatCount }}</span>
          <span>探索 {{ summary.stats.exploreCount }}</span>
          <span>观察 {{ summary.stats.observeCount }}</span>
        </div>
      </section>

      <p class="safety-tip">{{ summary.safetyTip }}</p>

      <div class="actions">
        <el-button type="primary" @click="router.push(`/adventure/${summary.instanceId}`)">
          返回旅程
        </el-button>
        <el-button @click="router.push('/adventure')">冒险入口</el-button>
      </div>
    </section>

    <section v-else-if="!loading" class="missing">
      <h1>旅程总结暂不可用</h1>
      <p class="muted">请确认旅程存在且属于当前账号。</p>
      <el-button type="primary" @click="router.push('/adventure')">前往冒险入口</el-button>
    </section>
  </main>
</template>

<style scoped>
.summary-page {
  flex: 1;
  width: min(920px, 100%);
  margin: 0 auto;
  padding: clamp(2rem, 6vw, 4rem) clamp(1.25rem, 4vw, 3rem);
}

.summary-card,
.missing {
  background: #fffdf7;
  border: 1px solid rgba(18, 51, 42, 0.08);
  border-radius: 1.25rem;
  padding: clamp(1.75rem, 4vw, 2.75rem);
  box-shadow: 0 24px 60px rgba(18, 51, 42, 0.12);
}

.summary-head {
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

.ending {
  margin: 1.5rem 0;
  padding: 1.25rem 1.5rem;
  border-left: 4px solid var(--tm-forest);
  border-radius: 0.75rem;
  background: rgba(18, 51, 42, 0.05);
  line-height: 1.8;
  color: #33473d;
}

.overview {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
  gap: 0.9rem;
  margin-bottom: 1.75rem;
}

.metric {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
  padding: 0.9rem 1rem;
  border-radius: 0.9rem;
  background: rgba(18, 51, 42, 0.05);
  color: #5a6b62;
  font-size: 0.85rem;
}

.metric strong {
  color: var(--tm-forest-deep);
  font-size: 1.05rem;
}

.block {
  margin-bottom: 1.75rem;
  padding-top: 1.5rem;
  border-top: 1px solid rgba(18, 51, 42, 0.08);
}

.block h2 {
  margin-bottom: 0.85rem;
  font-size: 1rem;
  letter-spacing: 0.08em;
  color: var(--tm-forest);
}

.ai-head-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
  margin-bottom: 0.85rem;
}

.ai-head-row h2 {
  margin: 0;
}

.ai-block .el-alert {
  margin-bottom: 0.85rem;
}

.ai-narrative {
  padding: 0.9rem 1rem;
  border-radius: 0.85rem;
  background: rgba(18, 51, 42, 0.04);
}

.ai-narrative p {
  margin: 0;
  line-height: 1.8;
  color: #33473d;
}

.ai-highlights {
  margin: 0.6rem 0 0;
  padding-left: 1.1rem;
  display: grid;
  gap: 0.3rem;
  font-size: 0.85rem;
  color: #4b5f55;
}

.ai-narrative .note {
  margin-top: 0.6rem;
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

.row-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
  color: var(--tm-forest-deep);
}

.mission-row p,
.event-row p {
  margin: 0.4rem 0 0;
  font-size: 0.85rem;
  line-height: 1.6;
  color: #5a6b62;
}

.reward {
  color: var(--tm-forest);
}

.visited-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: grid;
  gap: 0.6rem;
}

.visited-list li {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  padding: 0.7rem 0.9rem;
  border-radius: 0.8rem;
  background: rgba(18, 51, 42, 0.04);
  color: #33473d;
}

.visited-photo-strip {
  display: flex;
  flex: 0 0 auto;
  gap: 0.25rem;
}

.visited-photo-strip img {
  width: 2.4rem;
  height: 2.8rem;
  border-radius: 0.38rem;
  object-fit: cover;
}

.visited-copy {
  min-width: 0;
}

.visited-index {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 1.6rem;
  height: 1.6rem;
  border-radius: 50%;
  background: rgba(18, 51, 42, 0.1);
  color: var(--tm-forest);
  font-size: 0.78rem;
}

.stats-row {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem;
  font-size: 0.85rem;
  color: #5a6b62;
}

.stats-row span {
  padding: 0.4rem 0.8rem;
  border-radius: 999px;
  background: rgba(18, 51, 42, 0.05);
}

.muted {
  font-size: 0.78rem;
  color: #8a9a91;
}

.note {
  font-size: 0.75rem;
  color: #8a9a91;
}

.safety-tip {
  margin: 1.5rem 0 0;
  padding-top: 1.25rem;
  border-top: 1px dashed rgba(18, 51, 42, 0.15);
  font-size: 0.78rem;
  line-height: 1.6;
  color: #8a9a91;
}

.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem;
  margin-top: 1.5rem;
}
</style>
