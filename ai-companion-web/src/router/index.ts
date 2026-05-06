import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'Login',
      component: () => import('../pages/Login.vue'),
      meta: { guest: true },
    },
    {
      path: '/register',
      name: 'Register',
      component: () => import('../pages/Register.vue'),
      meta: { guest: true },
    },
    {
      path: '/',
      component: () => import('../layouts/DefaultLayout.vue'),
      children: [
        {
          path: '',
          redirect: '/chat',
        },
        {
          path: 'chat',
          name: 'Chat',
          component: () => import('../pages/Chat.vue'),
        },
        {
          path: 'pets',
          name: 'PetList',
          component: () => import('../pages/PetList.vue'),
        },
        {
          path: 'pets/create',
          name: 'PetCreate',
          component: () => import('../pages/PetCreate.vue'),
        },
        {
          path: 'memory',
          name: 'Memory',
          component: () => import('../pages/Memory.vue'),
        },
        {
          path: 'profile',
          name: 'Profile',
          component: () => import('../pages/Profile.vue'),
        },
        {
          path: 'knowledge',
          name: 'Knowledge',
          component: () => import('../pages/Knowledge.vue'),
        },
      ],
    },
  ],
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()

  if (auth.initializing) {
    await auth.restoreSession()
  }

  if (to.meta.guest && auth.isLoggedIn) {
    return { name: 'Chat' }
  }

  if (!to.meta.guest && !auth.isLoggedIn) {
    return { name: 'Login' }
  }
})

export default router
