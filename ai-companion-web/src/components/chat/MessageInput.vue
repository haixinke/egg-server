<template>
  <div class="border-t border-black/5 bg-bg-light p-4">
    <div class="flex items-end gap-3">
      <textarea
        ref="inputRef"
        v-model="content"
        rows="1"
        class="flex-1 resize-none px-4 py-3 bg-white border-none rounded-xl focus:outline-none text-sm max-h-32 text-text-primary"
        placeholder="输入消息..."
        :disabled="sending"
        @keydown="handleKeydown"
        @input="autoResize"
      ></textarea>
      <button
        @click="handleSend"
        :disabled="!content.trim() || sending"
        class="p-2.5 bg-apple-blue text-white rounded-full hover:brightness-110 transition-all disabled:opacity-40 disabled:cursor-not-allowed flex-shrink-0"
      >
        <svg v-if="sending" class="animate-spin h-[18px] w-[18px]" viewBox="0 0 24 24" fill="none">
          <circle class="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" stroke-width="4"></circle>
          <path class="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4z"></path>
        </svg>
        <SendHorizontal v-else :size="18" />
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, nextTick } from 'vue'
import { SendHorizontal } from 'lucide-vue-next'

const props = defineProps<{ sending?: boolean }>()
const emit = defineEmits<{ send: [content: string] }>()

const content = ref('')
const inputRef = ref<HTMLTextAreaElement>()

function handleKeydown(e: KeyboardEvent) {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    handleSend()
  }
}

function handleSend() {
  const text = content.value.trim()
  if (!text) return
  emit('send', text)
  content.value = ''
  nextTick(() => autoResize())
}

function autoResize() {
  const el = inputRef.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = Math.min(el.scrollHeight, 128) + 'px'
}
</script>
