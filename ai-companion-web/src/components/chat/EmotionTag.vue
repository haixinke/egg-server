<template>
  <span
    v-if="emotion"
    class="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-xs"
    :class="emotionColorClass"
  >
    {{ emotionLabel }}
  </span>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { EmotionAnalysis } from '../../types'

const props = defineProps<{
  analysis: EmotionAnalysis | null
}>()

const emotion = computed(() => props.analysis)

const emotionLabel = computed(() => {
  if (!emotion.value) return ''
  return `${emotion.value.emotion} ${Math.round(emotion.value.score * 100)}%`
})

const emotionColorClass = computed(() => {
  if (!emotion.value) return ''
  const score = emotion.value.score
  if (score >= 0.7) return 'bg-success/10 text-success'
  if (score >= 0.4) return 'bg-warning/10 text-warning'
  return 'bg-danger/10 text-danger'
})
</script>
