# 微信小程序实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**目标:** 构建微信小程序 ai-companion-mini，对接后端 REST API，提供 AI 宠物聊天、性格展示、情绪追踪、记忆浏览功能。

**架构:** 微信原生小程序 + TypeScript，无第三方框架。上下分层布局，TabBar 切换聊天页和记忆页。静默登录，wx.request 封装统一处理 token 注入和自动刷新。

**技术栈:** TypeScript、微信原生小程序、WXML/WXSS

---

## 文件清单

### 创建的文件

| 文件 | 职责 |
|------|------|
| `ai-companion-mini/project.config.json` | 项目配置（appid、云托管设置） |
| `ai-companion-mini/tsconfig.json` | TypeScript 编译配置 |
| `ai-companion-mini/app.json` | 全局配置（页面路由、TabBar、窗口样式） |
| `ai-companion-mini/app.ts` | 入口文件：静默登录、初始化逻辑 |
| `ai-companion-mini/app.wxss` | 全局样式：设计系统变量、基础样式 |
| `ai-companion-mini/sitemap.json` | 站点地图 |
| `ai-companion-mini/utils/config.ts` | 环境配置：API 地址切换 |
| `ai-companion-mini/utils/auth.ts` | Token 管理：存储、过期检查、刷新 |
| `ai-companion-mini/utils/request.ts` | 请求封装：token 注入、自动刷新、错误处理 |
| `ai-companion-mini/types/index.ts` | TypeScript 接口定义，对应后端 DTO |
| `ai-companion-mini/components/pet-avatar/pet-avatar.ts` | 宠物头像组件逻辑 |
| `ai-companion-mini/components/pet-avatar/pet-avatar.json` | 宠物头像组件配置 |
| `ai-companion-mini/components/pet-avatar/pet-avatar.wxml` | 宠物头像组件模板 |
| `ai-companion-mini/components/pet-avatar/pet-avatar.wxss` | 宠物头像组件样式 |
| `ai-companion-mini/components/chat-bubble/chat-bubble.ts` | 聊天气泡组件逻辑 |
| `ai-companion-mini/components/chat-bubble/chat-bubble.json` | 聊天气泡组件配置 |
| `ai-companion-mini/components/chat-bubble/chat-bubble.wxml` | 聊天气泡组件模板 |
| `ai-companion-mini/components/chat-bubble/chat-bubble.wxss` | 聊天气泡组件样式 |
| `ai-companion-mini/pages/create-pet/create-pet.ts` | 创建宠物页逻辑 |
| `ai-companion-mini/pages/create-pet/create-pet.json` | 创建宠物页配置 |
| `ai-companion-mini/pages/create-pet/create-pet.wxml` | 创建宠物页模板 |
| `ai-companion-mini/pages/create-pet/create-pet.wxss` | 创建宠物页样式 |
| `ai-companion-mini/pages/chat/chat.ts` | 聊天页逻辑 |
| `ai-companion-mini/pages/chat/chat.json` | 聊天页配置 |
| `ai-companion-mini/pages/chat/chat.wxml` | 聊天页模板 |
| `ai-companion-mini/pages/chat/chat.wxss` | 聊天页样式 |
| `ai-companion-mini/pages/memory/memory.ts` | 记忆页逻辑 |
| `ai-companion-mini/pages/memory/memory.json` | 记忆页配置 |
| `ai-companion-mini/pages/memory/memory.wxml` | 记忆页模板 |
| `ai-companion-mini/pages/memory/memory.wxss` | 记忆页样式 |

---

## Task 1: 项目初始化

**Files:**
- Create: `ai-companion-mini/project.config.json`
- Create: `ai-companion-mini/tsconfig.json`
- Create: `ai-companion-mini/app.json`
- Create: `ai-companion-mini/sitemap.json`

- [ ] **Step 1: 创建 project.config.json**

```json
{
  "miniprogramRoot": "./",
  "projectname": "ai-companion-mini",
  "description": "AI情感陪伴小程序",
  "appid": "wx0000000000000000",
  "setting": {
    "urlCheck": false,
    "es6": true,
    "enhance": true,
    "postcss": true,
    "preloadBackgroundData": false,
    "minified": true,
    "newFeature": true,
    "autoAudits": false,
    "coverView": true,
    "showShadowRootInWxmlPanel": true,
    "scopeDataCheck": false,
    "checkInvalidKey": true,
    "checkSiteMap": true,
    "uploadWithSourceMap": true,
    "babelSetting": {
      "ignore": [],
      "disablePlugins": [],
      "outputPath": ""
    },
    "condition": false
  },
  "compileType": "miniprogram",
  "libVersion": "3.7.1",
  "srcMiniprogramRoot": "./",
  "packOptions": {
    "ignore": [],
    "include": []
  },
  "condition": {}
}
```

- [ ] **Step 2: 创建 tsconfig.json**

```json
{
  "compilerOptions": {
    "target": "es2017",
    "module": "commonjs",
    "strict": true,
    "esModuleInterop": true,
    "skipLibCheck": true,
    "forceConsistentCasingInFileNames": true,
    "noEmit": true,
    "baseUrl": ".",
    "paths": {
      "@utils/*": ["utils/*"],
      "@types/*": ["types/*"],
      "@components/*": ["components/*"]
    },
    "types": ["miniprogram-api-typings"]
  },
  "include": ["**/*.ts"],
  "exclude": ["node_modules"]
}
```

- [ ] **Step 3: 创建 app.json**

```json
{
  "pages": [
    "pages/chat/chat",
    "pages/memory/memory",
    "pages/create-pet/create-pet"
  ],
  "window": {
    "backgroundTextStyle": "light",
    "navigationBarBackgroundColor": "#FFFFFF",
    "navigationBarTitleText": "AI伙伴",
    "navigationBarTextStyle": "black",
    "backgroundColor": "#F7F8FC"
  },
  "tabBar": {
    "color": "#8E8EA0",
    "selectedColor": "#6C9BFF",
    "backgroundColor": "#FFFFFF",
    "borderStyle": "white",
    "list": [
      {
        "pagePath": "pages/chat/chat",
        "text": "聊天"
      },
      {
        "pagePath": "pages/memory/memory",
        "text": "记忆"
      }
    ]
  },
  "style": "v2",
  "sitemapLocation": "sitemap.json",
  "lazyCodeLoading": "requiredComponents"
}
```

- [ ] **Step 4: 创建 sitemap.json**

```json
{
  "desc": "关于本文件的更多信息，请参考文档",
  "rules": [
    {
      "action": "allow",
      "page": "*"
    }
  ]
}
```

- [ ] **Step 5: 验证项目结构**

用微信开发者工具打开 `ai-companion-mini/` 目录（需要先替换 appid 为真实值），确认项目可以正常加载（会报错 app.ts 不存在，这是预期的）。

- [ ] **Step 6: Commit**

```bash
git add ai-companion-mini/
git commit -m "feat(mini): 初始化微信小程序项目结构和配置"
```

---

## Task 2: TypeScript 类型定义

**Files:**
- Create: `ai-companion-mini/types/index.ts`

- [ ] **Step 1: 创建 types/index.ts**

根据后端 DTO 定义 TypeScript 接口：

