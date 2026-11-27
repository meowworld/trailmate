<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { fetchHealth, type HealthStatus } from '@/api/system'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()

const health = ref<HealthStatus | null>(null)
const loading = ref(false)
const error = ref('')

/**
 * 刷新后端与数据库健康状态。
 *
 * 该操作只更新页面展示，不参与登录或冒险流程。
 */
async function loadHealth() {
  loading.value = true
  error.value = ''
  try {
    health.value = await fetchHealth()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '无法连接后端服务'
  } finally {
    loading.value = false
  }
}

onMounted(loadHealth)
</script>

<template>
  <main class="home">
    <section class="hero">
      <p class="eyebrow">四姑娘山 · 海子沟</p>
      <h1>山野同行 <span>TrailMate</span></h1>
      <p class="tagline">一段有叙事、有规则、有成长的山野冒险。</p>
      <p class="description">
        以徒步者的身份进入四姑娘山海子沟：检查装备、规划体力、探索地点、结识
        NPC，在每一次选择中走向属于自己的旅程结局。
      </p>
      <div class="hero-actions">
        <template v-if="auth.isLoggedIn">
          <el-button type="primary" size="large" @click="router.push('/adventure')">
            开始旅程 · 海子沟
          </el-button>
          <el-button size="large" plain @click="router.push('/profile')">
            徒步档案
          </el-button>
          <el-button size="large" plain @click="router.push('/preparation')">
            行前装备清单
          </el-button>
        </template>
        <template v-else>
          <el-button type="primary" size="large" @click="router.push('/register')">
            创建徒步者账户
          </el-button>
          <el-button size="large" plain @click="router.push('/login')">
            已有账户登录
          </el-button>
        </template>
        <el-button size="large" plain :loading="loading" @click="loadHealth">
          刷新服务状态
        </el-button>
      </div>
    </section>

    <section class="status-card">
      <h2>系统状态</h2>
      <p v-if="error" class="status-error">{{ error }}</p>
      <template v-else-if="health">
        <div class="status-row">
          <span>后端服务</span>
          <el-tag :type="health.status === 'UP' ? 'success' : 'danger'">
            {{ health.status }}
          </el-tag>
        </div>
        <div class="status-row">
          <span>MySQL 数据库</span>
          <el-tag :type="health.database === 'UP' ? 'success' : 'danger'">
            {{ health.database }}
          </el-tag>
        </div>
        <div class="status-row">
          <span>检查时间</span>
          <span class="status-value">{{ new Date(health.serverTime).toLocaleString() }}</span>
        </div>
      </template>
      <p v-else class="status-muted">正在检查服务状态…</p>
      <p class="status-note">
        TrailMate 是虚拟游戏化体验，页面与游戏内数据不代表真实户外状态。
      </p>
    </section>
  </main>
</template>

<style scoped>
.home {
  width: min(1080px, 100%);
  margin: 0 auto;
  padding: clamp(2rem, 6vw, 4.5rem) clamp(1.25rem, 4vw, 3rem);
  display: grid;
  grid-template-columns: minmax(0, 3fr) minmax(0, 2fr);
  gap: clamp(2rem, 5vw, 4rem);
  align-items: center;
}

.eyebrow {
  margin-bottom: 0.75rem;
  font-size: 0.85rem;
  letter-spacing: 0.35em;
  text-transform: uppercase;
  color: var(--tm-forest);
}

.hero h1 {
  margin-bottom: 0.75rem;
  font-size: clamp(2.4rem, 5.5vw, 3.6rem);
  line-height: 1.1;
  color: var(--tm-forest-deep);
}

.hero h1 span {
  color: var(--tm-forest);
}

.tagline {
  margin-bottom: 1rem;
  font-size: 1.15rem;
  font-weight: 600;
  color: var(--tm-forest-deep);
}

.description {
  margin-bottom: 2rem;
  max-width: 34rem;
  color: #43574d;
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem;
}

.status-card {
  background: var(--tm-forest-deep);
  color: var(--tm-cream);
  border-radius: 1.25rem;
  padding: clamp(1.5rem, 3vw, 2rem);
  box-shadow: 0 24px 60px rgba(18, 51, 42, 0.28);
}

.status-card h2 {
  margin-bottom: 1.25rem;
  font-size: 1.05rem;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  opacity: 0.85;
}

.status-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: 0.65rem 0;
  border-bottom: 1px solid rgba(245, 241, 230, 0.14);
  font-size: 0.95rem;
}

.status-row:last-of-type {
  border-bottom: none;
}

.status-value {
  opacity: 0.8;
  font-size: 0.85rem;
}

.status-error {
  color: #ffb4a2;
}

.status-muted {
  opacity: 0.7;
}

.status-note {
  margin: 1.25rem 0 0;
  font-size: 0.78rem;
  line-height: 1.6;
  opacity: 0.65;
}

@media (max-width: 900px) {
  .home {
    grid-template-columns: 1fr;
    align-items: start;
  }
}
</style>
