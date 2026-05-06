<template>
  <div
    v-if="visible"
    class="fixed inset-0 bg-black/40 flex items-center justify-center z-50"
    @click.self="$emit('close')"
  >
    <div class="bg-white rounded-lg p-6 w-full max-w-md">
      <h3 class="text-[21px] font-semibold text-text-primary mb-5" style="font-family: var(--font-display)">添加记忆</h3>
      <div class="space-y-4">
        <div class="flex gap-2">
          <select v-model="formData.memoryType"
                  class="px-3 py-2 text-sm bg-filter-bg border-[3px] border-black/[0.04] rounded-[11px] focus:outline-none focus:ring-2 focus:ring-apple-blue">
            <option value="fact">事实</option>
            <option value="emotion">情感</option>
            <option value="event">事件</option>
          </select>
          <input
            v-model="formData.subject"
            type="text"
            placeholder="主题"
            class="flex-1 px-3 py-2 text-sm bg-filter-bg border-[3px] border-black/[0.04] rounded-[11px] focus:outline-none focus:ring-2 focus:ring-apple-blue"
          />
        </div>
        <textarea
          v-model="formData.content"
          placeholder="内容"
          rows="3"
          class="w-full px-3 py-2 text-sm bg-filter-bg border-[3px] border-black/[0.04] rounded-[11px] resize-none focus:outline-none focus:ring-2 focus:ring-apple-blue"
        ></textarea>
        <div class="flex items-center gap-2">
          <label class="text-xs text-text-secondary">重要度</label>
          <input v-model.number="formData.importance" type="range" min="0" max="1" step="0.1" class="flex-1 accent-apple-blue" />
          <span class="text-xs text-text-secondary w-6 text-right">{{ formData.importance }}</span>
        </div>
        <div class="flex gap-3 justify-end pt-2">
          <button
            @click="$emit('close')"
            class="px-4 py-2 text-sm text-text-secondary rounded-lg hover:bg-black/[0.04] transition-colors"
          >
            取消
          </button>
          <button
            @click="handleSubmit"
            class="px-4 py-2 text-sm bg-apple-blue text-white rounded-lg hover:brightness-110"
          >
            保存
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive } from 'vue'
import type { AddMemoryRequest } from '../../types'

defineProps<{ visible: boolean }>()

const emit = defineEmits<{
  close: []
  submit: [data: AddMemoryRequest]
}>()

const formData = reactive<AddMemoryRequest>({
  memoryType: 'fact',
  subject: '',
  content: '',
  importance: 0.5,
})

function handleSubmit() {
  if (!formData.subject.trim() || !formData.content.trim()) return
  emit('submit', { ...formData })
  formData.subject = ''
  formData.content = ''
  formData.importance = 0.5
  formData.memoryType = 'fact'
}
</script>
