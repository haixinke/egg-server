import request from './request'
import type { ApiResponse } from '../types'

export interface LoginResponseData {
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresIn: number
  userId: number
  aiPetId: number | null
  newUser: boolean
  hasAiPet: boolean
}

export function login(username: string, password: string): Promise<ApiResponse<LoginResponseData>> {
  return request.post('/auth/web-login', { username, password })
}

export function register(username: string, password: string): Promise<ApiResponse<LoginResponseData>> {
  return request.post('/auth/register', { username, password })
}

export function logout(): Promise<ApiResponse<null>> {
  return request.post('/auth/logout')
}
