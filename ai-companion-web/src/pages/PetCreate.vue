<template>
  <div class="bg-bg-light min-h-[calc(100vh-3rem)]">
    <div class="max-w-lg mx-auto px-6 py-12">
      <div class="text-center mb-10">
        <h2 class="text-[40px] font-semibold text-text-primary leading-[1.1]"
            style="font-family: var(--font-display)">
          创建AI宠物
        </h2>
      </div>

      <form class="bg-white rounded-lg p-8 space-y-6" @submit.prevent="handleCreate">
        <div>
          <label class="block text-sm text-text-secondary mb-2">宠物名称</label>
          <input
            v-model="name"
            type="text"
            maxlength="20"
            class="w-full px-0 py-3 bg-transparent border-0 border-b border-black/10 text-text-primary text-[17px] focus:outline-none focus:border-apple-blue transition-colors"
            placeholder="给你的AI宠物取个名字"
          />
          <p class="text-xs text-text-tertiary mt-1">1-20个字符</p>
        </div>
        <div>
          <label class="block text-sm text-text-secondary mb-2">出生时间（公历）</label>
          <input
            v-model="birthDatetime"
            type="datetime-local"
            class="w-full px-0 py-3 bg-transparent border-0 border-b border-black/10 text-text-primary text-[17px] focus:outline-none focus:border-apple-blue transition-colors"
          />
          <p class="text-xs text-text-tertiary mt-1">用于计算八字五行性格</p>
        </div>
        <p v-if="errorMsg" class="text-danger text-sm">{{ errorMsg }}</p>
        <button
          type="submit"
          :disabled="loading || !name || !birthDatetime"
          class="w-full py-3 bg-apple-blue text-white rounded-lg text-[17px] hover:brightness-110 transition-all disabled:opacity-40 disabled:cursor-not-allowed"
        >
          {{ loading ? '创建中...' : '创建宠物' }}
        </button>
      </form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { usePetStore } from '../stores/pet'
import { createPet } from '../api/aiPet'

const router = useRouter()
const petStore = usePetStore()

const name = ref('')
const birthDatetime = ref('')
const loading = ref(false)
const errorMsg = ref('')

async function handleCreate() {
  if (!name.value || !birthDatetime.value) return
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await createPet({
      name: name.value,
      birthDatetime: new Date(birthDatetime.value).toISOString(),
    })
    petStore.addPet(res.data)
    router.push('/pets')
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '创建失败'
  } finally {
    loading.value = false
  }
}
</script>
