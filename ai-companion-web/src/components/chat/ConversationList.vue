<template>
  <div class="h-full flex flex-col">
    <div class="p-3 flex items-center justify-between">
      <span class="text-xs font-semibold text-text-white">对话</span>
      <button
        @click="$emit('create')"
        class="p-1 text-bright-blue hover:bg-white/10 rounded transition-colors"
        title="新建对话"
      >
        <Plus :size="16" />
      </button>
    </div>

    <div class="flex-1 overflow-y-auto dark-scrollbar">
      <template v-if="groupedConversations.length === 0">
        <p class="text-xs text-text-white-tertiary text-center py-8 px-3">开始和你的AI宠物聊天吧</p>
      </template>
      <template v-for="group in groupedConversations" :key="group.petId">
        <div class="px-3 py-1.5 text-xs text-text-white-tertiary font-medium">
          {{ group.petName }}
        </div>
        <div
          v-for="conv in group.conversations"
          :key="conv.id"
          class="group flex items-center px-3 py-2.5 cursor-pointer hover:bg-white/5 transition-colors border-l-[3px]"
          :class="currentId === conv.id ? 'border-l-apple-blue bg-white/5' : 'border-l-transparent'"
          @click="$emit('select', conv)"
        >
          <div class="flex-1 min-w-0">
            <p class="text-sm text-text-white truncate">{{ conv.title }}</p>
            <p class="text-xs text-text-white-tertiary">{{ conv.messageCount }} 条消息</p>
          </div>
          <div class="hidden group-hover:flex items-center gap-1 flex-shrink-0">
            <button
              @click.stop="$emit('delete', conv.id)"
              class="p-1 text-text-white-tertiary hover:text-danger transition-colors"
              title="删除"
            >
              <Trash2 :size="13" />
            </button>
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { Plus, Trash2 } from 'lucide-vue-next'
import type { Conversation } from '../../types'

const props = defineProps<{
  conversations: Conversation[]
  currentId: string | null
  pets: { id: string; name: string }[]
}>()

defineEmits<{
  select: [conv: Conversation]
  create: []
  delete: [id: string]
}>()

const groupedConversations = computed(() => {
  return props.conversations.map((conv) => {
    const pet = props.pets.find((p) => p.id === conv.aiPetId)
    return { ...conv, petName: pet?.name || '未知宠物' }
  }).reduce<{ petId: number; petName: string; conversations: Conversation[] }[]>((groups, conv) => {
    let group = groups.find((g) => g.petId === conv.aiPetId)
    if (!group) {
      group = { petId: conv.aiPetId, petName: (conv as unknown as { petName: string }).petName, conversations: [] }
      groups.push(group)
    }
    group.conversations.push(conv)
    return groups
  }, [])
})
</script>
