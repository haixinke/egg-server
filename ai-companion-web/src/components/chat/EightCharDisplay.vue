<template>
  <div class="space-y-2">
    <h3 class="text-xs text-text-white-tertiary font-medium">八字</h3>
    <div class="grid grid-cols-4 gap-2">
      <div v-for="(pillar, index) in pillars" :key="index"
           class="text-center py-2 rounded-lg bg-white/5">
        <p class="text-[10px] text-text-white-tertiary">{{ pillarLabels[index] }}</p>
        <p class="text-sm font-medium text-text-white">{{ pillar }}</p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { AiPet } from '../../types'

const props = defineProps<{ pet: AiPet }>()

const pillarLabels = ['年', '月', '日', '时']

const pillars = computed(() => {
  const ec = props.pet.eightChar
  return ec ? ec.split(' ') : ['—', '—', '—', '—']
})
</script>
