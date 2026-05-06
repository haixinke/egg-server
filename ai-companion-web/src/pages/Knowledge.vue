<template>
  <div class="bg-bg-light min-h-[calc(100vh-3rem)]">
    <div class="max-w-5xl mx-auto px-6 py-12">
      <div class="flex items-center justify-between mb-8">
        <h2 class="text-[40px] font-semibold text-text-primary leading-[1.1]"
            style="font-family: var(--font-display)">
          知识库管理
        </h2>
        <button @click="openForm()" class="px-5 py-2 text-sm bg-apple-blue text-white rounded-lg hover:brightness-110">
          新增知识
        </button>
      </div>

      <!-- Search -->
      <div class="mb-5">
        <input
          v-model="searchQuery"
          type="text"
          placeholder="搜索知识..."
          class="w-full px-4 py-2.5 text-sm bg-filter-bg border-[3px] border-black/[0.04] rounded-[11px] focus:outline-none focus:ring-2 focus:ring-apple-blue"
          @keyup.enter="handleSearch"
        />
      </div>

      <!-- Table -->
      <div class="bg-white rounded-lg overflow-hidden">
        <table class="w-full text-sm">
          <thead>
            <tr class="border-b border-bg-light">
              <th class="text-left px-5 py-3 text-text-secondary font-medium text-[12px]">标题</th>
              <th class="text-left px-5 py-3 text-text-secondary font-medium text-[12px]">分类</th>
              <th class="text-left px-5 py-3 text-text-secondary font-medium text-[12px]">更新时间</th>
              <th class="text-right px-5 py-3 text-text-secondary font-medium text-[12px]">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="knowledgeStore.loading">
              <td colspan="4" class="text-center py-8 text-text-tertiary">加载中...</td>
            </tr>
            <tr v-else-if="knowledgeStore.items.length === 0">
              <td colspan="4" class="text-center py-8 text-text-tertiary">未找到相关知识</td>
            </tr>
            <tr v-for="item in knowledgeStore.items" :key="item.id" class="border-b border-bg-light hover:bg-black/[0.02]">
              <td class="px-5 py-3 text-text-primary">{{ item.title }}</td>
              <td class="px-5 py-3 text-text-secondary">{{ formatCategory(item.category) }}</td>
              <td class="px-5 py-3 text-text-secondary">{{ formatDate(item.createdAt) }}</td>
              <td class="px-5 py-3 text-right">
                <button @click="openForm(item)" class="text-link-blue hover:underline text-sm mr-3">编辑</button>
                <button @click="handleDelete(item.id)" class="text-danger hover:underline text-sm">删除</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- Pagination -->
      <div v-if="knowledgeStore.total > knowledgeStore.pageSize" class="flex justify-center gap-2 mt-5">
        <button
          @click="changePage(knowledgeStore.currentPage - 1)"
          :disabled="knowledgeStore.currentPage <= 1"
          class="px-3 py-1 text-sm border border-black/10 rounded-[11px] disabled:opacity-40 hover:bg-black/[0.02]"
        >
          上一页
        </button>
        <span class="px-3 py-1 text-sm text-text-secondary">
          {{ knowledgeStore.currentPage }} / {{ totalPages }}
        </span>
        <button
          @click="changePage(knowledgeStore.currentPage + 1)"
          :disabled="knowledgeStore.currentPage >= totalPages"
          class="px-3 py-1 text-sm border border-black/10 rounded-[11px] disabled:opacity-40 hover:bg-black/[0.02]"
        >
          下一页
        </button>
      </div>

      <!-- Form Modal -->
      <div v-if="showForm" class="fixed inset-0 bg-black/40 flex items-center justify-center z-50" @click.self="closeForm">
        <div class="bg-white rounded-lg p-6 w-full max-w-lg">
          <h3 class="text-[21px] font-semibold text-text-primary mb-5" style="font-family: var(--font-display)">
            {{ editingItem ? '编辑知识' : '新增知识' }}
          </h3>
          <div class="space-y-4">
            <div>
              <label class="block text-sm text-text-secondary mb-2">标题</label>
              <input v-model="formData.title" type="text"
                     class="w-full px-3 py-2 text-sm bg-filter-bg border-[3px] border-black/[0.04] rounded-[11px] focus:outline-none focus:ring-2 focus:ring-apple-blue" />
            </div>
            <div>
              <label class="block text-sm text-text-secondary mb-2">分类</label>
              <input v-model="formData.category" type="text"
                     class="w-full px-3 py-2 text-sm bg-filter-bg border-[3px] border-black/[0.04] rounded-[11px] focus:outline-none focus:ring-2 focus:ring-apple-blue" />
            </div>
            <div>
              <label class="block text-sm text-text-secondary mb-2">内容</label>
              <textarea v-model="formData.content" rows="6"
                        class="w-full px-3 py-2 text-sm bg-filter-bg border-[3px] border-black/[0.04] rounded-[11px] focus:outline-none focus:ring-2 focus:ring-apple-blue resize-none"></textarea>
            </div>
            <p v-if="formError" class="text-danger text-sm">{{ formError }}</p>
            <div class="flex gap-3 justify-end pt-2">
              <button @click="closeForm" class="px-4 py-2 text-sm text-text-secondary rounded-lg hover:bg-black/[0.04]">取消</button>
              <button @click="handleSave" class="px-4 py-2 text-sm bg-apple-blue text-white rounded-lg hover:brightness-110">
                {{ editingItem ? '保存' : '创建' }}
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useKnowledgeStore } from '../stores/knowledge'
import type { Knowledge } from '../types'

const categoryLabels: Record<string, string> = {
  psychology: '情感心理学',
  philosophy: '生活哲学',
  bazi: '八字五行',
}

function formatCategory(category: string): string {
  return categoryLabels[category] ?? category
}

const knowledgeStore = useKnowledgeStore()

const searchQuery = ref('')
const showForm = ref(false)
const editingItem = ref<Knowledge | null>(null)
const formError = ref('')
const formData = reactive({ title: '', category: '', content: '' })

const totalPages = computed(() => Math.ceil(knowledgeStore.total / knowledgeStore.pageSize))

function formatDate(date: string): string {
  return new Date(date).toLocaleDateString('zh-CN')
}

onMounted(() => {
  knowledgeStore.fetchList()
})

function handleSearch() {
  if (searchQuery.value) {
    knowledgeStore.search(searchQuery.value)
  } else {
    knowledgeStore.fetchList()
  }
}

function changePage(page: number) {
  knowledgeStore.currentPage = page
  knowledgeStore.fetchList()
}

function openForm(item?: Knowledge) {
  editingItem.value = item ?? null
  if (item) {
    formData.title = item.title
    formData.category = item.category
    formData.content = item.content
  } else {
    formData.title = ''
    formData.category = ''
    formData.content = ''
  }
  formError.value = ''
  showForm.value = true
}

function closeForm() {
  showForm.value = false
  editingItem.value = null
}

async function handleSave() {
  if (!formData.title || !formData.content) {
    formError.value = '标题和内容不能为空'
    return
  }
  try {
    if (editingItem.value) {
      await knowledgeStore.update(editingItem.value.id, { ...formData })
    } else {
      await knowledgeStore.create({ ...formData })
    }
    closeForm()
  } catch {
    formError.value = '操作失败'
  }
}

async function handleDelete(id: string) {
  if (!confirm('确定要删除这条知识吗？')) return
  await knowledgeStore.remove(id)
}
</script>
