<template>
  <div class="space-y-2">
    <h3 class="text-xs text-text-white-tertiary font-medium">五行属性</h3>
    <div class="flex items-center gap-2">
      <span class="text-xs text-text-white-tertiary">主五行：</span>
      <span
        class="px-2 py-0.5 rounded-full text-xs font-medium"
        :class="elementBadgeClasses[mainElement]"
      >
        {{ elementLabels[mainElement] }}
      </span>
    </div>
    <div v-if="distribution" class="space-y-2">
      <div v-for="(value, key) in distribution" :key="key" class="flex items-center gap-2">
        <span class="text-xs w-4" :class="elementTextColors[key as ElementType]">
          {{ elementLabels[key as ElementType] }}
        </span>
        <div class="flex-1 h-1.5 bg-white/10 rounded-full overflow-hidden">
          <div
            class="h-full rounded-full transition-all"
            :class="elementBarColors[key as ElementType]"
            :style="{ width: `${(value as number) * 100}%` }"
          ></div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { ElementType } from '../../types'

defineProps<{
  mainElement: ElementType
  distribution?: Record<string, number>
}>()

const elementLabels: Record<ElementType, string> = {
  metal: '金', wood: '木', water: '水', fire: '火', earth: '土',
}

const elementBarColors: Record<ElementType, string> = {
  metal: 'bg-element-metal', wood: 'bg-element-wood', water: 'bg-element-water',
  fire: 'bg-element-fire', earth: 'bg-element-earth',
}

const elementTextColors: Record<ElementType, string> = {
  metal: 'text-element-metal', wood: 'text-element-wood', water: 'text-element-water',
  fire: 'text-element-fire', earth: 'text-element-earth',
}

const elementBadgeClasses: Record<ElementType, string> = {
  metal: 'bg-element-metal/20 text-element-metal',
  wood: 'bg-element-wood/20 text-element-wood',
  water: 'bg-element-water/20 text-element-water',
  fire: 'bg-element-fire/20 text-element-fire',
  earth: 'bg-element-earth/20 text-element-earth',
}
</script>
