import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { Knowledge } from '../types'
import { getKnowledgeList, searchKnowledge, createKnowledge, updateKnowledge, deleteKnowledge } from '../api/knowledge'

export const useKnowledgeStore = defineStore('knowledge', () => {
  const items = ref<Knowledge[]>([])
  const total = ref(0)
  const loading = ref(false)
  const currentPage = ref(1)
  const pageSize = ref(20)

  async function fetchList() {
    loading.value = true
    try {
      const res = await getKnowledgeList(currentPage.value, pageSize.value)
      const data = res.data as Knowledge[] | { records: Knowledge[]; total: number }
      if (Array.isArray(data)) {
        items.value = data
        total.value = data.length
      } else {
        items.value = data.records
        total.value = data.total
      }
    } catch {
      items.value = []
      total.value = 0
    } finally {
      loading.value = false
    }
  }

  async function search(query: string) {
    loading.value = true
    try {
      const res = await searchKnowledge(query)
      const data = res.data as Knowledge[] | { records: Knowledge[]; total: number }
      if (Array.isArray(data)) {
        items.value = data
        total.value = data.length
      } else {
        items.value = data.records
        total.value = data.total
      }
    } catch {
      items.value = []
      total.value = 0
    } finally {
      loading.value = false
    }
  }

  async function create(data: { title: string; category: string; content: string }) {
    try {
      const res = await createKnowledge(data)
      items.value = [res.data, ...items.value]
      total.value++
    } catch {
      // Error handled by interceptor
    }
  }

  async function update(id: string, data: { title: string; category: string; content: string }) {
    try {
      const res = await updateKnowledge(id, data)
      items.value = items.value.map((item) => (item.id === id ? res.data : item))
    } catch {
      // Error handled by interceptor
    }
  }

  async function remove(id: string) {
    try {
      await deleteKnowledge(id)
      items.value = items.value.filter((item) => item.id !== id)
      total.value--
    } catch {
      // Error handled by interceptor
    }
  }

  return { items, total, loading, currentPage, pageSize, fetchList, search, create, update, remove }
})
