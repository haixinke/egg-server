<template>
  <div class="space-y-2">
    <h3 class="text-xs text-text-white-tertiary font-medium">切换宠物</h3>
    <select
      :value="currentPetId"
      @change="handleChange"
      class="w-full px-2 py-1.5 text-sm bg-white/10 text-text-white border-none rounded-lg focus:outline-none"
    >
      <option v-for="pet in pets" :key="pet.id" :value="pet.id">
        {{ pet.name }}
      </option>
    </select>
  </div>
</template>

<script setup lang="ts">
import type { AiPet } from '../../types'

defineProps<{
  pets: AiPet[]
  currentPetId: number
}>()

const emit = defineEmits<{ switch: [petId: string] }>()

function handleChange(e: Event) {
  emit('switch', (e.target as HTMLSelectElement).value)
}
</script>
