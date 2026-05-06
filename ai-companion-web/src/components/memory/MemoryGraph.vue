<template>
  <div ref="containerRef" class="absolute inset-0"></div>

  <!-- Legend -->
  <div class="absolute top-3 right-3 bg-card/90 backdrop-blur rounded-lg p-3 shadow-sm border border-gray-100">
    <div class="text-xs font-medium text-text mb-2">图例</div>
    <div class="space-y-1.5">
      <div class="flex items-center gap-2 text-xs text-text-light">
        <span class="w-3 h-3 rounded-full" style="background:#3498db"></span> 事实
      </div>
      <div class="flex items-center gap-2 text-xs text-text-light">
        <span class="w-3 h-3 rounded-full" style="background:#e74c3c"></span> 情感
      </div>
      <div class="flex items-center gap-2 text-xs text-text-light">
        <span class="w-3 h-3 rounded-full" style="background:#2ecc71"></span> 事件
      </div>
    </div>
    <div v-if="graph" class="mt-2 pt-2 border-t border-gray-100 text-xs text-text-light">
      {{ graph.nodeCount ?? graph.nodes.length }} 个节点 · {{ graph.edgeCount ?? graph.edges.length }} 条关系
    </div>
  </div>

  <!-- Node detail card -->
  <div
    v-if="selectedNodeDetail"
    class="absolute bottom-3 left-3 bg-card/95 backdrop-blur rounded-xl p-4 shadow-sm border border-gray-100 max-w-xs"
  >
    <div class="flex items-center gap-2 mb-1">
      <span class="px-2 py-0.5 rounded-full text-xs" :class="memoryTypeClass(selectedNodeDetail.memoryType)">
        {{ memoryTypeLabel(selectedNodeDetail.memoryType) }}
      </span>
      <span class="font-medium text-sm text-text">{{ selectedNodeDetail.subject }}</span>
    </div>
    <p class="text-sm text-text-light mb-2">{{ selectedNodeDetail.content }}</p>
    <div class="flex items-center gap-3 text-xs text-text-light">
      <span>重要度 {{ Math.round(selectedNodeDetail.importance * 100) }}</span>
      <span>{{ formatDate(selectedNodeDetail.createdAt) }}</span>
    </div>
  </div>

  <!-- Empty state -->
  <div v-if="graph && graph.nodes.length === 0" class="absolute inset-0 flex items-center justify-center">
    <p class="text-text-light text-sm">暂无记忆图谱数据</p>
  </div>

  <!-- Loading -->
  <div v-if="!graph" class="absolute inset-0 flex items-center justify-center">
    <p class="text-text-light text-sm">加载图谱中...</p>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted, onUnmounted, nextTick } from 'vue'
import { Network } from 'vis-network'
import { DataSet } from 'vis-data'
import type { MemoryGraph, MemoryGraphNode } from '../../types'

const props = defineProps<{
  graph: MemoryGraph | null
  selectedNodeId: string | null
}>()

const emit = defineEmits<{
  nodeClick: [nodeId: string]
  nodeDeselect: []
}>()

const containerRef = ref<HTMLDivElement>()
let network: Network | null = null
const nodeMap = new Map<string, MemoryGraphNode>()

const selectedNodeDetail = computed(() => {
  if (!props.selectedNodeId) return null
  return nodeMap.get(props.selectedNodeId) ?? null
})

const FONT_FACE = "'PingFang SC', 'Hiragino Sans GB', sans-serif"

function memoryTypeLabel(type: string): string {
  const map: Record<string, string> = { fact: '事实', emotion: '情感', event: '事件' }
  return map[type.toLowerCase()] || type
}

function memoryTypeClass(type: string): string {
  const t = type.toLowerCase()
  if (t === 'fact') return 'bg-[#3498db]/10 text-[#3498db]'
  if (t === 'emotion') return 'bg-[#e74c3c]/10 text-[#e74c3c]'
  if (t === 'event') return 'bg-[#2ecc71]/10 text-[#2ecc71]'
  return 'bg-gray-100 text-text-light'
}

function formatDate(date: string | null | undefined): string {
  if (!date) return ''
  return new Date(date).toLocaleDateString('zh-CN', { month: 'short', day: 'numeric' })
}

function buildVisData(graph: MemoryGraph) {
  nodeMap.clear()

  const nodes = new DataSet(
    graph.nodes.map((n) => {
      nodeMap.set(String(n.id), n)
      return {
        id: String(n.id),
        label: n.label,
        size: n.size || 25,
        color: {
          background: n.color || '#999999',
          border: n.color || '#999999',
          highlight: { background: n.color || '#999999', border: '#F5A623' },
          hover: { background: n.color || '#999999', border: '#FFD080' },
        },
        font: { size: 11, color: '#636E72', face: FONT_FACE },
        shadow: { enabled: true, color: 'rgba(0,0,0,0.08)', size: 4 },
      }
    }),
  )

  const edges = new DataSet(
    graph.edges.map((e, i) => ({
      id: e.id || `edge-${i}`,
      from: String(e.source),
      to: String(e.target),
      label: e.label || '',
      width: Math.max(1, (e.weight || 1) * 2),
      arrows: { to: { enabled: true, scaleFactor: 0.5 } },
      font: { size: 10, color: '#636E72', face: FONT_FACE, strokeWidth: 3, strokeColor: '#FFF8F0' },
      color: { color: '#d4d4d8', highlight: '#F5A623', hover: '#FFD080' },
      smooth: { type: 'continuous' as const },
    })),
  )

  return { nodes, edges }
}

const options = {
  nodes: { borderWidth: 2, borderWidthSelected: 3 },
  edges: { width: 1.5 },
  physics: {
    forceAtlas2Based: {
      gravitationalConstant: -80,
      centralGravity: 0.01,
      springLength: 150,
      springConstant: 0.08,
    },
    solver: 'forceAtlas2Based',
    stabilization: { iterations: 100 },
  },
  interaction: { hover: true, tooltipDelay: 300, zoomView: true, dragView: true },
}

function initNetwork() {
  if (!containerRef.value || !props.graph || props.graph.nodes.length === 0) return

  if (network) {
    network.destroy()
    network = null
  }

  const { nodes, edges } = buildVisData(props.graph)
  network = new Network(containerRef.value, { nodes, edges }, options)

  network.on('click', (params: { nodes: string[] }) => {
    if (params.nodes.length > 0) {
      emit('nodeClick', params.nodes[0])
    } else {
      emit('nodeDeselect')
    }
  })

  network.on('stabilizationIterationsDone', () => {
    network?.setOptions({ physics: { enabled: false } })
  })
}

watch(
  () => props.graph,
  () => {
    nextTick(initNetwork)
  },
)

watch(
  () => props.selectedNodeId,
  (nodeId) => {
    if (!network) return
    if (nodeId) {
      network.selectNodes([nodeId])
      network.focus(nodeId, { scale: 1.2, animation: { duration: 300 } })
    } else {
      network.unselectAll()
    }
  },
)

let resizeObserver: ResizeObserver | null = null

onMounted(() => {
  if (containerRef.value) {
    resizeObserver = new ResizeObserver(() => {
      network?.fit({ animation: { duration: 200 } })
    })
    resizeObserver.observe(containerRef.value)
  }
  if (props.graph) {
    nextTick(initNetwork)
  }
})

onUnmounted(() => {
  resizeObserver?.disconnect()
  network?.destroy()
  network = null
})

defineExpose({ initNetwork })
</script>
