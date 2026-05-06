import request from './request'
import type { ApiResponse, User } from '../types'

export function getCurrentUser(): Promise<ApiResponse<User>> {
  return request.get('/users/me')
}

export function updateCurrentUser(data: Partial<Pick<User, 'nickname' | 'avatarUrl' | 'birthDate' | 'gender'>>): Promise<ApiResponse<User>> {
  return request.put('/users/me', data)
}
