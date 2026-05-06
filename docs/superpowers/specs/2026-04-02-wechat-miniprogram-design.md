# 微信小程序设计规格

**日期**: 2026-04-02
**状态**: 草稿
**范围**: ai-companion-mini（微信小程序 MVP）

---

## 1. 概述

构建微信小程序（`ai-companion-mini/`），对接已有 `ai-companion-backend` REST API，提供AI宠物聊天功能。小程序提供温馨、现代感的UI，用户可以与AI伙伴聊天、查看宠物性格参数、追踪情绪状态、浏览记忆记录。

**MVP范围**：静默登录、宠物创建、实时聊天、宠物性格展示、情绪追踪、记忆浏览。

**MVP不包含**：WebSocket流式输出、多宠物、设置页、付费订阅。

---

## 2. 技术栈

- **语言**: TypeScript
- **框架**: 微信原生小程序（无第三方框架）
- **UI**: 自定义 WXML/WXSS + 现代设计系统
- **状态管理**: wx.storage 持久化 token，页面 data 管理 UI 状态
- **API**: wx.request 自定义封装

---

## 3. 页面流程

```
启动小程序
    └─ app.ts onLaunch
       → wx.login() 静默获取 code
       → POST /auth/wx-mini-login
       │
       ├─ 成功 & 已有宠物 ──→ TabBar 聊天页
       ├─ 成功 & 无宠物   ──→ 创建宠物页 → 聊天页
       └─ 失败            ──→ toast 提示"网络异常，正在重试"
```

**登录对用户无感知。** 没有独立的登录页。`app.ts onLaunch` 中静默完成所有登录逻辑。首次登录用户通过微信头像昵称填写组件补充信息（非独立页面）。

### 页面列表（共3个）

| 页面 | 路径 | 用途 |
|------|------|------|
| 创建宠物 | `pages/create-pet/` | 输入名字 + 出生时间 → 后端计算八字性格 |
| 聊天 | `pages/chat/` | TabBar页：对话列表 + 聊天消息 + 宠物/情绪面板 |
| 记忆 | `pages/memory/` | TabBar页：分页记忆列表 + 类型筛选 |

---

## 4. 项目结构

```
ai-companion-mini/
├── tsconfig.json
├── project.config.json
├── app.ts
├── app.json
├── app.wxss
│
├── pages/
│   ├── create-pet/
│   │   ├── create-pet.ts
│   │   ├── create-pet.json
│   │   ├── create-pet.wxml
│   │   └── create-pet.wxss
│   ├── chat/
│   │   ├── chat.ts
│   │   ├── chat.json
│   │   ├── chat.wxml
│   │   └── chat.wxss
│   └── memory/
│       ├── memory.ts
│       ├── memory.json
│       ├── memory.wxml
│       └── memory.wxss
│
├── components/
│   ├── chat-bubble/
│   │   ├── chat-bubble.ts
│   │   ├── chat-bubble.json
│   │   ├── chat-bubble.wxml
│   │   └── chat-bubble.wxss
│   └── pet-avatar/
│       ├── pet-avatar.ts
│       ├── pet-avatar.json
│       ├── pet-avatar.wxml
│       └── pet-avatar.wxss
│
├── utils/
│   ├── request.ts          # wx.request 封装：baseURL、token注入、自动刷新、错误处理
│   ├── auth.ts             # Token 管理（wx.storage）、过期检查、静默刷新
│   └── config.ts           # 基于环境的 API 地址切换
│
├── types/
│   └── index.ts            # TypeScript 接口定义（ApiResponse、MessageVO 等）
│
└── images/                  # 静态图片资源
```

---

## 5. 页面设计

### 5.1 聊天页（TabBar 主页）

布局：上下分层，顶部宠物/情绪面板可折叠。

```
┌─────────────────────────┐
│  ← 对话标题        [≡]  │  导航栏（≡ 打开对话列表侧滑抽屉）
├─────────────────────────┤
│  🐱 小智 · 金命         │  宠物面板（可折叠）
│  ┌───┬───┬───┐          │
│  │理性│共情│幽默│          │  性格参数（进度条）
│  │0.7│0.8│0.6│          │
│  └───┴───┴───┘          │
│  💭 当前情绪：开心        │  情绪展示
│  ██████████░░░░ 75%      │  情绪强度进度条
│        [收起 ▲]          │
├─────────────────────────┤
│                         │
│  ┌───────────────┐      │
│  │ AI: 你好呀~   │      │  聊天消息区（可滚动）
│  └───────────────┘      │
│       ┌──────────┐      │
│       │我: 今天...│      │
│       └──────────┘      │
│                         │
├─────────────────────────┤
│ [输入框]          [发送] │  输入区域
└─────────────────────────┘
```

