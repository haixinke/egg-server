import request from './request'
import type { ApiResponse, Conversation, Message, PaginatedData } from '../types'

export function createConversation(data: { aiPetId: number | string; title?: string }): Promise<ApiResponse<Conversation>> {
  return request.post('/conversations', data)
}

export function getConversations(page = 1, size = 20): Promise<ApiResponse<PaginatedData<Conversation>>> {
  return request.get('/conversations', { params: { page, size } })
}

export function getConversation(id: string): Promise<ApiResponse<Conversation>> {
  return request.get(`/conversations/${id}`)
}

export function deleteConversation(id: string): Promise<ApiResponse<null>> {
  return request.delete(`/conversations/${id}`)
}

export function renameConversation(id: string, title: string): Promise<ApiResponse<null>> {
  return request.put(`/conversations/${id}/title`, { title })
}

export function getMessages(conversationId: string, page = 1, size = 50): Promise<ApiResponse<PaginatedData<Message>>> {
  return request.get(`/conversations/${conversationId}/messages`, { params: { page, size } })
}

export interface SendMessageResponse {
  userMessageId: number
  aiMessageId: number
  aiContent: string
  createdAt: string
}

export function sendMessage(conversationId: string, data: { content: string; messageId: string }): Promise<ApiResponse<SendMessageResponse>> {
  return request.post(`/conversations/${conversationId}/messages`, data, { timeout: 60000 })
}
