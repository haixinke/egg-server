## Context

AI情感陪伴产品后端API已基本就绪，需要构建Web前端。Web端面向两类用户：
- **内部人员**：管理人员和产品人员，使用知识库管理等功能
- **普通用户**：通过用户名密码注册/登录，体验AI情感陪伴

后端提供完整的REST API和WebSocket接口，前端需对接实现全部MVP功能。

## Goals / Non-Goals

**Goals:**
- 搭建基于 Vue 3 + Vite + TypeScript + Tailwind CSS + Pinia 的前端工程
- 实现用户注册/登录、AI宠物管理（多宠物）、聊天（WebSocket流式）、对话管理、记忆查看、个人中心
- AI聊天页面集成宠物面板，展示八字五行和实时性格参数
- 内部知识库管理（增删改查），面向内部人员
- 温暖治愈系视觉风格

**Non-Goals:**
- 微信小程序端（独立项目）
- 权限管理/角色控制（Web端仅内部人员使用）
- 付费订阅功能（MVP免费）
- 语音消息/通话（接口预留）
- 国际化/多语言
- SSR/SEO优化

## Decisions

### 1. 技术栈选型

| 层面 | 选型 | 理由 |
|------|------|------|
| 框架 | Vue 3 + Composition API | 项目约定，生态成熟 |
| 构建 | Vite 5 | 快速HMR，原生ESM |
| 语言 | TypeScript 5 | 类型安全，提升开发效率 |
| 样式 | Tailwind CSS 3 | 原子化CSS，快速构建温暖治愈风格 |
| 状态管理 | Pinia | Vue 3官方推荐，轻量 |
| 路由 | Vue Router 4 | 官方路由方案 |
| HTTP | Axios | 拦截器机制完善，便于Token管理 |
| WebSocket | 原生WebSocket | 需求简单，无需额外库 |
| 图表 | Chart.js | 性格参数雷达图、五行属性可视化 |
| 图标 | Lucide Icons | 轻量、风格统一 |
| 富文本 | — | 知识库使用纯文本textarea，无额外依赖 |

**备选方案**：
- Element Plus vs Tailwind CSS：Element Plus组件风格偏商务，不适合温暖治愈风，选择Tailwind自定义
- D3.js vs Chart.js：D3功能强大但学习成本高，Chart.js满足需求且轻量

### 2. 项目结构

```
ai-companion-web/
├── public/
├── src/
│   ├── api/                    # API层（Axios封装 + 各模块API）
│   │   ├── request.ts          # Axios实例、拦截器、Token刷新
│   │   ├── auth.ts             # 认证API
│   │   ├── user.ts             # 用户API
│   │   ├── aiPet.ts            # AI宠物API
│   │   ├── conversation.ts     # 对话API
│   │   ├── memory.ts           # 记忆API
│   │   └── knowledge.ts        # 知识库API
│   ├── components/             # 通用组件
│   │   ├── common/             # 基础UI组件
│   │   └── chat/               # 聊天相关组件
│   ├── composables/            # 组合式函数
│   │   ├── useAuth.ts          # 认证逻辑
│   │   ├── useWebSocket.ts     # WebSocket连接管理
│   │   └── usePagination.ts    # 分页逻辑
│   ├── layouts/                # 布局组件
│   │   ├── DefaultLayout.vue   # 默认布局（侧边栏+主内容）
│   │   └── AuthLayout.vue      # 登录/注册布局
│   ├── pages/                  # 页面组件
│   │   ├── Login.vue
│   │   ├── Register.vue
│   │   ├── Chat.vue            # 聊天主页（含宠物面板）
│   │   ├── PetCreate.vue       # 创建AI宠物
│   │   ├── PetList.vue         # 宠物列表
│   │   ├── Memory.vue          # 记忆查看
│   │   ├── Profile.vue         # 个人中心
│   │   └── Knowledge.vue       # 知识库管理
│   ├── router/                 # 路由配置
│   ├── stores/                 # Pinia状态管理
│   │   ├── auth.ts             # 认证状态
│   │   ├── chat.ts             # 聊天状态
│   │   ├── pet.ts              # 宠物状态
│   │   └── knowledge.ts        # 知识库状态
│   ├── types/                  # TypeScript类型定义
│   ├── utils/                  # 工具函数
│   ├── styles/                 # 全局样式、Tailwind配置
│   ├── App.vue
│   └── main.ts
├── index.html
├── vite.config.ts
├── tsconfig.json
├── tailwind.config.js
└── package.json
```

