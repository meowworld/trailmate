import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import {
  fetchMe,
  login as apiLogin,
  logout as apiLogout,
  register as apiRegister,
  type UserInfo,
} from '@/api/auth'
import { TOKEN_KEY } from '@/api/http'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem(TOKEN_KEY) ?? '')
  const user = ref<UserInfo | null>(null)
  const initialized = ref(false)

  const isLoggedIn = computed(() => Boolean(token.value))

  function setSession(nextToken: string, nextUser: UserInfo) {
    token.value = nextToken
    user.value = nextUser
    localStorage.setItem(TOKEN_KEY, nextToken)
  }

  function clearSession() {
    token.value = ''
    user.value = null
    localStorage.removeItem(TOKEN_KEY)
  }

  async function login(username: string, password: string) {
    const result = await apiLogin({ username, password })
    setSession(result.token, result.user)
  }

  async function register(username: string, password: string, nickname?: string) {
    const result = await apiRegister({ username, password, nickname })
    setSession(result.token, result.user)
  }

  /** 刷新后恢复用户信息；令牌失效时清理本地会话 */
  async function ensureUser() {
    if (initialized.value || !token.value) {
      return
    }
    try {
      user.value = await fetchMe()
    } catch {
      clearSession()
    } finally {
      initialized.value = true
    }
  }

  async function logout() {
    try {
      if (token.value) {
        await apiLogout()
      }
    } catch {
      // 令牌可能已过期，登出失败不阻塞本地清理
    } finally {
      clearSession()
    }
  }

  return { token, user, initialized, isLoggedIn, login, register, ensureUser, logout, clearSession }
})
