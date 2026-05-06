## Why

AI情感陪伴产品目前仅有后端API和微信小程序规划，缺少Web端前端。Web端面向两类用户：**普通用户**（体验AI情感陪伴）和**内部管理人员/产品人员**（管理知识库内容）。Web端需要提供完整的用户功能和内部知识库管理功能。AI聊天页面需要创新性地展示AI宠物的八字五行和实时性格参数，让用户直观感受到AI的独特性和成长性。

## What Changes

- 新建独立Web前端项目（`ai-companion-web/`），基于 Vue 3 + Vite + TypeScript + Tailwind CSS + Pinia
- 实现完整MVP页面：注册/登录（用户名密码）、创建AI宠物、聊天（WebSocket流式）、对话历史、记忆查看、个人中心、内部知识库管理
- 内部知识库管理：展示知识库内容列表，支持新增、编辑、删除知识条目，面向内部管理人员和产品人员
- 一个用户可以创建多个AI宠物，在聊天窗口中可以切换不同AI宠物进行对话
- AI聊天页面增加AI宠物面板，实时展示当前聊天宠物的八字、五行属性、性格参数（理性/共情/幽默）
- 温暖治愈系视觉风格，柔和色调，情感陪伴产品调性
- 对接已实现的后端REST API和WebSocket接口

## Capabilities

### New Capabilities

- `user-auth`: 用户名密码注册/登录、Token管理（HttpOnly Cookie + Bearer双模式）、自动刷新、路由守卫
- `ai-pet-management`: AI宠物创建（设置名称、出生时间）、宠物列表管理、多宠物切换、宠物详情查看
- `chat-interface`: AI聊天核心界面，WebSocket流式消息、消息气泡、打字动画、情绪标签、聊天中切换AI宠物
- `ai-pet-panel`: AI宠物八字五行展示、实时性格参数可视化（雷达图/进度条）、五行属性面板、成长等级
- `conversation-management`: 对话列表（按宠物分组）、创建/删除/重命名对话、对话历史分页加载
- `memory-explorer`: 记忆列表（fact/emotion/event）、记忆图谱可视化、记忆搜索
- `user-profile`: 个人信息编辑、头像上传、个人中心
- `knowledge-management`: 内部知识库管理，知识条目的列表展示、新增、编辑、删除，面向内部人员使用（无权限控制）

### Modified Capabilities

（无已有前端spec需要修改）

## Impact

- **新增代码**：`ai-companion-web/` 独立前端项目
- **API依赖**：对接后端全部REST API（auth、users、ai-pets、conversations、memories）和WebSocket
- **构建工具**：Vite + TypeScript，需配置代理到后端开发服务器
- **第三方依赖**：Tailwind CSS（样式）、Pinia（状态管理）、vue-router（路由）、可能的图表库（性格参数可视化）
- **部署**：Nginx静态托管或与后端集成部署
