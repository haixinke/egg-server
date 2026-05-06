<template>
  <div>
    <div class="flex h-[calc(100vh-3rem)]">
      <!-- Left: Conversation List (Dark) -->
      <div class="w-60 flex-shrink-0 bg-surface-dark dark-scrollbar">
        <ConversationList
          :conversations="chatStore.conversations"
          :current-id="chatStore.currentConversation?.id ?? null"
          :pets="petList"
          @select="handleSelectConversation"
          @create="handleCreateConversation"
          @delete="handleDeleteConversation"
        />
      </div>

      <!-- Center: Messages (Light) -->
      <div class="flex-1 flex flex-col bg-bg-light">
        <template v-if="chatStore.currentConversation">
          <div class="flex-1 overflow-y-auto p-6 space-y-3" ref="messagesRef" @scroll="handleScroll">
            <button
              v-if="chatStore.hasMore && !chatStore.loadingMore"
              @click="loadMore"
              class="block mx-auto text-xs text-text-tertiary hover:text-link-blue transition-colors"
            >
              加载更多
            </button>
            <MessageBubble
              v-for="msg in chatStore.messages"
              :key="msg.id"
              :content="msg.content"
              :is-user="msg.role === 1"
            />
          </div>
          <MessageInput :sending="sending" @send="handleSend" />
        </template>
        <div v-else class="flex-1 flex items-center justify-center text-text-tertiary text-sm">
          选择或创建一个对话开始聊天
        </div>
      </div>

      <!-- Right: Pet Panel (Dark) -->
      <div class="w-72 flex-shrink-0 bg-bg-dark p-5 overflow-y-auto dark-scrollbar hidden lg:block">
        <template v-if="petStore.currentPet">
          <div class="flex items-center gap-3 mb-6">
            <div class="w-10 h-10 rounded-full flex items-center justify-center text-white text-sm font-bold"
              :class="elementColorClass(petStore.currentPet.mainElement as ElementType)">
              {{ petStore.currentPet.name[0] }}
            </div>
            <span class="text-[21px] font-semibold text-text-white" style="font-family: var(--font-display)">
              {{ petStore.currentPet.name }}
            </span>
          </div>

          <div class="space-y-5">
            <PetSwitcher
              v-if="petStore.hasMultiplePets"
              :pets="petStore.pets"
              :current-pet-id="petStore.currentPet.id"
              @switch="handleSwitchPet"
            />
            <EightCharDisplay :pet="petStore.currentPet" />
            <ElementDisplay
              :main-element="petStore.currentPet.mainElement as ElementType"
              :distribution="petStore.personality?.elementTraits"
            />
            <PersonalityRadar
              v-if="petStore.personality"
              :personality="petStore.personality.personality"
            />
            <GrowthInfo
              v-if="petStore.personality"
              :level="petStore.personality.level"
              :experience="petStore.personality.experience"
              :next-level-exp="petStore.personality?.nextLevelExp"
            />
          </div>
        </template>
        <div v-else class="text-center text-text-white-tertiary text-sm py-8">
          请先创建一个AI宠物
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch, nextTick } from 'vue'
import { useChatStore } from '../stores/chat'
import { usePetStore } from '../stores/pet'
import { sendMessage } from '../api/conversation'
import type { Conversation, ElementType } from '../types'
import ConversationList from '../components/chat/ConversationList.vue'
import MessageBubble from '../components/chat/MessageBubble.vue'
import MessageInput from '../components/chat/MessageInput.vue'
import EightCharDisplay from '../components/chat/EightCharDisplay.vue'
import ElementDisplay from '../components/chat/ElementDisplay.vue'
import PersonalityRadar from '../components/chat/PersonalityRadar.vue'
import GrowthInfo from '../components/chat/GrowthInfo.vue'
import PetSwitcher from '../components/chat/PetSwitcher.vue'

const MAX_MESSAGE_LENGTH = 4000

const chatStore = useChatStore()
const petStore = usePetStore()
const messagesRef = ref<HTMLDivElement>()
const sending = ref(false)

const elementColorClassMap: Record<ElementType, string> = {
  metal: 'bg-element-metal', wood: 'bg-element-wood', water: 'bg-element-water',
  fire: 'bg-element-fire', earth: 'bg-element-earth',
}

function elementColorClass(e: ElementType): string {
  return elementColorClassMap[e]
}

const petList = computed(() => petStore.pets.map((p) => ({ id: p.id, name: p.name })))

onMounted(async () => {
  await petStore.fetchPets()
  if (petStore.currentPet) {
    await petStore.fetchPersonality(petStore.currentPet.id)
  }
  await chatStore.fetchConversations()
})

watch(() => petStore.currentPet, (pet) => {
  if (pet) {
    petStore.fetchPersonality(pet.id)
  }
})

function scrollToBottom() {
  nextTick(() => {
    if (messagesRef.value) {
      messagesRef.value.scrollTop = messagesRef.value.scrollHeight
    }
  })
}

async function handleSelectConversation(conv: Conversation) {
  chatStore.selectConversation(conv)
  await chatStore.fetchMessages(conv.id)
  scrollToBottom()
}

async function handleCreateConversation() {
  if (!petStore.currentPet) return
  await chatStore.createNew(petStore.currentPet.id)
}

async function handleDeleteConversation(id: string) {
  if (!confirm('确定要删除这个对话吗？')) return
  await chatStore.remove(id)
}

async function handleSend(content: string) {
  if (!chatStore.currentConversation || sending.value) return
  if (content.length > MAX_MESSAGE_LENGTH) return

  const messageId = crypto.randomUUID()
  chatStore.addMessage({
    id: messageId,
    conversationId: chatStore.currentConversation.id,
    role: 1,
    content,
    emotionAnalysis: null,
    tokensUsed: null,
    createdAt: new Date().toISOString(),
  })
  scrollToBottom()

  sending.value = true
  try {
    const res = await sendMessage(chatStore.currentConversation.id, {
      content,
      messageId,
    })
    chatStore.addMessage({
      id: String(res.data.aiMessageId),
      conversationId: chatStore.currentConversation.id,
      role: 2,
      content: res.data.aiContent,
      emotionAnalysis: null,
      tokensUsed: null,
      createdAt: res.data.createdAt,
    })
    scrollToBottom()
    if (petStore.currentPet) {
      await petStore.fetchPersonality(petStore.currentPet.id)
    }
  } catch (error) {
    chatStore.removeMessage(messageId)
    alert(error instanceof Error ? error.message : '消息发送失败，请重试')
  } finally {
    sending.value = false
  }
}

function handleScroll() {
  if (!messagesRef.value || !chatStore.hasMore || chatStore.loadingMore) return
  if (messagesRef.value.scrollTop < 50 && chatStore.currentConversation) {
    chatStore.loadMore(chatStore.currentConversation.id)
  }
}

function loadMore() {
  if (chatStore.currentConversation) {
    chatStore.loadMore(chatStore.currentConversation.id)
  }
}

async function handleSwitchPet(petId: string) {
  const pet = petStore.pets.find((p) => p.id === petId)
  if (pet) {
    petStore.selectPet(pet)
  }
}
</script>
