<template>
  <div class="flex" :class="isUser ? 'justify-end' : 'justify-start'">
    <div
      class="max-w-[70%] px-4 py-2.5 rounded-2xl text-sm leading-relaxed"
      :class="isUser
        ? 'bg-apple-blue text-white rounded-br-md'
        : 'bg-white text-text-primary rounded-bl-md'"
    >
      <template v-if="isStreaming && !isUser">
        {{ content }}<span class="inline-block w-1.5 h-4 bg-apple-blue/60 animate-pulse ml-0.5 align-middle"></span>
      </template>
      <template v-else>
        {{ content }}
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  content: string
  isUser: boolean
  isStreaming?: boolean
}>()
</script>
