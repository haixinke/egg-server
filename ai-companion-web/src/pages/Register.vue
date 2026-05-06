<template>
  <AuthLayout>
    <form class="space-y-5" @submit.prevent="handleRegister">
      <div>
        <label class="block text-sm text-text-white-secondary mb-2">用户名</label>
        <input
          v-model="username"
          type="text"
          class="w-full px-0 py-3 bg-transparent border-0 border-b border-white/20 text-text-white text-[17px] focus:outline-none focus:border-bright-blue placeholder:text-white/40 transition-colors"
          placeholder="3-20个字符"
          @input="validate"
        />
        <p v-if="usernameError" class="text-danger text-xs mt-1">{{ usernameError }}</p>
      </div>
      <div>
        <label class="block text-sm text-text-white-secondary mb-2">密码</label>
        <input
          v-model="password"
          type="password"
          class="w-full px-0 py-3 bg-transparent border-0 border-b border-white/20 text-text-white text-[17px] focus:outline-none focus:border-bright-blue placeholder:text-white/40 transition-colors"
          placeholder="8-32个字符"
          @input="validate"
        />
        <p v-if="passwordError" class="text-danger text-xs mt-1">{{ passwordError }}</p>
      </div>
      <div>
        <label class="block text-sm text-text-white-secondary mb-2">确认密码</label>
        <input
          v-model="confirmPassword"
          type="password"
          class="w-full px-0 py-3 bg-transparent border-0 border-b border-white/20 text-text-white text-[17px] focus:outline-none focus:border-bright-blue placeholder:text-white/40 transition-colors"
          placeholder="请再次输入密码"
          @input="validate"
        />
        <p v-if="confirmError" class="text-danger text-xs mt-1">{{ confirmError }}</p>
      </div>
      <p v-if="errorMsg" class="text-danger text-sm">{{ errorMsg }}</p>
      <button
        type="submit"
        :disabled="loading || !isValid"
        class="w-full py-3 bg-apple-blue text-white rounded-lg text-[17px] font-normal hover:brightness-110 transition-all disabled:opacity-40 disabled:cursor-not-allowed"
      >
        {{ loading ? '注册中...' : '注册' }}
      </button>
      <p class="text-center text-sm text-text-white-tertiary">
        已有账号？
        <router-link to="/login" class="text-bright-blue hover:underline">立即登录</router-link>
      </p>
    </form>
  </AuthLayout>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { register } from '../api/auth'
import { useAuthStore } from '../stores/auth'
import AuthLayout from '../layouts/AuthLayout.vue'

const router = useRouter()
const auth = useAuthStore()

const username = ref('')
const password = ref('')
const confirmPassword = ref('')
const loading = ref(false)
const errorMsg = ref('')
const usernameError = ref('')
const passwordError = ref('')
const confirmError = ref('')

const isValid = computed(
  () => username.value.length >= 3 &&
    password.value.length >= 8 &&
    password.value === confirmPassword.value &&
    !usernameError.value &&
    !passwordError.value,
)

function validate() {
  usernameError.value = username.value.length > 0 && username.value.length < 3 ? '用户名至少3个字符' : ''
  passwordError.value = password.value.length > 0 && password.value.length < 8 ? '密码至少8个字符' : ''
  confirmError.value = confirmPassword.value.length > 0 && confirmPassword.value !== password.value ? '两次密码输入不一致' : ''
}

async function handleRegister() {
  if (!isValid.value) return
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await register(username.value, password.value)
    auth.setToken(res.data.accessToken)
    await auth.restoreSession()
    router.push('/chat')
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '注册失败'
  } finally {
    loading.value = false
  }
}
</script>
