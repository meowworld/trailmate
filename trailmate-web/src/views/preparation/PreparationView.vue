<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  fetchGearChecklist,
  updateGearPrepared,
  type GearChecklist,
  type GearItem,
} from '@/api/gear'

const CATEGORY_ORDER = ['FOOTWEAR', 'CLOTHING', 'SAFETY', 'WATER', 'FOOD', 'TOOL', 'OTHER']

const CATEGORY_LABELS: Record<string, string> = {
  FOOTWEAR: '足部装备',
  CLOTHING: '衣物与保暖',
  SAFETY: '安全与急救',
  WATER: '饮水',
  FOOD: '食物',
  TOOL: '工具',
  OTHER: '其他',
}

const router = useRouter()
const checklist = ref<GearChecklist | null>(null)
const loading = ref(false)
const updatingIds = ref<number[]>([])

const summary = computed(() => checklist.value?.summary ?? null)

const progressPercent = computed(() => {
  if (!summary.value || summary.value.total === 0) {
    return 0
  }
  return Math.round((summary.value.prepared / summary.value.total) * 100)
})

const missingItems = computed(() =>
  (checklist.value?.items ?? []).filter((item) => item.required && !item.prepared),
)

const groups = computed(() => {
  const grouped = new Map<string, GearItem[]>()
  for (const item of checklist.value?.items ?? []) {
    const list = grouped.get(item.category) ?? []
    list.push(item)
    grouped.set(item.category, list)
  }
  const known = CATEGORY_ORDER.filter((category) => grouped.has(category))
  const unknown = [...grouped.keys()].filter((category) => !CATEGORY_ORDER.includes(category))
  return [...known, ...unknown].map((category) => ({
    category,
    label: CATEGORY_LABELS[category] ?? category,
    items: grouped.get(category) ?? [],
  }))
})

/**
 * 加载当前用户的完整装备清单和服务端汇总。
 */
async function loadChecklist() {
  loading.value = true
  try {
    checklist.value = await fetchGearChecklist()
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : '装备清单加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(loadChecklist)

/**
 * 更新单件装备准备状态，并使用服务端返回的完整清单替换本地状态。
 *
 * 同一装备请求未完成时忽略重复点击；请求完成后无论成功失败都解除该装备的加载锁。
 *
 * @param item 目标装备
 * @param value Element Plus 复选框值
 */
async function togglePrepared(item: GearItem, value: string | number | boolean) {
  if (updatingIds.value.includes(item.gearItemId)) {
    return
  }
  const prepared = Boolean(value)
  updatingIds.value = [...updatingIds.value, item.gearItemId]
  try {
    checklist.value = await updateGearPrepared(item.gearItemId, prepared)
    ElMessage.success(prepared ? `已准备：${item.name}` : `已取消：${item.name}`)
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : '保存失败，请稍后再试')
  } finally {
    updatingIds.value = updatingIds.value.filter((id) => id !== item.gearItemId)
  }
}
</script>

<template>
  <main class="preparation-page">
    <section class="prep-card" v-loading="loading">
      <header class="prep-head">
        <div>
          <p class="eyebrow">Preparation</p>
          <h1>行前准备 · 海子沟</h1>
          <p class="subtitle">
            按清单逐项确认装备。必需装备齐全后，才算完成出发前的准备。
          </p>
        </div>
        <el-tag :type="summary?.ready ? 'success' : 'warning'" round>
          {{ summary?.ready ? '可以出发' : '尚有缺失' }}
        </el-tag>
      </header>

      <template v-if="summary">
        <section class="overview">
          <div class="progress">
            <div class="progress-head">
              <span>准备完成度</span>
              <strong>{{ summary.prepared }} / {{ summary.total }}</strong>
            </div>
            <el-progress :percentage="progressPercent" :stroke-width="10" :show-text="false" />
            <p class="progress-note">
              必需装备 {{ summary.requiredPrepared }} / {{ summary.requiredTotal }}
            </p>
          </div>

          <el-alert
            v-if="summary.ready"
            type="success"
            :closable="false"
            title="必需装备已齐全"
            description="可以前往冒险入口开始海子沟旅程；旅途中随时可以暂停或安全结束。"
            show-icon
          />
          <el-alert
            v-else
            type="warning"
            :closable="false"
            :title="`还差 ${missingItems.length} 件必需装备`"
            :description="`待准备：${missingItems.map((item) => item.name).join('、')}`"
            show-icon
          />
        </section>

        <section class="depart">
          <el-button
            type="primary"
            size="large"
            :disabled="!summary.ready"
            @click="router.push('/adventure')"
          >
            前往冒险入口
          </el-button>
          <p v-if="!summary.ready" class="depart-note">备齐必需装备后即可开启旅程。</p>
          <p v-else class="depart-note">装备已备齐，按自己的节奏出发吧。</p>
        </section>

        <section v-for="group in groups" :key="group.category" class="gear-group">
          <h2>{{ group.label }}</h2>
          <ul class="gear-list">
            <li
              v-for="item in group.items"
              :key="item.gearItemId"
              class="gear-row"
              :class="{ prepared: item.prepared }"
            >
              <el-checkbox
                :model-value="item.prepared"
                :disabled="updatingIds.includes(item.gearItemId)"
                @change="togglePrepared(item, $event)"
              />
              <div class="gear-info">
                <div class="gear-title">
                  <span>{{ item.name }}</span>
                  <el-tag v-if="item.required" size="small" type="danger" effect="plain" round>
                    必需
                  </el-tag>
                  <el-tag v-else size="small" type="info" effect="plain" round>可选</el-tag>
                </div>
                <p v-if="item.description" class="gear-desc">{{ item.description }}</p>
              </div>
            </li>
          </ul>
        </section>
      </template>

      <p class="safety-note">
        本清单为虚拟体验设定，不构成真实户外装备建议。真实出行请以景区公告、专业向导与现场判断为准。
      </p>
    </section>
  </main>
</template>

<style scoped>
.preparation-page {
  flex: 1;
  width: min(880px, 100%);
  margin: 0 auto;
  padding: clamp(2rem, 6vw, 4rem) clamp(1.25rem, 4vw, 3rem);
}

.prep-card {
  background: #fffdf7;
  border: 1px solid rgba(18, 51, 42, 0.08);
  border-radius: 1.25rem;
  padding: clamp(1.75rem, 4vw, 2.75rem);
  box-shadow: 0 24px 60px rgba(18, 51, 42, 0.12);
}

.prep-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 1rem;
  margin-bottom: 1.75rem;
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
  max-width: 38rem;
  margin-bottom: 0;
  color: #5a6b62;
}

