import request from './request'
import type { ApiResponse, Memory, MemoryGraph } from '../types'

export function listMemories(
  petId: string,
  params?: { memory_type?: string },
): Promise<ApiResponse<Memory[]>> {
  return request.get(`/ai-pets/${petId}/memories`, { params })
}

export function searchMemories(
  petId: string,
  query: string,
  params?: { memory_type?: string; page?: number; size?: number },
): Promise<ApiResponse<Memory[]>> {
  return request.get(`/ai-pets/${petId}/memories/search`, { params: { query, ...params } })
}

export function getMemoryGraph(petId: string): Promise<ApiResponse<MemoryGraph>> {
  return request.get(`/ai-pets/${petId}/memories/graph`)
}

export function addMemory(
  petId: string,
  data: { memory_type: string; subject: string; content: string; importance: number },
): Promise<ApiResponse<Memory>> {
  return request.post(`/ai-pets/${petId}/memories`, data)
}
