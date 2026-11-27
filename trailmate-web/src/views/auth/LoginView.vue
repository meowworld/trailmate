<script setup lang="ts">
import { reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({
  username: '',
  password: '',
})

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

/**
 * 解析登录后的回跳地址。
 *
 * 只接受以单个 `/` 开头的站内路径，拒绝协议地址和 `//` 开头的外部地址，
 * 防止登录参数被利用为开放重定向。
 *
 * @returns 安全的站内路径；无有效参数时返回档案页
 */
function resolveRedirect(): string {
  const target = route.query.redirect
  return typeof target === 'string' && target.startsWith('/') && !target.startsWith('//')
    ? target
    : '/profile'
}

/**
 * 校验表单、登录并跳转到安全的站内回跳地址。
 */
async function submit() {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  loading.value = true
  try {
    await auth.login(form.username.trim(), form.password)
    ElMessage.success('登录成功，欢迎回到山野')
    await router.push(resolveRedirect())
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : '登录失败，请稍后再试')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <main class="auth-page">
    <section class="auth-card">
      <p class="eyebrow">Hiker Sign In</p>
      <h1>回到山野</h1>
      <p class="subtitle">登录后继续你的徒步者旅程。</p>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        @submit.prevent="submit"
      >
        <el-form-item label="用户名" prop="username">
          <el-input
            v-model="form.username"
            placeholder="请输入用户名"
            autocomplete="username"
            size="large"
          />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            autocomplete="current-password"
            show-password
            size="large"
            @keyup.enter="submit"
          />
        </el-form-item>
        <el-button
          class="submit"
          type="primary"
          size="large"
          native-type="submit"
          :loading="loading"
        >
          进入山野
        </el-button>
      </el-form>

      <p class="switch">
        还没有徒步者账户？
        <RouterLink to="/register">立即注册</RouterLink>
      </p>
    </section>
  </main>
</template>

<style scoped>
.auth-page {
  flex: 1;
  display: grid;
  place-items: center;
  padding: clamp(2rem, 6vw, 4rem) clamp(1.25rem, 4vw, 3rem);
}

.auth-card {
  width: min(420px, 100%);
  background: #fffdf7;
  border: 1px solid rgba(18, 51, 42, 0.08);
  border-radius: 1.25rem;
  padding: clamp(1.75rem, 4vw, 2.5rem);
  box-shadow: 0 24px 60px rgba(18, 51, 42, 0.12);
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
  font-size: 1.9rem;
  color: var(--tm-forest-deep);
}

.subtitle {
  margin-bottom: 1.75rem;
  color: #5a6b62;
}

.submit {
  width: 100%;
  margin-top: 0.25rem;
}

.switch {
  margin: 1.5rem 0 0;
  text-align: center;
  font-size: 0.9rem;
  color: #5a6b62;
}

.switch a {
  color: var(--tm-forest);
  font-weight: 600;
  text-decoration: none;
}

.switch a:hover {
  text-decoration: underline;
}
</style>