```typescript
/** 统一 API 响应格式 */
interface ApiResponse<T> {
  code: number
  message: string
  data: T
  timestamp: string
}

/** 登录响应 */
interface LoginResponse {
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresIn: number
  userId: number
  aiPetId: number | null
  newUser: boolean
  hasAiPet: boolean
}

/** 消息响应 */
interface MessageResponse {
  id: number
  conversationId: number
  role: number  // 1-用户 2-AI
  content: string
  emotionScore: number | null
  emotionType: string | null
  createdAt: string
}

/** 发送消息请求 */
interface SendMessageRequest {
  content: string
  messageId: string
}

/** 发送消息响应 */
interface SendMessageResponse {
  userMessageId: number
  aiMessageId: number
  aiContent: string
  createdAt: string
}

/** 对话列表项 */
interface ConversationResponse {
  id: number
  aiPetId: number
  title: string
  messageCount: number
  lastMessageAt: string
  createdAt: string
  updatedAt: string
}

/** 对话详情 */
interface ConversationDetailResponse {
  id: number
  userId: number
  aiPetId: number
  title: string
  messageCount: number
  lastMessageAt: string
  createdAt: string
  updatedAt: string
}

/** 性格参数 */
interface Personality {
  rationality: number  // 0-1
  empathy: number      // 0-1
  humor: number        // 0-1
}

/** AI宠物信息 */
interface AiPetInfoResponse {
  id: number
  name: string
  birthDatetime: string
  eightChar: string
  mainElement: string
  mainElementDescription: string
  personality: Personality
  level: number
  experience: number
  nextLevelExperience: number
  createdAt: string
}

/** 创建宠物请求 */
interface CreateAiPetRequest {
  name: string
  birthDatetime: string
  autoCalculateEightChar?: boolean
}

/** 记忆类型 */
type MemoryType = 'fact' | 'emotion' | 'event'

/** 情绪类型 */
type EmotionType = 'happy' | 'sad' | 'angry' | 'lonely' | 'anxious' | 'grateful' | 'confused' | 'excited' | 'neutral'

/** 情绪分析结果 */
interface EmotionAnalysis {
  emotionType: EmotionType
  emotionScore: number
  confidence: number
  reason: string
  analyzerType: string
}

/** 情绪配色映射 */
const EMOTION_COLORS: Record<EmotionType, string> = {
  happy: '#FFB74D',
  sad: '#B0BEC5',
  angry: '#EF5350',
  lonely: '#90A4AE',
  anxious: '#FF8A65',
  grateful: '#AED581',
  confused: '#CE93D8',
  excited: '#FF7043',
  neutral: '#6C9BFF',
}

/** 情绪中文映射 */
const EMOTION_LABELS: Record<EmotionType, string> = {
  happy: '开心',
  sad: '难过',
  angry: '生气',
  lonely: '孤独',
  anxious: '焦虑',
  grateful: '感恩',
  confused: '困惑',
  excited: '兴奋',
  neutral: '平静',
}

/** 五行配色映射 */
const ELEMENT_COLORS: Record<string, string> = {
  '金': '#FFD54F',
  '木': '#81C784',
  '水': '#64B5F6',
  '火': '#FF8A65',
  '土': '#A1887F',
}

export {
  ApiResponse,
  LoginResponse,
  MessageResponse,
  SendMessageRequest,
  SendMessageResponse,
  ConversationResponse,
  ConversationDetailResponse,
  Personality,
  AiPetInfoResponse,
  CreateAiPetRequest,
  MemoryType,
  EmotionType,
  EmotionAnalysis,
  EMOTION_COLORS,
  EMOTION_LABELS,
  ELEMENT_COLORS,
}
```

- [ ] **Step 2: Commit**

```bash
git add ai-companion-mini/types/index.ts
git commit -m "feat(mini): 添加 TypeScript 类型定义，对应后端 DTO"
```

---

## Task 3: 环境配置模块

**Files:**
- Create: `ai-companion-mini/utils/config.ts`

- [ ] **Step 1: 创建 utils/config.ts**

```typescript
interface EnvConfig {
  baseUrl: string
}

const configs: Record<string, EnvConfig> = {
  develop: {
    baseUrl: 'http://localhost:8080/api/v1',
  },
  trial: {
    baseUrl: 'https://xxx.ap-shanghai.tencentyun.com/api/v1',
  },
  release: {
    baseUrl: 'http://internal-service:8080/api/v1',
  },
}

function getEnvConfig(): EnvConfig {
  // @ts-ignore — __wxConfig 是微信小程序全局变量
  const envVersion = typeof __wxConfig !== 'undefined' ? __wxConfig.envVersion : 'develop'
  return configs[envVersion] || configs.develop
}

const config = getEnvConfig()

export { config }
```

- [ ] **Step 2: Commit**

```bash
git add ai-companion-mini/utils/config.ts
git commit -m "feat(mini): 添加环境配置模块，支持开发/体验/生产三环境切换"
```

---

## Task 4: Token 管理模块

**Files:**
- Create: `ai-companion-mini/utils/auth.ts`

- [ ] **Step 1: 创建 utils/auth.ts**

```typescript
const STORAGE_KEYS = {
  ACCESS_TOKEN: 'access_token',
  REFRESH_TOKEN: 'refresh_token',
  TOKEN_EXPIRES_AT: 'token_expires_at',
  USER_ID: 'user_id',
  AI_PET_ID: 'ai_pet_id',
}

/** 保存登录信息 */
function setToken(accessToken: string, refreshToken: string, expiresIn: number, userId: number, aiPetId: number | null): void {
  const expiresAt = Date.now() + expiresIn * 1000
  wx.setStorageSync(STORAGE_KEYS.ACCESS_TOKEN, accessToken)
  wx.setStorageSync(STORAGE_KEYS.REFRESH_TOKEN, refreshToken)
  wx.setStorageSync(STORAGE_KEYS.TOKEN_EXPIRES_AT, expiresAt)
  wx.setStorageSync(STORAGE_KEYS.USER_ID, userId)
  if (aiPetId) {
    wx.setStorageSync(STORAGE_KEYS.AI_PET_ID, aiPetId)
  }
}

/** 获取 access token */
function getAccessToken(): string {
  return wx.getStorageSync(STORAGE_KEYS.ACCESS_TOKEN) || ''
}

/** 获取 refresh token */
function getRefreshToken(): string {
  return wx.getStorageSync(STORAGE_KEYS.REFRESH_TOKEN) || ''
}

/** 获取用户ID */
function getUserId(): number {
  return wx.getStorageSync(STORAGE_KEYS.USER_ID) || 0
}

/** 获取 AI 宠物 ID */
function getAiPetId(): number {
  return wx.getStorageSync(STORAGE_KEYS.AI_PET_ID) || 0
}

/** 检查 token 是否过期（提前5分钟判定过期） */
function isTokenExpired(): boolean {
  const expiresAt = wx.getStorageSync(STORAGE_KEYS.TOKEN_EXPIRES_AT)
  if (!expiresAt) return true
  return Date.now() >= expiresAt - 5 * 60 * 1000
}

/** 是否已登录（有 token 且未过期） */
function isLoggedIn(): boolean {
  return !!getAccessToken() && !isTokenExpired()
}

/** 清除所有认证信息 */
function clearAuth(): void {
  wx.removeStorageSync(STORAGE_KEYS.ACCESS_TOKEN)
  wx.removeStorageSync(STORAGE_KEYS.REFRESH_TOKEN)
  wx.removeStorageSync(STORAGE_KEYS.TOKEN_EXPIRES_AT)
  wx.removeStorageSync(STORAGE_KEYS.USER_ID)
  wx.removeStorageSync(STORAGE_KEYS.AI_PET_ID)
}

export {
  setToken,
  getAccessToken,
  getRefreshToken,
  getUserId,
  getAiPetId,
  isTokenExpired,
  isLoggedIn,
  clearAuth,
  STORAGE_KEYS,
}
```

- [ ] **Step 2: Commit**

```bash
git add ai-companion-mini/utils/auth.ts
git commit -m "feat(mini): 添加 Token 管理模块，支持存储/过期检查/清除"
```

---

## Task 5: 请求封装模块

**Files:**
- Create: `ai-companion-mini/utils/request.ts`

- [ ] **Step 1: 创建 utils/request.ts**