### 3. 路由设计

```
/ (redirect → /chat)
/login                    # 登录
/register                 # 注册
/chat                     # 聊天主页（默认页）
/pets                     # 宠物列表
/pets/create              # 创建宠物
/pets/:id                 # 宠物详情
/memory                   # 记忆查看
/profile                  # 个人中心
/knowledge                # 知识库管理
```

路由守卫：未登录用户重定向到 `/login`。

### 4. 聊天页面布局

聊天页面为三栏布局：

```
┌──────────┬────────────────────────┬──────────────┐
│ 对话列表  │      聊天消息区域       │  AI宠物面板   │
│          │                        │              │
│ +新建对话 │  [用户消息气泡]         │ 八字信息      │
│ 对话1    │  [AI回复气泡 - 流式]    │ 五行属性      │
│ 对话2    │                        │ 性格参数      │
│ 对话3    │  [输入框 + 发送]        │ 成长等级      │
│          │                        │ [切换宠物]    │
└──────────┴────────────────────────┴──────────────┘
```

- **左栏**（240px）：对话列表，按当前宠物分组，支持新建/删除/重命名
- **中栏**（flex-1）：聊天消息区域，支持流式渲染，底部输入框
- **右栏**（300px）：AI宠物面板，展示八字五行、性格参数雷达图、成长信息、宠物切换下拉

### 5. 视觉风格

**温暖治愈风**色彩体系：
- 主色：`#F5A623`（暖橙）— 温暖、陪伴
- 辅色：`#7EC8E3`（柔蓝）— 平静、信任
- 背景色：`#FFF8F0`（暖白）— 柔和舒适
- 卡片色：`#FFFFFF` — 干净
- 文字色：`#2D3436`（深灰）— 可读性
- 成功/积极：`#6BCB77`
- 警告：`#FFD93D`
- 错误：`#FF6B6B`

五行对应色：
- 金：`#F5A623`
- 木：`#6BCB77`
- 水：`#7EC8E3`
- 火：`#FF6B6B`
- 土：`#D4A574`

### 6. Token管理策略

- Web端使用 **HttpOnly Cookie** 存储Token，由后端登录接口设置，前端不直接操作Token
- Axios请求不手动注入 Authorization header，Cookie由浏览器自动携带
- 401响应时，提示用户重新登录（HttpOnly Cookie无法由前端刷新）
- WebSocket连接时token通过Cookie自动传递，或由后端提供独立接口获取WebSocket连接凭证
- Pinia 仅存储用户基本信息（id、nickname等），不存储Token

### 7. WebSocket连接管理

- 进入聊天页面时建立连接，离开时断开
- 断线自动重连（指数退避，最大间隔30秒）
- 消息幂等：客户端生成UUID作为message_id
- 流式消息：逐字渲染AI回复，`ai_complete`后显示情绪标签

### 8. 知识库管理设计

- 列表页：表格展示知识条目（标题、分类、更新时间、操作）
- 新增/编辑：纯文本输入（textarea），只存储文字内容
- 删除：二次确认弹窗
- 搜索：按标题/内容关键词搜索

## Risks / Trade-offs

- **[后端API未完全就绪]** → 前端先按API规范开发，不依赖后端即可运行（可临时Mock）
- **[WebSocket断连体验]** → 实现自动重连 + 断连提示，消息本地缓存防止丢失
- **[多宠物切换状态复杂度]** → 每个宠物独立的对话列表和WebSocket消息流，切换时重载对应数据
- **[Tailwind自定义成本]** → 通过统一的设计Token（CSS变量）保证一致性
- **[知识库Markdown编辑]** → 使用Markdown-it + 简单工具栏，避免引入重型富文本编辑器

## Open Questions

- 知识库分类体系是否需要支持多级分类？（建议MVP用平级分类）
- AI宠物创建时的出生时间是否支持手动输入农历？（建议MVP只支持公历）
