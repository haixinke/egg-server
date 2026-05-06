<template>
  <div class="bg-bg-light min-h-[calc(100vh-3rem)]">
    <div class="max-w-4xl mx-auto px-6 py-12">
      <div class="text-center mb-12">
        <h2 class="text-[40px] font-semibold text-text-primary leading-[1.1] tracking-normal"
            style="font-family: var(--font-display)">
          我的宠物
        </h2>
      </div>

      <div v-if="petStore.loading" class="text-center text-text-tertiary py-16">加载中...</div>

      <div v-else-if="petStore.petCount === 0" class="text-center py-20">
        <p class="text-text-secondary text-[17px] mb-6">你还没有创建AI宠物</p>
        <router-link
          to="/pets/create"
          class="inline-block px-5 py-2 text-[14px] text-link-blue border border-link-blue rounded-full hover:underline transition-colors"
        >
          创建你的第一个AI宠物 &rsaquo;
        </router-link>
      </div>

      <div v-else class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
        <div
          v-for="pet in petStore.pets"
          :key="pet.id"
          class="bg-white rounded-lg p-6 hover:shadow-[0_3px_30px_rgba(0,0,0,0.08)] transition-shadow cursor-pointer"
        >
          <div class="flex items-center gap-3 mb-4">
            <div class="w-12 h-12 rounded-full flex items-center justify-center text-white text-lg font-bold"
              :class="elementColorClass(pet.mainElement)">
              {{ pet.name[0] }}
            </div>
            <div>
              <p class="text-[21px] font-normal text-text-primary" style="font-family: var(--font-display)">{{ pet.name }}</p>
              <p class="text-xs text-text-tertiary">Lv.{{ pet.level }}</p>
            </div>
          </div>
          <div class="flex items-center gap-3">
            <span
              class="px-3 py-1 rounded-full text-xs"
              :class="elementBadgeClass(pet.mainElement)"
            >
              {{ elementLabel(pet.mainElement) }}
            </span>
            <span class="text-xs text-text-tertiary">经验 {{ pet.experience }}</span>
          </div>
        </div>
      </div>

      <div v-if="petStore.petCount > 0" class="text-center mt-10">
        <router-link
          to="/pets/create"
          class="inline-block px-5 py-2 text-[14px] text-link-blue border border-link-blue rounded-full hover:underline transition-colors"
        >
          创建宠物 &rsaquo;
        </router-link>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { usePetStore } from '../stores/pet'
import type { ElementType } from '../types'

const petStore = usePetStore()

const elementLabels: Record<ElementType, string> = {
  metal: '金', wood: '木', water: '水', fire: '火', earth: '土',
}

function elementLabel(e: ElementType): string {
  return elementLabels[e]
}

function elementColorClass(e: ElementType): string {
  const map: Record<ElementType, string> = {
    metal: 'bg-element-metal', wood: 'bg-element-wood', water: 'bg-element-water',
    fire: 'bg-element-fire', earth: 'bg-element-earth',
  }
  return map[e]
}

function elementBadgeClass(e: ElementType): string {
  const map: Record<ElementType, string> = {
    metal: 'bg-element-metal/10 text-element-metal',
    wood: 'bg-element-wood/10 text-element-wood',
    water: 'bg-element-water/10 text-element-water',
    fire: 'bg-element-fire/10 text-element-fire',
    earth: 'bg-element-earth/10 text-element-earth',
  }
  return map[e]
}

onMounted(() => {
  petStore.fetchPets()
})
</script>
