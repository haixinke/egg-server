import request from './request'
import type { ApiResponse, PaginatedData, Knowledge } from '../types'

export function getKnowledgeList(page = 1, size = 20): Promise<ApiResponse<PaginatedData<Knowledge>>> {
  return request.get('/knowledge', { params: { page, size } })
}

export function searchKnowledge(query: string, page = 1, size = 20): Promise<ApiResponse<PaginatedData<Knowledge>>> {
  return request.get('/knowledge', { params: { query, page, size } })
}

export function createKnowledge(data: { title: string; category: string; content: string }): Promise<ApiResponse<Knowledge>> {
  return request.post('/knowledge', data)
}

export function updateKnowledge(id: string, data: { title: string; category: string; content: string }): Promise<ApiResponse<Knowledge>> {
  return request.put(`/knowledge/${id}`, data)
}

export function deleteKnowledge(id: string): Promise<ApiResponse<null>> {
  return request.delete(`/knowledge/${id}`)
}
