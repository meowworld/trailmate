import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import { useAuthStore } from '@/stores/auth'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomeView,
    },
    {
      path: '/about',
      name: 'about',
      component: () => import('../views/AboutView.vue'),
    },
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/auth/LoginView.vue'),
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('../views/auth/RegisterView.vue'),
    },
    {
      path: '/profile',
      name: 'profile',
      component: () => import('../views/hiker/ProfileView.vue'),
      meta: { requiresAuth: true },
    },
    {
      path: '/preparation',
      name: 'preparation',
      component: () => import('../views/preparation/PreparationView.vue'),
      meta: { requiresAuth: true },
    },
    {
      path: '/adventure/:instanceId?',
      name: 'adventure',
      component: () => import('../views/adventure/AdventureView.vue'),
      meta: { requiresAuth: true },
    },
    {
      path: '/journey/:instanceId/summary',
      name: 'journey-summary',
      component: () => import('../views/journey/JourneySummaryView.vue'),
      meta: { requiresAuth: true },
    },
  ],
})

/**
 * 在页面导航前执行登录态守卫。
 *
 * 受保护路由在未登录时跳转登录页并保留回跳地址；已登录用户不能再次进入登录/注册页。
 *
 * @param to 即将进入的路由
 * @returns 需要进行重定向时返回目标路由，否则允许导航
 */
router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.meta.requiresAuth && !auth.token) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if ((to.name === 'login' || to.name === 'register') && auth.token) {
    return { name: 'profile' }
  }
})

export default router
