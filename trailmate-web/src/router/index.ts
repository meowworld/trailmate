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
