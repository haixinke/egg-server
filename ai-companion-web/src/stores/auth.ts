import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { User } from '../types'
import { getCurrentUser } from '../api/user'
import { logout as logoutApi } from '../api/auth'

const TOKEN_KEY = 'auth_token'

export const useAuthStore = defineStore('auth', () => {
  const user = ref<User | null>(null)
  const token = ref<string | null>(localStorage.getItem(TOKEN_KEY))
  const initializing = ref(true)

  const isLoggedIn = computed(() => user.value !== null)

  function setUser(newUser: User) {
    user.value = newUser
  }

  function setToken(newToken: string) {
    token.value = newToken
    localStorage.setItem(TOKEN_KEY, newToken)
  }

  function clearToken() {
    token.value = null
    localStorage.removeItem(TOKEN_KEY)
  }

  async function restoreSession(): Promise<boolean> {
    if (!token.value) {
      user.value = null
      initializing.value = false
      return false
    }
    try {
      const res = await getCurrentUser()
      user.value = res.data
      return true
    } catch {
      user.value = null
      clearToken()
      return false
    } finally {
      initializing.value = false
    }
  }

  async function logout() {
    try {
      await logoutApi()
    } catch {
      // Proceed with local cleanup even if server call fails
    }
    user.value = null
    clearToken()
  }

  return { user, token, isLoggedIn, initializing, setUser, setToken, clearToken, restoreSession, logout }
})