```typescript
import { config } from './config'
import { getAccessToken, getRefreshToken, setToken, clearAuth, isLoggedIn } from './auth'
import type { ApiResponse } from '../types/index'

interface RequestOptions {
  url: string
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  data?: Record<string, unknown>
  header?: Record<string, string>
  showLoading?: boolean
  showError?: boolean
}

let isRefreshing = false
let pendingRequests: Array<() => void> = []

/** 静默刷新 token */
async function refreshAccessToken(): Promise<boolean> {
  const refreshToken = getRefreshToken()
  if (!refreshToken) return false

  try {
    const res = await new Promise<ApiResponse<{
      accessToken: string
      refreshToken: string
      expiresIn: number
      userId: number
    }>>((resolve, reject) => {
      wx.request({
        url: `${config.baseUrl}/auth/refresh`,
        method: 'POST',
        data: { refreshToken },
        header: { 'Content-Type': 'application/json' },
        success: (res) => resolve(res.data as ApiResponse<any>),
        fail: reject,
      })
    })

    if (res.code === 200 && res.data) {
      setToken(res.data.accessToken, res.data.refreshToken, res.data.expiresIn, res.data.userId, null)
      return true
    }
    return false
  } catch {
    return false
  }
}

/** 处理等待中的请求队列 */
function processPendingRequests(): void {
  pendingRequests.forEach(cb => cb())
  pendingRequests = []
}

/** 核心请求方法 */
async function request<T = unknown>(options: RequestOptions): Promise<ApiResponse<T>> {
  const { url, method = 'GET', data, header = {}, showLoading = false, showError = true } = options

  if (showLoading) {
    wx.showLoading({ title: '加载中...', mask: true })
  }

  try {
    const response = await doRequest<T>(url, method, data, header)

    if (response.code === 200) {
      return response
    }

    // token 过期，尝试刷新
    if (response.code === 4002 && !isRefreshing) {
      isRefreshing = true
      const refreshed = await refreshAccessToken()
      isRefreshing = false

      if (refreshed) {
        processPendingRequests()
        return doRequest<T>(url, method, data, header)
      } else {
        clearAuth()
        // 触发重新登录
        wx.navigateTo({ url: '/pages/create-pet/create-pet' })
        return response
      }
    }

    // token 过期，正在刷新中，排队等待
    if (response.code === 4002 && isRefreshing) {
      return new Promise((resolve) => {
        pendingRequests.push(() => {
          resolve(doRequest<T>(url, method, data, header))
        })
      })
    }

    if (showError) {
      wx.showToast({ title: response.message || '请求失败', icon: 'none', duration: 2000 })
    }

    return response
  } catch (error: any) {
    if (showError) {
      wx.showToast({ title: '网络连接失败', icon: 'none', duration: 2000 })
    }
    return {
      code: -1,
      message: '网络连接失败',
      data: null as unknown as T,
      timestamp: new Date().toISOString(),
    }
  } finally {
    if (showLoading) {
      wx.hideLoading()
    }
  }
}

/** 执行实际请求 */
function doRequest<T>(
  url: string,
  method: string,
  data: Record<string, unknown> | undefined,
  header: Record<string, string>
): Promise<ApiResponse<T>> {
  return new Promise((resolve, reject) => {
    const headers: Record<string, string> = {
      'Content-Type': 'application/json',
      ...header,
    }

    if (isLoggedIn()) {
      headers['Authorization'] = `Bearer ${getAccessToken()}`
    }

    wx.request({
      url: `${config.baseUrl}${url}`,
      method: method as any,
      data,
      header: headers,
      timeout: 15000,
      success: (res) => {
        resolve(res.data as ApiResponse<T>)
      },
      fail: (err) => {
        reject(err)
      },
    })
  })
}

/** GET 请求快捷方法 */
function get<T = unknown>(url: string, data?: Record<string, unknown>): Promise<ApiResponse<T>> {
  return request<T>({ url, method: 'GET', data })
}

/** POST 请求快捷方法 */
function post<T = unknown>(url: string, data?: Record<string, unknown>): Promise<ApiResponse<T>> {
  return request<T>({ url, method: 'POST', data })
}

/** PUT 请求快捷方法 */
function put<T = unknown>(url: string, data?: Record<string, unknown>): Promise<ApiResponse<T>> {
  return request<T>({ url, method: 'PUT', data })
}

export { request, get, post, put }
```

- [ ] **Step 2: Commit**

```bash
git add ai-companion-mini/utils/request.ts
git commit -m "feat(mini): 添加请求封装模块，支持 token 注入和自动刷新"
```

---

## Task 6: 全局样式 & 应用入口

**Files:**
- Create: `ai-companion-mini/app.wxss`
- Create: `ai-companion-mini/app.ts`

- [ ] **Step 1: 创建 app.wxss — 全局样式**

```css
/* ===== 设计系统变量 ===== */
page {
  --color-primary: #6C9BFF;
  --color-secondary: #FFB74D;
  --color-accent: #A78BFA;
  --color-page-bg: #F7F8FC;
  --color-card-bg: #FFFFFF;
  --color-chat-bg: #F0F2F8;
  --color-title: #1A1A2E;
  --color-body: #4A4A6A;
  --color-subtitle: #8E8EA0;
  --color-border: #E8EAF0;

  --radius-card: 16rpx;
  --radius-button: 44rpx;
  --radius-bubble: 20rpx;
  --shadow-card: 0 4rpx 12rpx rgba(0, 0, 0, 0.06);

  --font-title: 600 34rpx/1.4 -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
  --font-body: 400 28rpx/1.6 -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
  --font-caption: 400 24rpx/1.4 -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;

  background-color: var(--color-page-bg);
  color: var(--color-body);
  font: var(--font-body);
}

/* ===== 通用样式 ===== */
.container {
  padding: 32rpx;
}

.card {
  background-color: var(--color-card-bg);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-card);
  padding: 32rpx;
  margin-bottom: 24rpx;
}

.btn-primary {
  background: linear-gradient(135deg, var(--color-primary), var(--color-accent));
  color: #FFFFFF;
  border-radius: var(--radius-button);
  text-align: center;
  padding: 24rpx 0;
  font-size: 30rpx;
  font-weight: 600;
  line-height: 1;
  border: none;
}

.btn-primary::after {
  border: none;
}

.btn-primary:active {
  opacity: 0.85;
}

.section-title {
  font: var(--font-title);
  color: var(--color-title);
  margin-bottom: 24rpx;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 120rpx 0;
  color: var(--color-subtitle);
  font: var(--font-caption);
}

/* ===== 进度条 ===== */
.progress-bar {
  width: 100%;
  height: 12rpx;
  background-color: var(--color-border);
  border-radius: 6rpx;
  overflow: hidden;
}

.progress-bar__fill {
  height: 100%;
  border-radius: 6rpx;
  transition: width 0.6s ease, background-color 0.6s ease;
}

/* ===== 标签 ===== */
.tag {
  display: inline-flex;
  align-items: center;
  padding: 4rpx 16rpx;
  border-radius: 8rpx;
  font-size: 22rpx;
  color: var(--color-body);
  background-color: var(--color-page-bg);
}

/* ===== 隐藏滚动条 ===== */
::-webkit-scrollbar {
  display: none;
}
```

- [ ] **Step 2: 创建 app.ts — 静默登录入口**

```typescript
import { getAccessToken, setToken, isLoggedIn, getUserId, getAiPetId } from './utils/auth'
import { post, get } from './utils/request'
import type { ApiResponse, LoginResponse, AiPetInfoResponse } from './types/index'

App({
  globalData: {
    userInfo: null as Record<string, unknown> | null,
    petInfo: null as AiPetInfoResponse | null,
  },

  onLaunch() {
    this.silentLogin()
  },

  /** 静默登录 */
  async silentLogin() {
    // 已登录，验证 token 有效性
    if (isLoggedIn()) {
      const valid = await this.verifyToken()
      if (valid) return
    }

    // 未登录或 token 无效，执行登录
    await this.doLogin()
  },

  /** 验证当前 token 是否有效 */
  async verifyToken(): Promise<boolean> {
    try {
      const res = await get<any>('/users/me')
      return res.code === 200
    } catch {
      return false
    }
  },

  /** 执行微信静默登录 */
  async doLogin() {
    try {
      // 获取微信登录 code
      const loginRes = await new Promise<WechatMiniprogram.LoginSuccessCallbackResult>((resolve, reject) => {
        wx.login({ success: resolve, fail: reject })
      })

      // 调用后端登录接口
      const res = await post<LoginResponse>('/auth/wx-mini-login', {
        code: loginRes.code,
      })

      if (res.code !== 200 || !res.data) {
        console.error('登录失败:', res.message)
        wx.showToast({ title: '登录失败，请重试', icon: 'none' })
        return
      }

      const { accessToken, refreshToken, expiresIn, userId, aiPetId, hasAiPet } = res.data
      setToken(accessToken, refreshToken, expiresIn, userId, aiPetId)

      if (!hasAiPet) {
        // 无宠物，跳转创建页
        wx.redirectTo({ url: '/pages/create-pet/create-pet' })
      }
    } catch (err) {
      console.error('登录异常:', err)
      wx.showToast({ title: '网络异常，正在重试', icon: 'none' })
      // 3秒后重试
      setTimeout(() => this.doLogin(), 3000)
    }
  },

  /** 获取宠物信息并缓存到 globalData */
  async loadPetInfo(): Promise<AiPetInfoResponse | null> {
    const aiPetId = getAiPetId()
    if (!aiPetId) return null

    try {
      const res = await get<AiPetInfoResponse>(`/ai-pets/${aiPetId}/personality`)
      if (res.code === 200 && res.data) {
        this.globalData.petInfo = res.data
        return res.data
      }
    } catch (err) {
      console.error('获取宠物信息失败:', err)
    }
    return null
  },
})
```