.overview {
  display: grid;
  gap: 1.25rem;
  margin-bottom: 2rem;
}

.progress {
  padding: 1.1rem 1.25rem;
  border-radius: 1rem;
  background: rgba(18, 51, 42, 0.05);
}

.progress-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 0.6rem;
  color: var(--tm-forest-deep);
}

.progress-head strong {
  font-size: 1.05rem;
}

.progress-note {
  margin: 0.6rem 0 0;
  font-size: 0.85rem;
  color: #5a6b62;
}

.gear-group {
  margin-bottom: 1.75rem;
}

.depart {
  display: flex;
  align-items: center;
  gap: 1rem;
  flex-wrap: wrap;
  margin-bottom: 2rem;
  padding: 1rem 1.25rem;
  border-radius: 1rem;
  background: rgba(18, 51, 42, 0.05);
}

.depart-note {
  margin: 0;
  font-size: 0.85rem;
  color: #5a6b62;
}

.gear-group h2 {
  margin-bottom: 0.75rem;
  font-size: 1rem;
  letter-spacing: 0.08em;
  color: var(--tm-forest);
}

.gear-list {
  margin: 0;
  padding: 0;
  list-style: none;
  border-top: 1px solid rgba(18, 51, 42, 0.08);
}

.gear-row {
  display: flex;
  align-items: flex-start;
  gap: 0.85rem;
  padding: 0.85rem 0.25rem;
  border-bottom: 1px solid rgba(18, 51, 42, 0.08);
  transition: opacity 0.2s ease;
}

.gear-row.prepared .gear-title > span:first-child {
  color: #8a9a91;
  text-decoration: line-through;
}

.gear-info {
  flex: 1;
  min-width: 0;
}

.gear-title {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 0.5rem;
  font-weight: 600;
  color: var(--tm-forest-deep);
}

.gear-desc {
  margin: 0.25rem 0 0;
  font-size: 0.85rem;
  color: #7a8a81;
}

.safety-note {
  margin: 1.5rem 0 0;
  padding-top: 1.25rem;
  border-top: 1px dashed rgba(18, 51, 42, 0.15);
  font-size: 0.78rem;
  line-height: 1.6;
  color: #8a9a91;
}
</style>
