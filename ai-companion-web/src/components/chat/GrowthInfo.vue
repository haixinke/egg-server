<template>
  <div class="space-y-2">
    <h3 class="text-xs text-text-white-tertiary font-medium">成长等级</h3>
    <div class="flex items-center justify-between text-sm mb-1">
      <span class="font-medium text-text-white">Lv.{{ level }}</span>
      <span class="text-xs text-text-white-tertiary">{{ experience }} / {{ nextLevelExp }}</span>
    </div>
    <div class="h-2 bg-white/10 rounded-full overflow-hidden">
      <div
        class="h-full bg-apple-blue rounded-full transition-all"
        :style="{ width: `${progressPercent}%` }"
      ></div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{
  level: number
  experience: number
  nextLevelExp: number
}>()

const progressPercent = computed(() => {
  if (props.nextLevelExp <= 0) return 0
  return Math.min((props.experience / props.nextLevelExp) * 100, 100)
})
</script>
