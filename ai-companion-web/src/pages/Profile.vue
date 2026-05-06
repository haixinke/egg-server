<template>
  <div class="bg-bg-light min-h-[calc(100vh-3rem)]">
    <div class="max-w-lg mx-auto px-6 py-12">
      <div class="text-center mb-10">
        <h2 class="text-[40px] font-semibold text-text-primary leading-[1.1]"
            style="font-family: var(--font-display)">
          个人中心
        </h2>
      </div>

      <div class="bg-white rounded-lg p-8">
        <div class="flex items-center gap-4 mb-8">
          <div class="w-16 h-16 rounded-full bg-surface-dark flex items-center justify-center text-white text-2xl font-semibold"
               style="font-family: var(--font-display)">
            {{ auth.user?.nickname?.[0] || '?' }}
          </div>
          <div>
            <p class="text-[21px] font-semibold text-text-primary" style="font-family: var(--font-display)">{{ auth.user?.nickname }}</p>
            <p class="text-sm text-text-tertiary">注册于 {{ formatDate(auth.user?.createdAt) }}</p>
          </div>
        </div>

        <div class="space-y-5">
          <div>
            <label class="block text-sm text-text-secondary mb-2">昵称</label>
            <input
              v-model="nickname"
              type="text"
              class="w-full px-0 py-3 bg-transparent border-0 border-b border-black/10 text-text-primary text-[17px] focus:outline-none focus:border-apple-blue transition-colors"
            />
          </div>
          <div>
            <label class="block text-sm text-text-secondary mb-2">性别</label>
            <select
              v-model="gender"
              class="w-full px-0 py-3 bg-transparent border-0 border-b border-black/10 text-text-primary text-[17px] focus:outline-none focus:border-apple-blue transition-colors"
            >
              <option :value="0">未设置</option>
              <option :value="1">男</option>
              <option :value="2">女</option>
            </select>
          </div>
          <div>
            <label class="block text-sm text-text-secondary mb-2">出生日期</label>
            <input
              v-model="birthDate"
              type="date"
              class="w-full px-0 py-3 bg-transparent border-0 border-b border-black/10 text-text-primary text-[17px] focus:outline-none focus:border-apple-blue transition-colors"
            />
          </div>
        </div>

        <div class="flex gap-3 mt-8">
          <button
            @click="handleSave"
            :disabled="saving"
            class="px-5 py-2 bg-apple-blue text-white rounded-lg text-sm hover:brightness-110 transition-all disabled:opacity-40"
          >
            {{ saving ? '保存中...' : '保存' }}
          </button>
          <button
            @click="handleLogout"
            class="px-5 py-2 bg-surface-dark text-white rounded-lg text-sm hover:brightness-125 transition-all"
          >
            退出登录
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { updateCurrentUser } from '../api/user'

const router = useRouter()
const auth = useAuthStore()

const nickname = ref('')
const gender = ref<0 | 1 | 2>(0)
const birthDate = ref('')
const saving = ref(false)

function formatDate(date?: string): string {
  if (!date) return ''
  return new Date(date).toLocaleDateString('zh-CN')
}

onMounted(() => {
  if (auth.user) {
    nickname.value = auth.user.nickname
    gender.value = auth.user.gender
    birthDate.value = auth.user.birthDate || ''
  }
})

async function handleSave() {
  saving.value = true
  try {
    const res = await updateCurrentUser({
      nickname: nickname.value,
      gender: gender.value,
      birthDate: birthDate.value,
    })
    auth.setUser(res.data)
  } catch {
    // Error handled by interceptor
  } finally {
    saving.value = false
  }
}

async function handleLogout() {
  await auth.logout()
  router.push('/login')
}
</script>
