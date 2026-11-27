<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import {
  createProfile,
  fetchProfile,
  updateProfile,
  type HikerProfile,
} from '@/api/hiker'

const EXPERIENCE_OPTIONS = [
  { value: 'BEGINNER', label: '初出茅庐', hint: '第一次走进高原山野' },
  { value: 'INTERMEDIATE', label: '略有经验', hint: '完成过几次一日徒步' },
  { value: 'ADVANCED', label: '经验丰富', hint: '多次多日线路经历' },
  { value: 'EXPERT', label: '资深探险者', hint: '熟悉高海拔与复杂地形' },
]

const FITNESS_OPTIONS = [
  { value: 'LOW', label: '轻松', hint: '日常轻度活动' },
  { value: 'MEDIUM', label: '适中', hint: '每周规律运动' },
  { value: 'HIGH', label: '充沛', hint: '长期耐力训练' },
]

const STYLE_OPTIONS = [
  { value: 'RELAXED', label: '悠然观光', hint: '看风景、慢慢走' },
  { value: 'BALANCED', label: '平衡探索', hint: '风景与挑战兼顾' },
  { value: 'CHALLENGING', label: '挑战优先', hint: '愿意为难度付出' },
]

const formRef = ref<FormInstance>()
const router = useRouter()
const profile = ref<HikerProfile | null>(null)
const loading = ref(false)
const saving = ref(false)

const form = reactive({
  experienceLevel: '',
  fitnessLevel: '',
  adventureStyle: '',
  personality: '',
})

const rules: FormRules = {
  experienceLevel: [{ required: true, message: '请选择户外经验', trigger: 'change' }],
  fitnessLevel: [{ required: true, message: '请选择体能自评', trigger: 'change' }],
  adventureStyle: [{ required: true, message: '请选择冒险风格', trigger: 'change' }],
  personality: [{ max: 50, message: '性格标签不能超过 50 个字符', trigger: 'blur' }],
}

const editing = computed(() => Boolean(profile.value))
const completionText = computed(() => (profile.value?.profileCompleted ? '档案已完成' : '待完善'))

/**
 * 将服务端档案同步到页面状态和编辑表单。
 *
 * @param next 服务端返回的档案
 */
function applyProfile(next: HikerProfile) {
  profile.value = next
  form.experienceLevel = next.experienceLevel
  form.fitnessLevel = next.fitnessLevel
  form.adventureStyle = next.adventureStyle
  form.personality = next.personality ?? ''
}

/**
 * 加载当前用户档案；首次使用时保持空表单进入创建模式。
 */
async function loadProfile() {
  loading.value = true
  try {
    const existing = await fetchProfile()
    if (existing) {
      applyProfile(existing)
    }
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : '档案加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(loadProfile)

/**
 * 校验表单并根据是否已有档案选择创建或更新。
 *
 * 服务端返回的保存结果会重新写回表单，前端不自行推导档案状态。
 */
async function submit() {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  const wasEditing = editing.value
  saving.value = true
  try {
    const payload = {
      experienceLevel: form.experienceLevel,
      fitnessLevel: form.fitnessLevel,
      adventureStyle: form.adventureStyle,
      personality: form.personality.trim() || undefined,
    }
    const saved = wasEditing ? await updateProfile(payload) : await createProfile(payload)
    applyProfile(saved)
    ElMessage.success(wasEditing ? '徒步者档案已更新' : '徒步者档案已创建')
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : '保存失败，请稍后再试')
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <main class="profile-page">
    <section class="profile-card" v-loading="loading">
      <header class="profile-head">
        <div>
          <p class="eyebrow">Hiker Profile</p>
          <h1>徒步者档案</h1>
          <p class="subtitle">
            告诉山野你是谁。档案会影响后续旅程的初始状态与叙事建议，但游戏内数据不代表真实户外能力。
          </p>
        </div>
        <el-tag :type="profile?.profileCompleted ? 'success' : 'info'" round>
          {{ completionText }}
        </el-tag>
      </header>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        class="profile-form"
        @submit.prevent="submit"
      >
        <el-form-item label="户外经验" prop="experienceLevel">
          <el-select v-model="form.experienceLevel" placeholder="选择最接近你的经验" size="large">
            <el-option
              v-for="option in EXPERIENCE_OPTIONS"
              :key="option.value"
              :value="option.value"
              :label="option.label"
            >
              <span class="option-label">{{ option.label }}</span>
              <span class="option-hint">{{ option.hint }}</span>
            </el-option>
          </el-select>
        </el-form-item>

        <el-form-item label="体能自评" prop="fitnessLevel">
          <el-select v-model="form.fitnessLevel" placeholder="选择日常体能状态" size="large">
            <el-option
              v-for="option in FITNESS_OPTIONS"
              :key="option.value"
              :value="option.value"
              :label="option.label"
            >
              <span class="option-label">{{ option.label }}</span>
              <span class="option-hint">{{ option.hint }}</span>
            </el-option>
          </el-select>
        </el-form-item>

        <el-form-item label="冒险风格" prop="adventureStyle">
          <el-select v-model="form.adventureStyle" placeholder="选择你期待的旅程节奏" size="large">
            <el-option
              v-for="option in STYLE_OPTIONS"
              :key="option.value"
              :value="option.value"
              :label="option.label"
            >
              <span class="option-label">{{ option.label }}</span>
              <span class="option-hint">{{ option.hint }}</span>
            </el-option>
          </el-select>
        </el-form-item>

        <el-form-item label="性格标签（可选）" prop="personality">
          <el-input
            v-model="form.personality"
            placeholder="例如：安静观察、热爱分享、谨慎稳健"
            maxlength="50"
            show-word-limit
            size="large"
          />
        </el-form-item>

        <div class="actions">
          <el-button type="primary" size="large" native-type="submit" :loading="saving">
            {{ editing ? '保存档案' : '创建档案' }}
          </el-button>
          <el-button
            v-if="profile?.profileCompleted"
            size="large"
            plain
            @click="router.push('/preparation')"
          >
            前往行前准备
          </el-button>
          <span v-if="profile?.updateTime" class="updated">
            最近更新：{{ new Date(profile.updateTime).toLocaleString() }}
          </span>
        </div>
      </el-form>
    </section>
  </main>
</template>

<style scoped>
.profile-page {
  flex: 1;
  width: min(880px, 100%);
  margin: 0 auto;
  padding: clamp(2rem, 6vw, 4rem) clamp(1.25rem, 4vw, 3rem);
}

.profile-card {
  background: #fffdf7;
  border: 1px solid rgba(18, 51, 42, 0.08);
  border-radius: 1.25rem;
  padding: clamp(1.75rem, 4vw, 2.75rem);
  box-shadow: 0 24px 60px rgba(18, 51, 42, 0.12);
}

.profile-head {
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

.profile-form {
  max-width: 38rem;
}

.profile-form :deep(.el-select) {
  width: 100%;
}

.option-label {
  margin-right: 0.75rem;
  font-weight: 600;
}

.option-hint {
  font-size: 0.8rem;
  color: #8a9a91;
}

.actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 1rem;
  margin-top: 0.5rem;
}

.updated {
  font-size: 0.8rem;
  color: #8a9a91;
}
</style>
