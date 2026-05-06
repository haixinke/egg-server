<template>
  <div class="h-full flex flex-col">
    <!-- Pet selector -->
    <div v-if="hasMultiplePets" class="px-4 py-2">
      <select
        :value="selectedPetId"
        @change="$emit('petChange', ($event.target as HTMLSelectElement).value)"
        class="w-full px-3 py-1.5 text-sm bg-filter-bg border-[3px] border-black/[0.04] rounded-[11px] focus:outline-none focus:ring-2 focus:ring-apple-blue"
      >
        <option v-for="pet in pets" :key="pet.id" :value="pet.id">{{ pet.name }}</option>
      </select>
    </div>

    <!-- Search -->
    <div class="px-4 py-2">
      <div class="flex gap-2">
        <input
          v-model="searchQuery"
          type="text"
          placeholder="搜索记忆..."
          class="flex-1 px-3 py-1.5 text-sm bg-filter-bg border-[3px] border-black/[0.04] rounded-[11px] focus:outline-none focus:ring-2 focus:ring-apple-blue"
          @keyup.enter="handleSearch"
        />
        <button
          @click="handleSearch"
          class="px-3 py-1.5 text-sm bg-apple-blue text-white rounded-[11px] hover:brightness-110"
        >
          <Search :size="14" />
        </button>
      </div>
    </div>

    <!-- Filter tabs -->
    <div class="px-4 py-2 flex gap-1.5 flex-wrap">
      <button
        v-for="type in memoryTypes"
        :key="type.value"
        @click="activeType = type.value; $emit('filter', type.value)"
        class="px-3 py-1 text-xs rounded-full transition-colors"
        :class="activeType === type.value
          ? 'bg-apple-blue text-white'
          : 'bg-filter-bg text-text-secondary hover:bg-black/[0.04]'"
      >
        {{ type.label }}
      </button>
    </div>

    <!-- Scrollable list -->
    <div class="flex-1 overflow-y-auto px-4 py-2 space-y-2">
      <div v-if="loading" class="text-center text-text-tertiary py-8 text-sm">加载中...</div>
      <div v-else-if="memories.length === 0" class="text-center text-text-tertiary py-8 text-sm">未找到相关记忆</div>
      <div
        v-for="mem in memories"
        :key="mem.id"
        class="rounded-lg p-3 cursor-pointer hover:bg-black/[0.02] transition-colors border-l-[3px]"
        :class="String(mem.id) === selectedMemoryId
          ? 'border-l-apple-blue bg-apple-blue/5'
          : 'border-l-transparent'"
        @click="$emit('selectNode', String(mem.id))"
      >
        <div class="flex items-center gap-2 mb-1">
          <span class="px-2 py-0.5 rounded-full text-xs" :class="memoryTypeClass(mem.memoryType)">
            {{ memoryTypeLabel(mem.memoryType) }}
          </span>
          <span class="font-medium text-sm text-text-primary truncate flex-1">{{ mem.subject }}</span>
        </div>
        <p class="text-xs text-text-secondary line-clamp-2">{{ mem.content }}</p>
        <div class="flex items-center justify-between mt-1.5 text-xs text-text-tertiary">
          <span>重要度 {{ Math.round(mem.importance * 100) }}</span>
          <span>{{ formatDate(mem.createdAt) }}</span>
        </div>
      </div>
    </div>

    <!-- Add button -->
    <div class="px-4 py-3">
      <button
        @click="$emit('openAddForm')"
        class="w-full px-4 py-2 text-sm bg-apple-blue text-white rounded-lg hover:brightness-110 flex items-center justify-center gap-1.5"
      >
        <Plus :size="14" />
        添加记忆
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { Search, Plus } from 'lucide-vue-next'
import type { Memory } from '../../types'

defineProps<{
  memories: Memory[]
  loading: boolean
  selectedPetId: string
  hasMultiplePets: boolean
  pets: { id: number; name: string }[]
  selectedMemoryId?: string
}>()

const emit = defineEmits<{
  search: [query: string]
  filter: [type: string]
  selectNode: [memoryId: string]
  petChange: [petId: string]
  openAddForm: []
}>()

const searchQuery = ref('')
const activeType = ref('')

const memoryTypes = [
  { value: '', label: '全部' },
  { value: 'fact', label: '事实' },
  { value: 'emotion', label: '情感' },
  { value: 'event', label: '事件' },
]

function memoryTypeLabel(type: string): string {
  const map: Record<string, string> = { fact: '事实', emotion: '情感', event: '事件' }
  return map[type.toLowerCase()] || type
}

function memoryTypeClass(type: string): string {
  const t = type.toLowerCase()
  if (t === 'fact') return 'bg-apple-blue/10 text-apple-blue'
  if (t === 'emotion') return 'bg-danger/10 text-danger'
  if (t === 'event') return 'bg-success/10 text-success'
  return 'bg-filter-bg text-text-secondary'
}

function formatDate(date: string | null | undefined): string {
  if (!date) return ''
  return new Date(date).toLocaleDateString('zh-CN', { month: 'short', day: 'numeric' })
}

function handleSearch() {
  emit('search', searchQuery.value)
}
</script>
