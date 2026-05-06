import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { Conversation, Message } from '../types'
import { getConversations, createConversation, deleteConversation, renameConversation, getMessages } from '../api/conversation'

export const useChatStore = defineStore('chat', () => {
  const conversations = ref<Conversation[]>([])
  const currentConversation = ref<Conversation | null>(null)
  const messages = ref<Message[]>([])
  const loading = ref(false)
  const loadingMore = ref(false)
  const hasMore = ref(false)
  const currentPage = ref(1)

  async function fetchConversations() {
    loading.value = true
    try {
      const res = await getConversations()
      const data = res.data as Conversation[] | { records: Conversation[] }
      conversations.value = Array.isArray(data) ? data : (data?.records ?? [])
    } catch {
      conversations.value = []
    } finally {
      loading.value = false
    }
  }

  async function createNew(petId: string, title?: string) {
    const res = await createConversation({ aiPetId: petId, title })
    conversations.value = [res.data, ...conversations.value]
    currentConversation.value = res.data
    messages.value = []
    return res.data
  }

  async function remove(id: string) {
    await deleteConversation(id)
    conversations.value = conversations.value.filter((c) => c.id !== id)
    if (currentConversation.value?.id === id) {
      currentConversation.value = null
      messages.value = []
    }
  }

  async function rename(id: string, title: string) {
    await renameConversation(id, title)
    conversations.value = conversations.value.map((c) =>
      c.id === id ? { ...c, title } : c,
    )
  }

  async function fetchMessages(conversationId: string) {
    const res = await getMessages(conversationId)
    const data = res.data as Message[] | { records: Message[]; page: number; total: number; size: number }
    if (Array.isArray(data)) {
      messages.value = data.reverse()
    } else {
      messages.value = data.records.reverse()
      hasMore.value = data.page < Math.ceil(data.total / data.size)
      currentPage.value = data.page
    }
  }

  async function loadMore(conversationId: string) {
    if (!hasMore.value || loadingMore.value) return
    loadingMore.value = true
    try {
      const nextPage = currentPage.value + 1
      const res = await getMessages(conversationId, nextPage)
      const data = res.data as Message[] | { records: Message[]; page: number; total: number; size: number }
      if (Array.isArray(data)) {
        messages.value = [...data.reverse(), ...messages.value]
      } else {
        messages.value = [...data.records.reverse(), ...messages.value]
        hasMore.value = nextPage < Math.ceil(data.total / data.size)
        currentPage.value = nextPage
      }
    } finally {
      loadingMore.value = false
    }
  }

  function selectConversation(conv: Conversation) {
    currentConversation.value = conv
  }

  function addMessage(message: Message) {
    messages.value = [...messages.value, message]
  }

  function removeMessage(messageId: string) {
    messages.value = messages.value.filter((m) => m.id !== messageId)
  }

  return {
    conversations, currentConversation, messages,
    loading, loadingMore, hasMore,
    fetchConversations, createNew, remove, rename, fetchMessages, loadMore,
    selectConversation, addMessage, removeMessage,
  }
})
