<script setup lang="ts">
import { reactive, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()

const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({
  username: '',
  nickname: '',
  password: '',
  confirmPassword: '',
})

/**
 * Element Plus 自定义校验器：确认两次输入的密码一致。
 *
 * @param _rule 未使用的校验规则
 * @param value 当前确认密码
 * @param callback 校验结果回调
 */
function validateConfirm(_rule: unknown, value: string, callback: (error?: Error) => void) {
  if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
    return
  }
  callback()
}

const rules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 50, message: '用户名长度需为 3-50 个字符', trigger: 'blur' },
    {
      pattern: /^[a-zA-Z0-9_]+$/,
      message: '用户名只能包含字母、数字和下划线',
      trigger: 'blur',
    },
  ],
  nickname: [{ max: 50, message: '昵称不能超过 50 个字符', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 8, max: 64, message: '密码长度需为 8-64 个字符', trigger: 'blur' },
    {
      pattern: /^(?=.*[A-Za-z])(?=.*\d).+$/,
      message: '密码需同时包含字母和数字',
      trigger: 'blur',
    },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: validateConfirm, trigger: 'blur' },
  ],
}

/**
 * 校验注册表单，创建账号并进入徒步者档案页。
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
    const nickname = form.nickname.trim()
    await auth.register(form.username.trim(), form.password, nickname || undefined)
    ElMessage.success('注册成功，已为你登录')
    await router.push('/profile')
  } catch (err) {
    ElMessage.error(err instanceof Error ? err.message : '注册失败，请稍后再试')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <main class="auth-page">
    <section class="auth-card">
      <p class="eyebrow">New Hiker</p>
      <h1>成为徒步者</h1>
      <p class="subtitle">创建账户，开启四姑娘山海子沟的冒险。</p>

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
            placeholder="3-50 位字母、数字或下划线"
            autocomplete="username"
            size="large"
          />
        </el-form-item>
        <el-form-item label="昵称（可选）" prop="nickname">
          <el-input
            v-model="form.nickname"
            placeholder="山野中想被如何称呼"
            maxlength="50"
            size="large"
          />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="至少 8 位，需包含字母和数字"
            autocomplete="new-password"
            show-password
            size="large"
          />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="form.confirmPassword"
            type="password"
            placeholder="请再次输入密码"
            autocomplete="new-password"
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
          创建账户并登录
        </el-button>
      </el-form>

      <p class="switch">
        已有徒步者账户？
        <RouterLink to="/login">直接登录</RouterLink>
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
  width: min(440px, 100%);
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
