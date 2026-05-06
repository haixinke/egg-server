<template>
  <div>
    <!-- Desktop: split layout -->
    <div class="hidden md:flex h-[calc(100vh-3rem)]">
      <!-- Left panel: Memory list (White) -->
      <div class="w-80 flex-shrink-0 bg-white">
        <MemoryList
          :memories="memories"
          :loading="loading"
          :selected-pet-id="selectedPetId"
          :has-multiple-pets="petStore.hasMultiplePets"
          :pets="petList"
          :selected-memory-id="selectedNodeId ?? undefined"
          @search="handleSearch"
          @filter="handleFilter"
          @select-node="handleSelectNode"
          @pet-change="handlePetChange"
          @open-add-form="showAddModal = true"
        />
      </div>

      <!-- Right panel: Memory graph (Dark) -->
      <div class="flex-1 relative bg-bg-dark overflow-hidden">
        <MemoryGraph
          :graph="graphData"
          :selected-node-id="selectedNodeId"
          @node-click="handleGraphNodeClick"
          @node-deselect="selectedNodeId = null"
        />
      </div>
    </div>

    <!-- Mobile: tab switching -->
    <div class="md:hidden bg-white">
      <div class="flex">
        <button
          @click="mobileTab = 'list'"
          class="flex-1 py-2.5 text-sm text-center transition-colors border-b-2"
          :class="mobileTab === 'list'
            ? 'text-apple-blue border-apple-blue font-medium'
            : 'text-text-tertiary border-transparent'"
        >
          记忆列表
        </button>
        <button
          @click="mobileTab = 'graph'"
          class="flex-1 py-2.5 text-sm text-center transition-colors border-b-2"
          :class="mobileTab === 'graph'
            ? 'text-apple-blue border-apple-blue font-medium'
            : 'text-text-tertiary border-transparent'"
        >
          记忆图谱
        </button>
      </div>

      <div class="h-[calc(100vh-3rem-2.5rem)]">
        <div v-if="mobileTab === 'list'" class="h-full bg-white">
          <MemoryList
            :memories="memories"
            :loading="loading"
            :selected-pet-id="selectedPetId"
            :has-multiple-pets="petStore.hasMultiplePets"
            :pets="petList"
            @search="handleSearch"
            @filter="handleFilter"
            @select-node="selectedNodeId = $event; mobileTab = 'graph'"
            @pet-change="handlePetChange"
            @open-add-form="showAddModal = true"
          />
        </div>
        <div v-else class="h-full relative bg-bg-dark overflow-hidden">
          <MemoryGraph
            :graph="graphData"
            :selected-node-id="selectedNodeId"
            @node-click="handleGraphNodeClick"
            @node-deselect="selectedNodeId = null"
          />
        </div>
      </div>
    </div>

    <!-- Add memory modal -->
    <AddMemoryModal
      :visible="showAddModal"
      @close="showAddModal = false"
      @submit="handleAddMemory"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed, watch } from 'vue'
import { usePetStore } from '../stores/pet'
import { searchMemories, listMemories, addMemory, getMemoryGraph } from '../api/memory'
import type { Memory, MemoryGraph as MemoryGraphType, AddMemoryRequest } from '../types'
import MemoryList from '../components/memory/MemoryList.vue'
import MemoryGraph from '../components/memory/MemoryGraph.vue'
import AddMemoryModal from '../components/memory/AddMemoryModal.vue'

const petStore = usePetStore()

const memories = ref<Memory[]>([])
const graphData = ref<MemoryGraphType | null>(null)
const loading = ref(false)
const activeType = ref('')
const selectedPetId = ref('')
const selectedNodeId = ref<string | null>(null)
const showAddModal = ref(false)
const mobileTab = ref<'list' | 'graph'>('list')

const currentPetId = computed(() => selectedPetId.value || String(petStore.currentPet?.id ?? ''))

const petList = computed(() =>
  petStore.pets.map((p) => ({ id: p.id, name: p.name })),
)

onMounted(async () => {
  await petStore.fetchPets()
  if (petStore.currentPet) {
    selectedPetId.value = String(petStore.currentPet.id)
    loadMemories()
    loadGraph()
  }
})

watch(currentPetId, () => {
  if (currentPetId.value) {
    loadMemories()
    loadGraph()
  }
})

async function loadMemories() {
  if (!currentPetId.value) return
  loading.value = true
  try {
    const params: Record<string, unknown> = {}
    if (activeType.value) params.memory_type = activeType.value
    const res = await listMemories(currentPetId.value, params)
    memories.value = Array.isArray(res.data) ? res.data : res.data?.records ?? []
  } finally {
    loading.value = false
  }
}

async function loadGraph() {
  if (!currentPetId.value) return
  try {
    const res = await getMemoryGraph(currentPetId.value)
    graphData.value = res.data
  } catch {
    graphData.value = null
  }
}

function handleSearch(query: string) {
  if (!currentPetId.value) return
  if (!query.trim()) {
    loadMemories()
    return
  }
  loading.value = true
  ;(async () => {
    try {
      const params: Record<string, unknown> = { query, page: 1, size: 20 }
      if (activeType.value) params.memory_type = activeType.value
      const res = await searchMemories(currentPetId.value, query, params)
      memories.value = Array.isArray(res.data) ? res.data : res.data?.records ?? []
    } finally {
      loading.value = false
    }
  })()
}

function handleFilter(type: string) {
  activeType.value = type
  loadMemories()
}

function handlePetChange(petId: string) {
  selectedPetId.value = petId
}

function handleSelectNode(memoryId: string) {
  selectedNodeId.value = memoryId
}

function handleGraphNodeClick(nodeId: string) {
  selectedNodeId.value = nodeId
}

async function handleAddMemory(data: AddMemoryRequest) {
  if (!currentPetId.value) return
  const res = await addMemory(currentPetId.value, data)
  memories.value = [res.data, ...memories.value]
  showAddModal.value = false
  loadGraph()
}
</script>
