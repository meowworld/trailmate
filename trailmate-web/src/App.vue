<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { RouterLink, RouterView, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()

const displayName = computed(() => auth.user?.nickname || auth.user?.username || '徒步者')

onMounted(() => {
  auth.ensureUser()
})

/**
 * 处理账户下拉菜单命令。
 *
 * 退出登录后若当前页面需要认证，则回到公开首页，避免停留在失效的受保护路由。
 *
 * @param command 下拉菜单命令名
 */
async function handleCommand(command: string) {
  if (command === 'profile') {
    await router.push('/profile')
    return
  }
  if (command === 'preparation') {
    await router.push('/preparation')
    return
  }
  if (command === 'adventure') {
    await router.push('/adventure')
    return
  }
  if (command === 'logout') {
    await auth.logout()
    ElMessage.success('已退出登录')
    if (router.currentRoute.value.meta.requiresAuth) {
      await router.push('/')
    }
  }
}
</script>

<template>
  <div class="app-shell">
    <header class="app-header">
      <RouterLink class="brand" to="/">
        <span class="brand-mark">TM</span>
        <span class="brand-name">山野同行 TrailMate</span>
      </RouterLink>
      <div class="header-right">
        <nav class="app-nav">
          <RouterLink to="/">首页</RouterLink>
          <RouterLink to="/about">关于</RouterLink>
          <RouterLink v-if="auth.isLoggedIn" to="/profile">档案</RouterLink>
          <RouterLink v-if="auth.isLoggedIn" to="/preparation">准备</RouterLink>
          <RouterLink v-if="auth.isLoggedIn" to="/adventure">冒险</RouterLink>
        </nav>
        <div class="account">
          <el-dropdown v-if="auth.isLoggedIn" trigger="click" @command="handleCommand">
            <button class="account-trigger" type="button">
              <span class="account-dot"></span>
              {{ displayName }}
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">徒步者档案</el-dropdown-item>
                <el-dropdown-item command="preparation">行前准备</el-dropdown-item>
                <el-dropdown-item command="adventure">山野冒险</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <template v-else>
            <RouterLink class="account-link" to="/login">登录</RouterLink>
            <RouterLink class="account-link primary" to="/register">注册</RouterLink>
          </template>
        </div>
      </div>
    </header>

    <RouterView />

    <footer class="app-footer">
      TrailMate · 虚拟徒步冒险体验 · 不构成真实户外安全建议
    </footer>
  </div>
</template>

<style scoped>
.app-shell {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.app-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: 1rem clamp(1.25rem, 4vw, 3rem);
  background: var(--tm-forest-deep);
  color: var(--tm-cream);
}

.brand {
  display: inline-flex;
  align-items: center;
  gap: 0.6rem;
  text-decoration: none;
  color: inherit;
}

.brand-mark {
  display: grid;
  place-items: center;
  width: 2rem;
  height: 2rem;
  border-radius: 0.5rem;
  background: var(--tm-cream);
  color: var(--tm-forest-deep);
  font-weight: 700;
  font-size: 0.8rem;
  letter-spacing: 0.05em;
}

.brand-name {
  font-weight: 600;
  letter-spacing: 0.04em;
}

.app-nav {
  display: flex;
  gap: 1.25rem;
  font-size: 0.95rem;
}

.app-nav a {
  color: var(--tm-cream);
  text-decoration: none;
  opacity: 0.75;
  transition: opacity 0.2s ease;
}

.app-nav a:hover,
.app-nav a.router-link-exact-active {
  opacity: 1;
}

.header-right {
  display: flex;
  align-items: center;
  gap: clamp(1rem, 3vw, 2rem);
}

.account {
  display: flex;
  align-items: center;
  gap: 0.6rem;
}

.account-trigger {
  display: inline-flex;
  align-items: center;
  gap: 0.5rem;
  padding: 0.45rem 0.9rem;
  border: 1px solid rgba(245, 241, 230, 0.35);
  border-radius: 999px;
  background: transparent;
  color: var(--tm-cream);
  font: inherit;
  font-size: 0.9rem;
  cursor: pointer;
  transition: border-color 0.2s ease;
}

.account-trigger:hover {
  border-color: var(--tm-cream);
}

.account-dot {
  width: 0.45rem;
  height: 0.45rem;
  border-radius: 50%;
  background: #8fd6a9;
}

.account-link {
  padding: 0.45rem 0.9rem;
  border-radius: 999px;
  color: var(--tm-cream);
  font-size: 0.9rem;
  text-decoration: none;
  opacity: 0.85;
  transition:
    opacity 0.2s ease,
    background 0.2s ease;
}

.account-link:hover {
  opacity: 1;
}

.account-link.primary {
  background: var(--tm-cream);
  color: var(--tm-forest-deep);
  font-weight: 600;
  opacity: 1;
}

.account-link.primary:hover {
  background: #fffdf7;
}

.app-footer {
  margin-top: auto;
  padding: 1.25rem;
  text-align: center;
  font-size: 0.8rem;
  color: var(--tm-forest);
  opacity: 0.7;
}
</style>