- [ ] **Step 3: 验证**

在微信开发者工具中打开项目，确认：
1. 小程序启动后自动调用 `wx.login()` 并请求后端
2. 如果后端未启动，显示"网络异常，正在重试"toast

- [ ] **Step 4: Commit**

```bash
git add ai-companion-mini/app.ts ai-companion-mini/app.wxss
git commit -m "feat(mini): 添加全局样式和静默登录入口"
```

---

## Task 7: 宠物头像组件

**Files:**
- Create: `ai-companion-mini/components/pet-avatar/pet-avatar.json`
- Create: `ai-companion-mini/components/pet-avatar/pet-avatar.ts`
- Create: `ai-companion-mini/components/pet-avatar/pet-avatar.wxml`
- Create: `ai-companion-mini/components/pet-avatar/pet-avatar.wxss`

- [ ] **Step 1: 创建组件配置 pet-avatar.json**

```json
{
  "component": true,
  "usingComponents": {}
}
```

- [ ] **Step 2: 创建组件逻辑 pet-avatar.ts**

```typescript
Component({
  properties: {
    /** 头像图片 URL，不传则显示默认图标 */
    avatarUrl: {
      type: String,
      value: '',
    },
    /** 头像尺寸（rpx） */
    size: {
      type: Number,
      value: 96,
    },
    /** 宠物名字 */
    name: {
      type: String,
      value: '',
    },
    /** 五行属性（金木水火土） */
    element: {
      type: String,
      value: '',
    },
  },

  data: {
    elementColor: '#6C9BFF',
  },

  observers: {
    'element': function(element: string) {
      const colors: Record<string, string> = {
        '金': '#FFD54F',
        '木': '#81C784',
        '水': '#64B5F6',
        '火': '#FF8A65',
        '土': '#A1887F',
      }
      this.setData({ elementColor: colors[element] || '#6C9BFF' })
    },
  },

  methods: {
    onTap() {
      this.triggerEvent('tap')
    },
  },
})
```

- [ ] **Step 3: 创建组件模板 pet-avatar.wxml**

```html
<view class="pet-avatar" style="width: {{size}}rpx; height: {{size}}rpx;" bind:tap="onTap">
  <image
    wx:if="{{avatarUrl}}"
    class="pet-avatar__image"
    src="{{avatarUrl}}"
    mode="aspectFill"
    style="width: {{size}}rpx; height: {{size}}rpx; border-color: {{elementColor}};"
  />
  <view
    wx:else
    class="pet-avatar__default"
    style="width: {{size}}rpx; height: {{size}}rpx; background: linear-gradient(135deg, {{elementColor}}, #FFFFFF);"
  >
    <text style="font-size: {{size * 0.4}}rpx;">🐱</text>
  </view>
</view>
```

- [ ] **Step 4: 创建组件样式 pet-avatar.wxss**

```css
.pet-avatar {
  border-radius: 50%;
  overflow: hidden;
  flex-shrink: 0;
}

.pet-avatar__image {
  border-radius: 50%;
  border: 4rpx solid var(--color-primary);
}

.pet-avatar__default {
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 4rpx solid var(--color-primary);
}
```

- [ ] **Step 5: Commit**

```bash
git add ai-companion-mini/components/pet-avatar/
git commit -m "feat(mini): 添加宠物头像组件，支持五行属性配色"
```

---

## Task 8: 聊天气泡组件

**Files:**
- Create: `ai-companion-mini/components/chat-bubble/chat-bubble.json`
- Create: `ai-companion-mini/components/chat-bubble/chat-bubble.ts`
- Create: `ai-companion-mini/components/chat-bubble/chat-bubble.wxml`
- Create: `ai-companion-mini/components/chat-bubble/chat-bubble.wxss`

- [ ] **Step 1: 创建组件配置 chat-bubble.json**

```json
{
  "component": true,
  "usingComponents": {}
}
```

- [ ] **Step 2: 创建组件逻辑 chat-bubble.ts**

```typescript
Component({
  properties: {
    /** 消息角色：1-用户 2-AI */
    role: {
      type: Number,
      value: 1,
    },
    /** 消息内容 */
    content: {
      type: String,
      value: '',
    },
    /** 消息时间 */
    time: {
      type: String,
      value: '',
    },
  },

  data: {
    isUser: false,
    formattedTime: '',
  },

  observers: {
    'role': function(role: number) {
      this.setData({ isUser: role === 1 })
    },
    'time': function(time: string) {
      if (!time) return
      const date = new Date(time)
      const hours = String(date.getHours()).padStart(2, '0')
      const minutes = String(date.getMinutes()).padStart(2, '0')
      this.setData({ formattedTime: `${hours}:${minutes}` })
    },
  },
})
```

- [ ] **Step 3: 创建组件模板 chat-bubble.wxml**

```html
<view class="chat-bubble chat-bubble--{{isUser ? 'user' : 'ai'}}">
  <view class="chat-bubble__content" wx:if="{{content}}">
    <text>{{content}}</text>
  </view>
  <view class="chat-bubble__time" wx:if="{{formattedTime}}">
    <text>{{formattedTime}}</text>
  </view>
</view>
```

- [ ] **Step 4: 创建组件样式 chat-bubble.wxss**

```css
.chat-bubble {
  display: flex;
  flex-direction: column;
  margin-bottom: 24rpx;
  max-width: 75%;
}

/* 用户消息 — 右对齐 */
.chat-bubble--user {
  align-self: flex-end;
  align-items: flex-end;
}

/* AI消息 — 左对齐 */
.chat-bubble--ai {
  align-self: flex-start;
  align-items: flex-start;
}

/* 消息内容 */
.chat-bubble__content {
  padding: 20rpx 28rpx;
  border-radius: var(--radius-bubble);
  font-size: 28rpx;
  line-height: 1.6;
  word-break: break-all;
}

.chat-bubble--user .chat-bubble__content {
  background: linear-gradient(135deg, var(--color-primary), var(--color-accent));
  color: #FFFFFF;
  border-top-right-radius: 4rpx;
}

.chat-bubble--ai .chat-bubble__content {
  background: var(--color-card-bg);
  color: var(--color-body);
  border-top-left-radius: 4rpx;
  box-shadow: var(--shadow-card);
}

/* 时间戳 */
.chat-bubble__time {
  margin-top: 8rpx;
  font-size: 20rpx;
  color: var(--color-subtitle);
}
```

- [ ] **Step 5: Commit**

```bash
git add ai-companion-mini/components/chat-bubble/
git commit -m "feat(mini): 添加聊天气泡组件，区分用户和AI消息样式"
```

---

## Task 9: 创建宠物页

**Files:**
- Create: `ai-companion-mini/pages/create-pet/create-pet.json`
- Create: `ai-companion-mini/pages/create-pet/create-pet.ts`
- Create: `ai-companion-mini/pages/create-pet/create-pet.wxml`
- Create: `ai-companion-mini/pages/create-pet/create-pet.wxss`

- [ ] **Step 1: 创建页面配置 create-pet.json**

```json
{
  "navigationBarTitleText": "创建你的AI伙伴",
  "usingComponents": {}
}
```

- [ ] **Step 2: 创建页面逻辑 create-pet.ts**