**对话列表**：左侧滑入抽屉。显示对话列表，顶部有"新建对话"按钮。

**宠物性格面板**：
- 进入页面和每次发送消息后调用 `GET /ai-pets/{id}/personality` 刷新
- 进度条展示理性、共情、幽默（0-1范围）
- 可折叠以最大化聊天空间

**情绪进度条**：
- 每次收到AI回复后更新（情绪数据来自消息响应）
- 颜色随情绪类型变化（共9种）：happy=#FFB74D、sad=#B0BEC5、angry=#EF5350、lonely=#90A4AE、anxious=#FF8A65、grateful=#AED581、confused=#CE93D8、excited=#FF7043、neutral=#6C9BFF
- 显示百分比数值（来自情绪置信度分数）
- 更新时有平滑过渡动画

**聊天消息**：通过 `POST /conversations/{id}/messages` REST轮询。用户发消息 → 后端同步返回AI回复。等待时显示加载动画。

### 5.2 记忆页（TabBar 次页）

```
┌─────────────────────────┐
│  📝 我的记忆              │
├─────────────────────────┤
│ ┌─────────────────────┐ │
│ │ 📌 事实              │ │  类型筛选Tab
│ │ 💬 情感    📅 事件   │ │
│ └─────────────────────┘ │
│                         │
│ ┌─────────────────────┐ │
│ │ 用户养了一只猫叫咪咪  │ │  记忆卡片列表
│ │ 类型: 事实 · 3天前   │ │  （分页加载）
│ └─────────────────────┘ │
│ ┌─────────────────────┐ │
│ │ 聊到工作压力时很开心  │ │
│ │ 类型: 情感 · 5天前   │ │
│ └─────────────────────┘ │
│                         │
│      加载更多...          │
└─────────────────────────┘
```

- API: `GET /ai-pets/{id}/memories?page=1&size=10&type=fact`
- 类型筛选Tab: 事实 / 情感 / 事件
- 下拉刷新 + 上拉加载更多
- 空状态：插图 + "还没有记忆，快去聊天吧！"

### 5.3 创建宠物页

```
┌─────────────────────────┐
│  ← 创建你的AI伙伴        │
├─────────────────────────┤
│                         │
│     ┌─────────┐         │
│     │  🐱     │         │  宠物头像（预设选择）
│     └─────────┘         │
│                         │
│  给它起个名字             │
│  ┌───────────────────┐  │
│  │  小智              │  │  昵称输入框
│  └───────────────────┘  │
│                         │
│  它的出生时刻            │
│  ┌───────────────────┐  │
│  │  📅 2026-04-02    │  │  日期选择器
│  │  🕐 14:30         │  │  时间选择器
│  └───────────────────┘  │
│                         │
│  （出生时刻决定八字性格）  │
│                         │
│  ┌───────────────────┐  │
│  │    开始陪伴 🎉      │  │  创建按钮
│  └───────────────────┘  │
└─────────────────────────┘
```

- API: `POST /ai-pets`，参数 `{ name, birthDatetime }`
- 后端计算八字并初始化五行性格
- 创建成功后跳转到聊天页

---

## 6. 环境配置

```typescript
// utils/config.ts
const env = __wxConfig.envVersion  // develop | trial | release

const config = {
  develop: {
    baseUrl: 'http://localhost:8080/api/v1',    // 本地开发（开发者工具关闭域名校验）
  },
  trial: {
    baseUrl: 'https://xxx.ap-shanghai.tencentyun.com/api/v1',  // 体验版公网域名
  },
  release: {
    baseUrl: 'http://internal-service:8080/api/v1',  // 生产环境 — 云托管内网域名
  },
}
```

- **develop（开发环境）**: 开发者工具 → 设置 → 勾选"不校验合法域名" → 直连本地后端
- **release（生产环境）**: 微信云托管内网域名，小程序免白名单配置

---

## 7. API 对接层

### 7.1 request.ts

核心职责：
1. 从 config.ts 设置 baseURL
2. 自动附加 `Authorization: Bearer {token}` 请求头
3. 遇到 401：静默调用 `POST /auth/refresh` 刷新 token，重试失败的请求
4. 刷新也失败时：清除 token，触发 app 级重新登录
5. 统一错误处理：通过 `wx.showToast` 展示 API 错误
6. 网络超时：默认 15 秒

### 7.2 auth.ts

