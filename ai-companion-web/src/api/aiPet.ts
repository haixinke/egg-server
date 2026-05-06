import request from './request'
import type { ApiResponse, AiPet, PersonalityDetail } from '../types'

export function createPet(data: { name: string; birthDatetime: string }): Promise<ApiResponse<AiPet>> {
  return request.post('/ai-pets', data)
}

export function getMyPets(): Promise<ApiResponse<AiPet[]>> {
  return request.get('/ai-pets/mine')
}

export function getPetPersonality(petId: string): Promise<ApiResponse<PersonalityDetail>> {
  return request.get(`/ai-pets/${petId}/personality`)
}