```typescript
import { post } from '../../utils/request'
import { setToken, getAccessToken, getRefreshToken, getUserId } from '../../utils/auth'
import type { ApiResponse, AiPetInfoResponse } from '../../types/index'

Page({
  data: {
    petName: '',
    birthDate: '',
    birthTime: '',
    submitting: false,
    // 头像预设列表
    avatarList: ['🐱', '🐶', '🐰', '🐻', '🦊', '🐼'],
    selectedAvatar: '🐱',
  },

  onLoad() {
    // 设置默认日期为今天
    const today = new Date()
    const dateStr = this.formatDate(today)
    const timeStr = this.formatTime(today)
    this.setData({ birthDate: dateStr, birthTime: timeStr })
  },

  /** 选择头像 */
  onSelectAvatar(e: WechatMiniprogram.TouchEvent) {
    const avatar = e.currentTarget.dataset.avatar as string
    this.setData({ selectedAvatar: avatar })
  },

  /** 输入宠物名字 */
  onNameInput(e: WechatMiniprogram.Input) {
    this.setData({ petName: e.detail.value })
  },

  /** 选择日期 */
  onDateChange(e: WechatMiniprogram.PickerChange) {
    this.setData({ birthDate: e.detail.value })
  },

  /** 选择时间 */
  onTimeChange(e: WechatMiniprogram.PickerChange) {
    this.setData({ birthTime: e.detail.value })
  },

  /** 提交创建 */
  async onSubmit() {
    const { petName, birthDate, birthTime, submitting } = this.data

    if (submitting) return
    if (!petName.trim()) {
      wx.showToast({ title: '请给AI伙伴起个名字', icon: 'none' })
      return
    }
    if (!birthDate || !birthTime) {
      wx.showToast({ title: '请选择出生时刻', icon: 'none' })
      return
    }

    this.setData({ submitting: true })

    try {
      const birthDatetime = `${birthDate}T${birthTime}:00`
      const res = await post<AiPetInfoResponse>('/ai-pets', {
        name: petName.trim(),
        birthDatetime,
        autoCalculateEightChar: true,
      })

      if (res.code === 200 && res.data) {
        // 保存宠物ID
        wx.setStorageSync('ai_pet_id', res.data.id)
        wx.showToast({ title: '创建成功！', icon: 'success' })

        // 跳转到聊天页（TabBar页用 switchTab）
        setTimeout(() => {
          wx.switchTab({ url: '/pages/chat/chat' })
        }, 500)
      } else {
        wx.showToast({ title: res.message || '创建失败', icon: 'none' })
      }
    } catch {
      wx.showToast({ title: '网络异常，请重试', icon: 'none' })
    } finally {
      this.setData({ submitting: false })
    }
  },

  formatDate(date: Date): string {
    const y = date.getFullYear()
    const m = String(date.getMonth() + 1).padStart(2, '0')
    const d = String(date.getDate()).padStart(2, '0')
    return `${y}-${m}-${d}`
  },

  formatTime(date: Date): string {
    const h = String(date.getHours()).padStart(2, '0')
    const m = String(date.getMinutes()).padStart(2, '0')
    return `${h}:${m}`
  },
})
```

- [ ] **Step 3: 创建页面模板 create-pet.wxml**

```html
<view class="create-pet">
  <!-- 头像选择 -->
  <view class="avatar-section">
    <view class="current-avatar">{{selectedAvatar}}</view>
    <view class="avatar-list">
      <view
        wx:for="{{avatarList}}"
        wx:key="*this"
        class="avatar-item {{selectedAvatar === item ? 'avatar-item--active' : ''}}"
        data-avatar="{{item}}"
        bindtap="onSelectAvatar"
      >{{item}}</view>
    </view>
  </view>

  <!-- 名字输入 -->
  <view class="form-section">
    <text class="form-label">给它起个名字</text>
    <input
      class="form-input"
      placeholder="例如：小智"
      maxlength="20"
      value="{{petName}}"
      bindinput="onNameInput"
    />
  </view>

  <!-- 出生时间 -->
  <view class="form-section">
    <text class="form-label">它的出生时刻</text>
    <text class="form-hint">（出生时刻决定八字性格）</text>
    <view class="datetime-row">
      <picker mode="date" value="{{birthDate}}" bindchange="onDateChange">
        <view class="datetime-picker">
          <text>📅 {{birthDate}}</text>
        </view>
      </picker>
      <picker mode="time" value="{{birthTime}}" bindchange="onTimeChange">
        <view class="datetime-picker">
          <text>🕐 {{birthTime}}</text>
        </view>
      </picker>
    </view>
  </view>

  <!-- 提交按钮 -->
  <view class="submit-section">
    <button
      class="btn-primary"
      bindtap="onSubmit"
      disabled="{{submitting}}"
      loading="{{submitting}}"
    >开始陪伴</button>
  </view>
</view>
```

- [ ] **Step 4: 创建页面样式 create-pet.wxss**

```css
.create-pet {
  padding: 48rpx 32rpx;
  min-height: 100vh;
}

/* 头像区域 */
.avatar-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-bottom: 64rpx;
}

.current-avatar {
  width: 160rpx;
  height: 160rpx;
  font-size: 80rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--color-card-bg);
  border-radius: 50%;
  box-shadow: var(--shadow-card);
  margin-bottom: 32rpx;
}

.avatar-list {
  display: flex;
  gap: 24rpx;
}

.avatar-item {
  width: 80rpx;
  height: 80rpx;
  font-size: 40rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--color-card-bg);
  border-radius: 50%;
  border: 4rpx solid transparent;
  box-shadow: var(--shadow-card);
}

.avatar-item--active {
  border-color: var(--color-primary);
}

/* 表单区域 */
.form-section {
  margin-bottom: 40rpx;
}

.form-label {
  font: var(--font-title);
  color: var(--color-title);
  display: block;
  margin-bottom: 16rpx;
}

.form-hint {
  font: var(--font-caption);
  color: var(--color-subtitle);
  display: block;
  margin-bottom: 16rpx;
}

.form-input {
  background: var(--color-card-bg);
  border-radius: var(--radius-card);
  padding: 24rpx 28rpx;
  font-size: 28rpx;
  color: var(--color-body);
  box-shadow: var(--shadow-card);
}

.datetime-row {
  display: flex;
  gap: 24rpx;
}

.datetime-picker {
  flex: 1;
  background: var(--color-card-bg);
  border-radius: var(--radius-card);
  padding: 24rpx 28rpx;
  font-size: 28rpx;
  color: var(--color-body);
  box-shadow: var(--shadow-card);
}

/* 提交按钮 */
.submit-section {
  margin-top: 80rpx;
}
```

- [ ] **Step 5: 验证**

在微信开发者工具中：
1. 确认创建宠物页可以正常渲染
2. 点击头像可以切换选中状态
3. 日期和时间选择器可以正常弹出

- [ ] **Step 6: Commit**

```bash
git add ai-companion-mini/pages/create-pet/
git commit -m "feat(mini): 添加创建宠物页，支持头像选择和出生时间设置"
```

---

## Task 10: 聊天页

**Files:**
- Create: `ai-companion-mini/pages/chat/chat.json`
- Create: `ai-companion-mini/pages/chat/chat.ts`
- Create: `ai-companion-mini/pages/chat/chat.wxml`
- Create: `ai-companion-mini/pages/chat/chat.wxss`

- [ ] **Step 1: 创建页面配置 chat.json**

```json
{
  "navigationBarTitleText": "AI伙伴",
  "usingComponents": {
    "chat-bubble": "../../components/chat-bubble/chat-bubble",
    "pet-avatar": "../../components/pet-avatar/pet-avatar"
  }
}
```

- [ ] **Step 2: 创建页面逻辑 chat.ts**

