import axios from 'axios'
import router from '../router'
import type { useAuthStore as UseAuthStoreType } from '../stores/auth'

let authStore: ReturnType<typeof UseAuthStoreType> | null = null

export function setupRequestInterceptors(getAuthStore: () => ReturnType<typeof UseAuthStoreType>) {
  authStore = getAuthStore()
}

const request = axios.create({
  baseURL: '/api/v1',
  timeout: 15000,
})

request.interceptors.request.use((config) => {
  if (authStore?.token) {
    config.headers.Authorization = `Bearer ${authStore.token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => response.data,
  (error) => {
    if (error.response?.status === 401) {
      authStore?.clearToken()
      router.push('/login')
      return Promise.reject(error)
    }

    const code = error.response?.data?.code
    const message = code ? getFriendlyMessage(code) : '请求失败，请稍后重试'
    return Promise.reject(new Error(message))
  },
)

function getFriendlyMessage(code: number): string {
  const map: Record<number, string> = {
    4001: '消息不能为空',
    4002: '消息过长',
    4003: '对话不存在',
    4004: 'AI宠物不存在',
    4005: '消息重复发送',
    4101: '登录已过期，请重新登录',
    4102: '无效的刷新令牌',
    4201: '操作过于频繁，请稍后重试',
    5001: 'AI服务暂时不可用',
    5002: '向量服务暂时不可用',
    5003: '内容审核未通过',
  }
  return map[code] || '请求失败，请稍后重试'
}

export default request
