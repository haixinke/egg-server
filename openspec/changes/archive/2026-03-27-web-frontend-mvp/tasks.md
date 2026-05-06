## 1. 项目初始化

- [x] 1.1 使用 Vite 创建 Vue 3 + TypeScript 项目 `ai-companion-web/`
- [x] 1.2 安装依赖：Tailwind CSS、Pinia、Vue Router、Axios、Chart.js、Lucide Icons
- [x] 1.3 配置 Tailwind CSS，定义温暖治愈风色彩体系（主色、辅色、五行色）和CSS变量
- [x] 1.4 配置 Vite 开发代理到后端 `http://localhost:8080`
- [x] 1.5 搭建项目目录结构：api/、components/、composables/、layouts/、pages/、router/、stores/、types/、utils/、styles/
- [x] 1.6 封装 Axios 实例 `api/request.ts`，配置 Cookie 模式（不手动注入 Authorization header）、401 响应跳转登录、统一错误处理
- [x] 1.7 定义 TypeScript 类型 `types/`：User、AiPet、Conversation、Message、Memory、Knowledge 等

## 2. 路由和布局

- [x] 2.1 配置 Vue Router 路由表：/login、/register、/chat、/pets、/pets/create、/memory、/profile、/knowledge
- [x] 2.2 实现路由守卫：未登录重定向到 /login，已登录访问登录页重定向到 /chat
- [x] 2.3 实现 `AuthLayout.vue`：登录/注册页布局（居中卡片）
- [x] 2.4 实现 `DefaultLayout.vue`：主布局（顶部导航栏 + 侧边菜单 + 主内容区）

## 3. 用户认证（user-auth）

- [x] 3.1 实现登录页 `pages/Login.vue`：用户名密码表单、登录按钮、跳转注册链接
- [x] 3.2 实现注册页 `pages/Register.vue`：用户名、密码、确认密码表单、实时校验
- [x] 3.3 创建 `api/auth.ts`：登录、注册接口调用
- [x] 3.4 创建 `stores/auth.ts`：用户信息状态管理（不存 Token）、登录/登出 action
- [x] 3.5 创建 `api/user.ts`：获取/更新用户信息接口
- [x] 3.6 实现 `pages/Profile.vue`：展示和编辑用户信息（昵称、头像、性别）

## 4. AI宠物管理（ai-pet-management）

- [x] 4.1 创建 `api/aiPet.ts`：创建宠物、获取宠物列表、获取宠物详情、获取性格参数接口
- [x] 4.2 创建 `stores/pet.ts`：宠物列表状态、当前选中宠物、多宠物切换
- [x] 4.3 实现 `pages/PetList.vue`：宠物卡片列表，空状态引导页
- [x] 4.4 实现 `pages/PetCreate.vue`：宠物名称、出生时间（公历日期时间选择器）表单

## 5. 聊天功能（chat-interface）

- [x] 5.1 创建 `composables/useWebSocket.ts`：WebSocket 连接管理、自动重连（指数退避）、心跳保活（30s ping）、消息收发
- [x] 5.2 创建 `api/conversation.ts`：创建/获取/删除对话、获取/发送消息接口
- [x] 5.3 创建 `stores/chat.ts`：对话列表、当前对话、消息列表状态管理
- [x] 5.4 实现聊天消息组件：用户气泡（靠右）、AI气泡（靠左）、流式打字动画效果
- [x] 5.5 实现消息输入组件：textarea 输入框、发送按钮（Enter发送、Shift+Enter换行）、空消息禁用
- [x] 5.6 实现历史消息加载：进入对话自动加载最近50条、上拉加载更多
- [x] 5.7 实现情绪标签展示：AI回复完成后显示 emotion + score 标签

## 6. AI宠物面板（ai-pet-panel）

- [x] 6.1 实现八字信息组件：四柱八字（年柱、月柱、日柱、时柱）展示
- [x] 6.2 实现五行属性组件：主五行色彩标识、五行分布进度条
- [x] 6.3 实现性格参数雷达图：使用 Chart.js 绘制理性/共情/幽默三维雷达图
- [x] 6.4 实现成长信息组件：等级、经验值进度条、升级所需经验
- [x] 6.5 实现宠物切换组件：下拉选择其他宠物，切换后重新加载对话和性格数据
- [x] 6.6 AI回复完成后（ai_complete）自动刷新宠物性格参数

## 7. 对话管理（conversation-management）

- [x] 7.1 实现对话列表侧栏组件：对话标题、消息数量、最后消息时间，按宠物分组
- [x] 7.2 实现新建对话功能：点击按钮创建新对话，自动选中并清空消息区
- [x] 7.3 实现删除对话功能：删除按钮 + 确认弹窗
- [x] 7.4 实现重命名对话功能：双击标题进入编辑模式，Enter/失焦保存

## 8. 聊天页面集成（三栏布局）

- [x] 8.1 组装聊天页面 `pages/Chat.vue`：左栏对话列表（240px）+ 中栏消息区域（flex-1）+ 右栏宠物面板（300px）
- [x] 8.2 响应式适配：小屏幕下宠物面板可折叠/抽屉展示

## 9. 记忆查看（memory-explorer）

- [x] 9.1 创建 `api/memory.ts`：搜索记忆、获取记忆图谱、添加记忆接口
- [x] 9.2 实现 `pages/Memory.vue`：记忆列表（类型标签、主题、内容、重要度）、类型筛选（fact/emotion/event）
- [x] 9.3 实现记忆搜索功能：关键词输入 + 搜索结果展示
- [x] 9.4 实现记忆图谱展示：节点-连线关系图（使用 Chart.js 或 Canvas）
- [x] 9.5 实现手动添加记忆：表单（类型选择、主题、内容、重要度）

## 10. 知识库管理（knowledge-management）

- [x] 10.1 创建 `api/knowledge.ts`：知识条目列表、新增、编辑、删除、搜索接口
- [x] 10.2 创建 `stores/knowledge.ts`：知识列表状态管理
- [x] 10.3 实现知识库列表页 `pages/Knowledge.vue`：表格展示（标题、分类、更新时间、操作列）、分页
- [x] 10.4 实现新增知识条目：表单弹窗（标题、分类、纯文本内容 textarea）、必填校验
- [x] 10.5 实现编辑知识条目：复用新增表单，回填已有数据
- [x] 10.6 实现删除知识条目：删除按钮 + 二次确认弹窗
- [x] 10.7 实现知识库搜索：关键词过滤列表