```typescript
import { get, post } from '../../utils/request'
import { getAiPetId } from '../../utils/auth'
import { EMOTION_COLORS, EMOTION_LABELS, ELEMENT_COLORS } from '../../types/index'
import type {
  ApiResponse,
  MessageResponse,
  ConversationResponse,
  AiPetInfoResponse,
  SendMessageResponse,
  EmotionType,
} from '../../types/index'

Page({
  data: {
    // 对话相关
    conversations: [] as ConversationResponse[],
    currentConversation: null as ConversationResponse | null,
    messages: [] as MessageResponse[],
    inputText: '',
    sending: false,

    // 宠物相关
    petInfo: null as AiPetInfoResponse | null,
    panelCollapsed: false,

    // 情绪相关
    currentEmotionType: '' as string,
    currentEmotionLabel: '' as string,
    currentEmotionColor: '#6C9BFF',
    currentEmotionScore: 0,

    // 对话列表抽屉
    showDrawer: false,

    // 分页
    messagePage: 1,
    messageHasMore: true,
    conversationPage: 1,
    conversationHasMore: true,
  },

  onShow() {
    this.loadPetInfo()
    this.loadConversations()
  },

  /** 加载宠物信息 */
  async loadPetInfo() {
    const aiPetId = getAiPetId()
    if (!aiPetId) return

    try {
      const res = await get<AiPetInfoResponse>(`/ai-pets/${aiPetId}/personality`)
      if (res.code === 200 && res.data) {
        this.setData({ petInfo: res.data })
      }
    } catch (err) {
      console.error('加载宠物信息失败:', err)
    }
  },

  /** 加载对话列表 */
  async loadConversations(refresh = false) {
    if (refresh) {
      this.setData({ conversationPage: 1, conversationHasMore: true })
    }

    const { conversationPage, conversations } = this.data
    try {
      const res = await get<ConversationResponse[]>('/conversations', {
        page: conversationPage,
        size: 20,
      })

      if (res.code === 200 && res.data) {
        const list = res.data as any
        const items = (list.records || list || []) as ConversationResponse[]
        this.setData({
          conversations: refresh ? items : [...conversations, ...items],
          conversationHasMore: items.length >= 20,
          conversationPage: conversationPage + 1,
        })
      }
    } catch (err) {
      console.error('加载对话列表失败:', err)
    }
  },

  /** 切换对话列表抽屉 */
  toggleDrawer() {
    this.setData({ showDrawer: !this.data.showDrawer })
  },

  /** 选择对话 */
  async onSelectConversation(e: WechatMiniprogram.TouchEvent) {
    const id = e.currentTarget.dataset.id as number
    const conv = this.data.conversations.find(c => c.id === id)
    if (conv) {
      this.setData({
        currentConversation: conv,
        showDrawer: false,
        messages: [],
        messagePage: 1,
        messageHasMore: true,
      })
      wx.setNavigationBarTitle({ title: conv.title || 'AI伙伴' })
      await this.loadMessages(true)
    }
  },

  /** 创建新对话 */
  async onCreateConversation() {
    const aiPetId = getAiPetId()
    if (!aiPetId) return

    try {
      const res = await post<ConversationResponse>('/conversations', { aiPetId })
      if (res.code === 200 && res.data) {
        this.setData({
          currentConversation: res.data,
          showDrawer: false,
          messages: [],
          messagePage: 1,
          messageHasMore: true,
        })
        wx.setNavigationBarTitle({ title: '新对话' })
        this.loadConversations(true)
      }
    } catch (err) {
      console.error('创建对话失败:', err)
    }
  },

  /** 加载消息历史 */
  async loadMessages(refresh = false) {
    const { currentConversation, messagePage, messages } = this.data
    if (!currentConversation) return

    if (refresh) {
      this.setData({ messagePage: 1, messageHasMore: true })
    }

    try {
      const res = await get<MessageResponse[]>(
        `/conversations/${currentConversation.id}/messages`,
        { page: this.data.messagePage, size: 20 }
      )

      if (res.code === 200 && res.data) {
        const list = res.data as any
        const items = (list.records || list || []) as MessageResponse[]
        const sorted = [...items].sort((a, b) =>
          new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime()
        )
        this.setData({
          messages: refresh ? sorted : [...sorted, ...messages],
          messageHasMore: items.length >= 20,
          messagePage: this.data.messagePage + 1,
        })
        this.scrollToBottom()
        this.updateEmotionFromMessages(sorted)
      }
    } catch (err) {
      console.error('加载消息失败:', err)
    }
  },

  /** 从消息中更新情绪（取最后一条有情绪的消息） */
  updateEmotionFromMessages(msgs: MessageResponse[]) {
    for (let i = msgs.length - 1; i >= 0; i--) {
      const msg = msgs[i]
      if (msg.emotionType && msg.role === 1) {
        const emotionType = msg.emotionType as EmotionType
        const score = Math.abs(msg.emotionScore || 0)
        const percentage = Math.round(score * 100)
        this.setData({
          currentEmotionType: emotionType,
          currentEmotionLabel: EMOTION_LABELS[emotionType] || emotionType,
          currentEmotionColor: EMOTION_COLORS[emotionType] || '#6C9BFF',
          currentEmotionScore: percentage,
        })
        return
      }
    }
  },

  /** 输入消息 */
  onInput(e: WechatMiniprogram.Input) {
    this.setData({ inputText: e.detail.value })
  },

  /** 发送消息 */
  async onSend() {
    const { inputText, currentConversation, sending, messages } = this.data
    if (sending || !inputText.trim() || !currentConversation) return

    this.setData({ sending: true, inputText: '' })

    // 乐观更新：先显示用户消息
    const userMessage: MessageResponse = {
      id: 0,
      conversationId: currentConversation.id,
      role: 1,
      content: inputText.trim(),
      emotionScore: null,
      emotionType: null,
      createdAt: new Date().toISOString(),
    }
    this.setData({ messages: [...messages, userMessage] })
    this.scrollToBottom()

    try {
      const messageId = `msg_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`
      const res = await post<SendMessageResponse>(
        `/conversations/${currentConversation.id}/messages`,
        { content: inputText.trim(), messageId }
      )

      if (res.code === 200 && res.data) {
        const aiMessage: MessageResponse = {
          id: res.data.aiMessageId,
          conversationId: currentConversation.id,
          role: 2,
          content: res.data.aiContent,
          emotionScore: null,
          emotionType: null,
          createdAt: res.data.createdAt,
        }
        this.setData({ messages: [...this.data.messages, aiMessage] })
        this.scrollToBottom()

        // 刷新宠物性格和情绪
        this.loadPetInfo()
        this.loadMessages(true)
      } else {
        wx.showToast({ title: res.message || '发送失败', icon: 'none' })
      }
    } catch {
      wx.showToast({ title: '网络异常，请重试', icon: 'none' })
    } finally {
      this.setData({ sending: false })
    }
  },

  /** 折叠/展开宠物面板 */
  togglePanel() {
    this.setData({ panelCollapsed: !this.data.panelCollapsed })
  },

  /** 阻止抽屉点击穿透 */
  onDrawerMaskTap() {
    this.setData({ showDrawer: false })
  },

  /** 滚动到底部 */
  scrollToBottom() {
    setTimeout(() => {
      wx.createSelectorQuery()
        .select('.chat-messages')
        .boundingClientRect()
        .exec((rect) => {
          if (rect[0]) {
            wx.pageScrollTo({ scrollTop: 99999, duration: 300 })
          }
        })
    }, 100)
  },

  /** 下拉刷新 */
  async onPullDownRefresh() {
    await Promise.all([
      this.loadPetInfo(),
      this.loadMessages(true),
    ])
    wx.stopPullDownRefresh()
  },

  /** 上拉加载更多消息 */
  async onReachBottom() {
    if (this.data.messageHasMore && this.data.currentConversation) {
      await this.loadMessages()
    }
  },
})
```

- [ ] **Step 3: 创建页面模板 chat.wxml**