核心职责：
1. `setToken(accessToken, refreshToken, expiresIn)` → 存入 wx.storage
2. `getAccessToken()` / `getRefreshToken()` → 从 wx.storage 读取
3. `isTokenExpired()` → 比较存储的过期时间与当前时间
4. `clearAuth()` → 从 wx.storage 移除所有 token

### 7.3 types/index.ts

与后端 DTO 对应的 TypeScript 接口定义：
- `ApiResponse<T>` — `{ code, message, data, timestamp }`
- `LoginResponse` — `{ accessToken, refreshToken, tokenType, expiresIn, userId, aiPetId, newUser, hasAiPet }`
- `MessageVO` — 消息响应字段
- `ConversationVO` — 对话列表字段
- `MemoryVO` — 记忆字段
- `PersonalityVO` — 宠物性格字段
- `AiPetVO` — 宠物信息字段

---

## 8. UI 设计系统

### 配色

| 名称 | 色值 | 用途 |
|------|------|------|
| 主色 | `#6C9BFF` | 按钮、链接、激活状态 |
| 辅助色 | `#FFB74D` | 暖色调强调、高亮 |
| 点缀色 | `#A78BFA` | 渐变端点、装饰性元素 |
| 页面背景 | `#F7F8FC` | 页面底色 |
| 卡片背景 | `#FFFFFF` | 卡片、面板 |
| 聊天背景 | `#F0F2F8` | 聊天区域背景 |
| 标题文字 | `#1A1A2E` | 标题 |
| 正文文字 | `#4A4A6A` | 正文 |
| 辅助文字 | `#8E8EA0` | 说明文字、时间戳 |

**情绪配色**：

| 情绪 | 标识 | 色值 | 说明 |
|------|------|------|------|
| 开心 | happy | `#FFB74D` | 暖橙，温暖愉悦 |
| 难过 | sad | `#B0BEC5` | 浅灰，低沉忧郁 |
| 生气 | angry | `#EF5350` | 红色，强烈警示 |
| 孤独 | lonely | `#90A4AE` | 蓝灰，清冷孤寂 |
| 焦虑 | anxious | `#FF8A65` | 浅红，紧张不安 |
| 感恩 | grateful | `#AED581` | 浅绿，温暖柔和 |
| 困惑 | confused | `#CE93D8` | 淡紫，迷茫不确定 |
| 兴奋 | excited | `#FF7043` | 亮橙红，活力激昂 |
| 平静 | neutral | `#6C9BFF` | 柔和蓝，安宁舒适 |

**五行配色**：金=`#FFD54F`、木=`#81C784`、水=`#64B5F6`、火=`#FF8A65`、土=`#A1887F`

### 字体

| 名称 | 大小 | 字重 |
|------|------|------|
| 标题 | 34rpx | 600 |
| 正文 | 28rpx | 400 |
| 辅助文字 | 24rpx | 400 |

### 圆角与阴影

| 名称 | 值 |
|------|------|
| 卡片圆角 | 16rpx |
| 按钮圆角 | 44rpx（胶囊形） |
| 气泡圆角 | 20rpx |
| 阴影 | `0 4rpx 12rpx rgba(0,0,0,0.06)` |

---

## 9. 错误处理

| 场景 | 处理方式 |
|------|---------|
| 网络断开 | toast 提示"网络连接失败"，缓存未发送消息待重试 |
| Token 过期 | 静默刷新；刷新失败则触发 app.ts 重新登录 |
| LLM 超时 | toast 提示"思考超时，请重试" |
| 创建宠物失败 | toast 显示后端错误信息 |
| 记忆列表为空 | 空状态插图 + "还没有记忆，快去聊天吧！" |

---

## 10. 使用的后端 API

| 端点 | 方法 | 用途 |
|------|------|------|
| `/auth/wx-mini-login` | POST | 使用 wx.login() code 静默登录 |
| `/auth/refresh` | POST | 刷新 access token |
| `/users/me` | GET | 验证 token，获取用户信息 |
| `/ai-pets` | POST | 创建 AI 宠物 |
| `/ai-pets/mine` | GET | 获取用户当前活跃的 AI 宠物 |
| `/ai-pets/{id}/personality` | GET | 获取宠物性格参数 |
| `/conversations` | POST | 创建对话 |
| `/conversations` | GET | 获取对话列表（分页） |
| `/conversations/{id}` | GET | 获取对话详情 |
| `/conversations/{id}/messages` | POST | 发送消息，获取 AI 回复 |
| `/conversations/{id}/messages` | GET | 获取消息历史（分页） |
| `/ai-pets/{id}/memories` | GET | 获取记忆列表（分页、可按类型筛选） |

所有端点前缀为 `/api/v1`。认证方式：`Authorization: Bearer {accessToken}`。
