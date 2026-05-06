<template>
  <div class="space-y-2">
    <h3 class="text-xs text-text-white-tertiary font-medium">性格参数</h3>
    <div class="w-48 h-48 mx-auto">
      <Radar :data="chartData" :options="chartOptions" />
    </div>
    <div class="grid grid-cols-3 gap-2 mt-2 text-center">
      <div v-for="item in traits" :key="item.label">
        <p class="text-xs text-text-white-tertiary">{{ item.label }}</p>
        <p class="text-sm font-medium text-text-white">{{ Math.round(item.value * 100) }}</p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { Radar } from 'vue-chartjs'
import {
  Chart as ChartJS,
  RadialLinearScale,
  PointElement,
  LineElement,
  Filler,
  Tooltip,
} from 'chart.js'
import type { Personality } from '../../types'

ChartJS.register(RadialLinearScale, PointElement, LineElement, Filler, Tooltip)

const props = defineProps<{ personality: Personality }>()

const traits = computed(() => [
  { label: '理性', value: props.personality.rationality },
  { label: '共情', value: props.personality.empathy },
  { label: '幽默', value: props.personality.humor },
])

const chartData = computed(() => ({
  labels: traits.value.map((t) => t.label),
  datasets: [{
    data: traits.value.map((t) => t.value),
    backgroundColor: 'rgba(0, 113, 227, 0.15)',
    borderColor: '#0071e3',
    borderWidth: 2,
    pointBackgroundColor: '#0071e3',
    pointRadius: 3,
  }],
}))

const chartOptions = {
  responsive: true,
  maintainAspectRatio: true,
  scales: {
    r: {
      min: 0,
      max: 1,
      ticks: { display: false, stepSize: 0.25 },
      grid: { color: 'rgba(255,255,255,0.1)' },
      angleLines: { color: 'rgba(255,255,255,0.1)' },
      pointLabels: { display: false },
    },
  },
  plugins: {
    tooltip: { enabled: false },
    legend: { display: false },
  },
}
</script>