```html
<view class="chat-page">
  <!-- 宠物/情绪面板 -->
  <view class="pet-panel" wx:if="{{!panelCollapsed}}">
    <view class="pet-panel__header">
      <pet-avatar
        size="72"
        name="{{petInfo.name}}"
        element="{{petInfo.mainElement}}"
      />
      <view class="pet-panel__info">
        <text class="pet-panel__name">{{petInfo.name || 'AI伙伴'}}</text>
        <text class="pet-panel__element" wx:if="{{petInfo.mainElement}}">{{petInfo.mainElement}}命 · Lv.{{petInfo.level || 1}}</text>
      </view>
    </view>

    <!-- 性格进度条 -->
    <view class="personality-bars" wx:if="{{petInfo.personality}}">
      <view class="personality-bar">
        <text class="personality-bar__label">理性</text>
        <view class="progress-bar">
          <view class="progress-bar__fill" style="width: {{petInfo.personality.rationality * 100}}%; background: var(--color-primary);"></view>
        </view>
        <text class="personality-bar__value">{{(petInfo.personality.rationality * 100).toFixed(0)}}%</text>
      </view>
      <view class="personality-bar">
        <text class="personality-bar__label">共情</text>
        <view class="progress-bar">
          <view class="progress-bar__fill" style="width: {{petInfo.personality.empathy * 100}}%; background: var(--color-secondary);"></view>
        </view>
        <text class="personality-bar__value">{{(petInfo.personality.empathy * 100).toFixed(0)}}%</text>
      </view>
      <view class="personality-bar">
        <text class="personality-bar__label">幽默</text>
        <view class="progress-bar">
          <view class="progress-bar__fill" style="width: {{petInfo.personality.humor * 100}}%; background: var(--color-accent);"></view>
        </view>
        <text class="personality-bar__value">{{(petInfo.personality.humor * 100).toFixed(0)}}%</text>
      </view>
    </view>

    <!-- 情绪进度条 -->
    <view class="emotion-section" wx:if="{{currentEmotionType}}">
      <text class="emotion-section__label">💭 当前情绪：{{currentEmotionLabel}}</text>
      <view class="emotion-bar">
        <view class="progress-bar" style="height: 16rpx;">
          <view class="progress-bar__fill" style="width: {{currentEmotionScore}}%; background: {{currentEmotionColor}};"></view>
        </view>
        <text class="emotion-bar__value" style="color: {{currentEmotionColor}};">{{currentEmotionScore}}%</text>
      </view>
    </view>

    <view class="pet-panel__toggle" bindtap="togglePanel">
      <text>收起 ▲</text>
    </view>
  </view>

  <!-- 面板折叠时的展开按钮 -->
  <view class="panel-expand" wx:if="{{panelCollapsed}}" bindtap="togglePanel">
    <text>宠物信息 ▼</text>
  </view>

  <!-- 聊天消息区 -->
  <view class="chat-messages" wx:if="{{currentConversation}}">
    <block wx:for="{{messages}}" wx:key="id">
      <chat-bubble
        role="{{item.role}}"
        content="{{item.content}}"
        time="{{item.createdAt}}"
      />
    </block>
    <view class="chat-loading" wx:if="{{sending}}">
      <text class="chat-loading__dots">AI正在思考</text>
    </view>
  </view>

  <!-- 无对话时的提示 -->
  <view class="empty-state" wx:if="{{!currentConversation}}">
    <text class="empty-state__icon">💬</text>
    <text class="empty-state__text">选择或创建一个对话开始聊天</text>
  </view>

  <!-- 输入区域 -->
  <view class="chat-input-bar" wx:if="{{currentConversation}}">
    <view class="chat-input-bar__inner">
      <input
        class="chat-input-bar__input"
        placeholder="说点什么..."
        value="{{inputText}}"
        bindinput="onInput"
        bindconfirm="onSend"
        confirm-type="send"
        disabled="{{sending}}"
      />
      <button
        class="chat-input-bar__send"
        bindtap="onSend"
        disabled="{{sending || !inputText.trim()}}"
        loading="{{sending}}"
      >发送</button>
    </view>
  </view>

  <!-- 对话列表抽屉 -->
  <view class="drawer-mask" wx:if="{{showDrawer}}" bindtap="onDrawerMaskTap"></view>
  <view class="drawer {{showDrawer ? 'drawer--open' : ''}}">
    <view class="drawer__header">
      <text class="drawer__title">对话列表</text>
      <view class="drawer__new" bindtap="onCreateConversation">
        <text>+ 新建</text>
      </view>
    </view>
    <scroll-view class="drawer__list" scroll-y enhanced show-scrollbar="{{false}}">
      <view
        class="drawer__item {{currentConversation && currentConversation.id === item.id ? 'drawer__item--active' : ''}}"
        wx:for="{{conversations}}"
        wx:key="id"
        data-id="{{item.id}}"
        bindtap="onSelectConversation"
      >
        <text class="drawer__item-title">{{item.title || '未命名对话'}}</text>
        <text class="drawer__item-time">{{item.lastMessageAt ? item.lastMessageAt.slice(5, 16) : ''}}</text>
      </view>
      <view class="empty-state" wx:if="{{conversations.length === 0}}">
        <text class="empty-state__text">还没有对话，创建一个吧</text>
      </view>
    </scroll-view>
  </view>

  <!-- 导航栏右侧按钮（对话列表） -->
  <cover-view class="nav-drawer-btn" bindtap="toggleDrawer">
    <cover-view class="nav-drawer-btn__icon">☰</cover-view>
  </cover-view>
</view>
```

- [ ] **Step 4: 创建页面样式 chat.wxss**

```css
.chat-page {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  padding-bottom: 120rpx;
}

/* ===== 宠物面板 ===== */
.pet-panel {
  background: var(--color-card-bg);
  margin: 16rpx 24rpx;
  border-radius: var(--radius-card);
  padding: 24rpx;
  box-shadow: var(--shadow-card);
}

.pet-panel__header {
  display: flex;
  align-items: center;
  gap: 20rpx;
  margin-bottom: 20rpx;
}

.pet-panel__name {
  font: var(--font-title);
  color: var(--color-title);
  display: block;
}

.pet-panel__element {
  font: var(--font-caption);
  color: var(--color-subtitle);
}

/* 性格进度条 */
.personality-bars {
  display: flex;
  flex-direction: column;
  gap: 12rpx;
  margin-bottom: 16rpx;
}

.personality-bar {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.personality-bar__label {
  width: 60rpx;
  font-size: 22rpx;
  color: var(--color-subtitle);
  flex-shrink: 0;
}

.personality-bar .progress-bar {
  flex: 1;
}

.personality-bar__value {
  width: 60rpx;
  text-align: right;
  font-size: 22rpx;
  color: var(--color-subtitle);
  flex-shrink: 0;
}

/* 情绪区域 */
.emotion-section {
  margin-bottom: 12rpx;
}

.emotion-section__label {
  font-size: 24rpx;
  color: var(--color-body);
  display: block;
  margin-bottom: 8rpx;
}

.emotion-bar {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.emotion-bar .progress-bar {
  flex: 1;
}

.emotion-bar__value {
  font-size: 24rpx;
  font-weight: 600;
  width: 70rpx;
  text-align: right;
  flex-shrink: 0;
}

/* 面板折叠按钮 */
.pet-panel__toggle,
.panel-expand {
  text-align: center;
  padding: 8rpx 0;
  font-size: 22rpx;
  color: var(--color-subtitle);
}

.panel-expand {
  background: var(--color-card-bg);
  margin: 16rpx 24rpx;
  border-radius: var(--radius-card);
  padding: 16rpx;
  box-shadow: var(--shadow-card);
}

/* ===== 聊天消息区 ===== */
.chat-messages {
  flex: 1;
  padding: 16rpx 24rpx;
}

.chat-loading {
  text-align: center;
  padding: 24rpx;
}

.chat-loading__dots {
  font-size: 24rpx;
  color: var(--color-subtitle);
}

/* ===== 输入栏 ===== */
.chat-input-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background: var(--color-card-bg);
  border-top: 1rpx solid var(--color-border);
  padding: 16rpx 24rpx;
  padding-bottom: calc(16rpx + env(safe-area-inset-bottom));
  z-index: 100;
}

.chat-input-bar__inner {
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.chat-input-bar__input {
  flex: 1;
  background: var(--color-page-bg);
  border-radius: 40rpx;
  padding: 16rpx 28rpx;
  font-size: 28rpx;
}

.chat-input-bar__send {
  background: linear-gradient(135deg, var(--color-primary), var(--color-accent));
  color: #FFFFFF;
  border-radius: 40rpx;
  padding: 16rpx 32rpx;
  font-size: 28rpx;
  font-weight: 600;
  line-height: 1;
  border: none;
  flex-shrink: 0;
}

.chat-input-bar__send::after {
  border: none;
}

.chat-input-bar__send[disabled] {
  opacity: 0.5;
}

/* ===== 对话列表抽屉 ===== */
.drawer-mask {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.4);
  z-index: 200;
}

.drawer {
  position: fixed;
  top: 0;
  left: -600rpx;
  width: 600rpx;
  height: 100vh;
  background: var(--color-card-bg);
  z-index: 201;
  transition: left 0.3s ease;
  display: flex;
  flex-direction: column;
}

.drawer--open {
  left: 0;
}

.drawer__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 32rpx 24rpx;
  border-bottom: 1rpx solid var(--color-border);
}

.drawer__title {
  font: var(--font-title);
  color: var(--color-title);
}

.drawer__new {
  color: var(--color-primary);
  font-size: 28rpx;
  font-weight: 600;
  padding: 8rpx 16rpx;
}

.drawer__list {
  flex: 1;
  overflow-y: auto;
}

.drawer__item {
  padding: 24rpx;
  border-bottom: 1rpx solid var(--color-border);
}

.drawer__item--active {
  background: var(--color-page-bg);
}

.drawer__item-title {
  font-size: 28rpx;
  color: var(--color-body);
  display: block;
}

.drawer__item-time {
  font: var(--font-caption);
  color: var(--color-subtitle);
  display: block;
  margin-top: 4rpx;
}

/* ===== 导航栏按钮 ===== */
.nav-drawer-btn {
  position: fixed;
  top: calc(env(safe-area-inset-top) + 8rpx);
  right: 16rpx;
  width: 64rpx;
  height: 64rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 300;
}

.nav-drawer-btn__icon {
  font-size: 36rpx;
  color: var(--color-title);
}
```

- [ ] **Step 5: 验证**

