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

  /**
   * 将服务端签发的令牌和用户信息同步到 Store 与 localStorage。
   *
   * @param nextToken 新访问令牌
   * @param nextUser 当前用户
   */
  function setSession(nextToken: string, nextUser: UserInfo) {
    token.value = nextToken
    user.value = nextUser
    localStorage.setItem(TOKEN_KEY, nextToken)
  }

  /**
   * 清除内存和 localStorage 中的登录态。
   */
  function clearSession() {
    token.value = ''
    user.value = null
    localStorage.removeItem(TOKEN_KEY)
  }

  /**
   * 调用登录 API 并保存新会话。
   *
   * @param username 登录名
   * @param password 明文密码，仅发送给服务端
   */
  async function login(username: string, password: string) {
    const result = await apiLogin({ username, password })
    setSession(result.token, result.user)
  }

  /**
   * 注册账号并保存服务端返回的自动登录会话。
   *
   * @param username 登录名
   * @param password 明文密码
   * @param nickname 可选昵称
   */
  async function register(username: string, password: string, nickname?: string) {
    const result = await apiRegister({ username, password, nickname })
    setSession(result.token, result.user)
  }

  /**
   * 刷新后使用本地令牌恢复用户信息；令牌失效时清理本地会话。
   */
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

  /**
   * 注销服务端会话并始终清理本地登录态。
   *
   * 服务端注销失败通常意味着令牌已过期，因此本地仍需完成退出。
   */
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
