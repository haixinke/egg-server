<template>
  <AuthLayout>
    <form class="space-y-6" @submit.prevent="handleLogin">
      <div>
        <label class="block text-sm text-text-white-secondary mb-2">用户名</label>
        <input
          v-model="username"
          type="text"
          class="w-full px-0 py-3 bg-transparent border-0 border-b border-white/20 text-text-white text-[17px] focus:outline-none focus:border-bright-blue placeholder:text-white/40 transition-colors"
          placeholder="请输入用户名"
        />
      </div>
      <div>
        <label class="block text-sm text-text-white-secondary mb-2">密码</label>
        <input
          v-model="password"
          type="password"
          class="w-full px-0 py-3 bg-transparent border-0 border-b border-white/20 text-text-white text-[17px] focus:outline-none focus:border-bright-blue placeholder:text-white/40 transition-colors"
          placeholder="请输入密码"
        />
      </div>
      <p v-if="errorMsg" class="text-danger text-sm">{{ errorMsg }}</p>
      <button
        type="submit"
        :disabled="loading || !username || !password"
        class="w-full py-3 bg-apple-blue text-white rounded-lg text-[17px] font-normal hover:brightness-110 transition-all disabled:opacity-40 disabled:cursor-not-allowed"
      >
        {{ loading ? '登录中...' : '登录' }}
      </button>
      <p class="text-center text-sm text-text-white-tertiary">
        还没有账号？
        <router-link to="/register" class="text-bright-blue hover:underline">立即注册</router-link>
      </p>
    </form>
  </AuthLayout>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { login } from '../api/auth'
import AuthLayout from '../layouts/AuthLayout.vue'

const router = useRouter()
const auth = useAuthStore()

const username = ref('')
const password = ref('')
const loading = ref(false)
const errorMsg = ref('')

async function handleLogin() {
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await login(username.value, password.value)
    auth.setToken(res.data.accessToken)
    await auth.restoreSession()
    router.push('/chat')
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '登录失败'
  } finally {
    loading.value = false
  }
}
</script>