在微信开发者工具中：
1. 确认聊天页可以正常渲染
2. 点击导航栏右侧按钮，抽屉可以滑出/关闭
3. 输入框可以输入文字

- [ ] **Step 6: Commit**

```bash
git add ai-companion-mini/pages/chat/
git commit -m "feat(mini): 添加聊天页，包含对话列表、消息区、宠物/情绪面板"
```

---

## Task 11: 记忆页

**Files:**
- Create: `ai-companion-mini/pages/memory/memory.json`
- Create: `ai-companion-mini/pages/memory/memory.ts`
- Create: `ai-companion-mini/pages/memory/memory.wxml`
- Create: `ai-companion-mini/pages/memory/memory.wxss`

- [ ] **Step 1: 创建页面配置 memory.json**

```json
{
  "navigationBarTitleText": "我的记忆",
  "usingComponents": {},
  "enablePullDownRefresh": true
}
```

- [ ] **Step 2: 创建页面逻辑 memory.ts**

```typescript
import { get } from '../../utils/request'
import { getAiPetId } from '../../utils/auth'
import type { MemoryType } from '../../types/index'

interface MemoryItem {
  id: number
  content: string
  type: MemoryType
  createdAt: string
}

const MEMORY_TYPE_TABS: Array<{ key: MemoryType | 'all'; label: string; icon: string }> = [
  { key: 'all', label: '全部', icon: '📋' },
  { key: 'fact', label: '事实', icon: '📌' },
  { key: 'emotion', label: '情感', icon: '💬' },
  { key: 'event', label: '事件', icon: '📅' },
]

Page({
  data: {
    tabs: MEMORY_TYPE_TABS,
    currentTab: 'all' as MemoryType | 'all',
    memories: [] as MemoryItem[],
    page: 1,
    hasMore: true,
    loading: false,
  },

  onShow() {
    this.loadMemories(true)
  },

  onPullDownRefresh() {
    this.loadMemories(true).then(() => wx.stopPullDownRefresh())
  },

  onReachBottom() {
    if (this.data.hasMore && !this.data.loading) {
      this.loadMemories()
    }
  },

  /** 切换筛选 Tab */
  onTabChange(e: WechatMiniprogram.TouchEvent) {
    const tab = e.currentTarget.dataset.tab as MemoryType | 'all'
    this.setData({ currentTab: tab })
    this.loadMemories(true)
  },

  /** 加载记忆列表 */
  async loadMemories(refresh = false) {
    const { currentTab, page, memories, loading } = this.data
    if (loading) return

    if (refresh) {
      this.setData({ page: 1, hasMore: true })
    }

    const aiPetId = getAiPetId()
    if (!aiPetId) return

    this.setData({ loading: true })

    try {
      const params: Record<string, unknown> = {
        page: this.data.page,
        size: 10,
      }
      if (currentTab !== 'all') {
        params.type = currentTab
      }

      const res = await get<any>(`/ai-pets/${aiPetId}/memories`, params)

      if (res.code === 200 && res.data) {
        const list = res.data as any
        const items = (list.records || list || []) as MemoryItem[]
        this.setData({
          memories: refresh ? items : [...memories, ...items],
          hasMore: items.length >= 10,
          page: this.data.page + 1,
        })
      }
    } catch (err) {
      console.error('加载记忆失败:', err)
    } finally {
      this.setData({ loading: false })
    }
  },

  /** 格式化时间为相对时间 */
  formatRelativeTime(dateStr: string): string {
    const now = Date.now()
    const date = new Date(dateStr).getTime()
    const diff = now - date

    const minutes = Math.floor(diff / 60000)
    const hours = Math.floor(diff / 3600000)
    const days = Math.floor(diff / 86400000)

    if (minutes < 1) return '刚刚'
    if (minutes < 60) return `${minutes}分钟前`
    if (hours < 24) return `${hours}小时前`
    if (days < 30) return `${days}天前`
    return `${Math.floor(days / 30)}个月前`
  },
})
```

- [ ] **Step 3: 创建页面模板 memory.wxml**

```html
<view class="memory-page">
  <!-- 类型筛选 Tab -->
  <view class="tab-bar">
    <view
      class="tab-item {{currentTab === item.key ? 'tab-item--active' : ''}}"
      wx:for="{{tabs}}"
      wx:key="key"
      data-tab="{{item.key}}"
      bindtap="onTabChange"
    >
      <text>{{item.icon}} {{item.label}}</text>
    </view>
  </view>

  <!-- 记忆列表 -->
  <view class="memory-list" wx:if="{{memories.length > 0}}">
    <view class="memory-card card" wx:for="{{memories}}" wx:key="id">
      <text class="memory-card__content">{{item.content}}</text>
      <view class="memory-card__footer">
        <text class="tag">{{item.type === 'fact' ? '📌 事实' : item.type === 'emotion' ? '💬 情感' : '📅 事件'}}</text>
        <text class="memory-card__time">{{item.createdAt.slice(5, 16)}}</text>
      </view>
    </view>
  </view>

  <!-- 加载更多 -->
  <view class="load-more" wx:if="{{hasMore && memories.length > 0}}">
    <text class="load-more__text">{{loading ? '加载中...' : '上拉加载更多'}}</text>
  </view>

  <!-- 空状态 -->
  <view class="empty-state" wx:if="{{memories.length === 0 && !loading}}">
    <text class="empty-state__icon">📝</text>
    <text class="empty-state__text">还没有记忆，快去聊天吧！</text>
  </view>
</view>
```

- [ ] **Step 4: 创建页面样式 memory.wxss**

```css
.memory-page {
  padding: 24rpx;
  min-height: 100vh;
}

/* ===== Tab 筛选栏 ===== */
.tab-bar {
  display: flex;
  gap: 16rpx;
  margin-bottom: 32rpx;
  background: var(--color-card-bg);
  border-radius: var(--radius-card);
  padding: 8rpx;
  box-shadow: var(--shadow-card);
}

.tab-item {
  flex: 1;
  text-align: center;
  padding: 16rpx 0;
  border-radius: 12rpx;
  font-size: 24rpx;
  color: var(--color-subtitle);
  transition: all 0.2s ease;
}

.tab-item--active {
  background: var(--color-primary);
  color: #FFFFFF;
  font-weight: 600;
}

/* ===== 记忆卡片 ===== */
.memory-card__content {
  font-size: 28rpx;
  color: var(--color-body);
  line-height: 1.6;
  display: block;
  margin-bottom: 16rpx;
}

.memory-card__footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.memory-card__time {
  font-size: 22rpx;
  color: var(--color-subtitle);
}

/* ===== 加载更多 ===== */
.load-more {
  text-align: center;
  padding: 32rpx 0;
}

.load-more__text {
  font-size: 24rpx;
  color: var(--color-subtitle);
}
```

- [ ] **Step 5: 验证**

在微信开发者工具中：
1. 确认记忆页可以正常渲染
2. Tab 切换可以正常工作
3. 空状态和列表状态都能正常显示

- [ ] **Step 6: Commit**

```bash
git add ai-companion-mini/pages/memory/
git commit -m "feat(mini): 添加记忆页，支持类型筛选和分页加载"
```

---

## Task 12: 本地联调验证

- [ ] **Step 1: 启动后端服务**

```bash
cd ai-companion-backend
# 确保 Docker 中 PostgreSQL 正在运行
# 启动后端（需要 dangerouslyDisableSandbox）
mvn spring-boot:run -pl api
```

- [ ] **Step 2: 配置小程序连接本地后端**

在微信开发者工具中：
1. 打开 `ai-companion-mini/` 目录
2. 设置 → 项目设置 → 勾选"不校验合法域名、web-view（业务域名）、TLS 版本以及 HTTPS 证书"
3. 将 `project.config.json` 中的 `appid` 替换为真实 appid

- [ ] **Step 3: 验证完整流程**

1. 启动小程序 → 自动静默登录 → 显示创建宠物页
2. 输入名字、选择时间 → 创建宠物 → 跳转聊天页
3. 点击导航栏按钮 → 打开对话列表 → 创建新对话
4. 发送消息 → 收到AI回复 → 情绪进度条更新
5. 切换到记忆Tab → 查看记忆列表

- [ ] **Step 4: 修复联调中发现的问题**

根据实际联调结果修复 API 对接、数据格式、UI 显示等问题。

- [ ] **Step 5: Commit**

```bash
git add -A
git commit -m "fix(mini): 修复本地联调发现的问题"
```
