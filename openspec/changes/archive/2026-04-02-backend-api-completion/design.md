## Context

当前后端已有6个Controller（Auth、User、AiPet、Memory、Conversation、Message）和1个WebSocket Handler。其中13个端点已完整实现，6个端点仅有桩代码返回404/501。此外缺少用户注册接口和知识库管理Controller。

**现有基础**：
- `UserService` 已有 `loginByWeb()`、`getUserInfo()`、`updateUser()` 方法
- `AiPetService` 已有 `createAiPet()`、`getAiPetsByUserId()`、`getAiPetById()` 方法
- `MemoryService` 已有 `extractAndSaveMemories()`、`searchRelevantMemories()`、`getMemoryGraph()` 方法
- `KnowledgeRetrievalService` 已有完整的检索功能（向量搜索、分类搜索、关键词搜索）
- Knowledge 实体、Mapper、VO 等基础设施已就绪，仅缺 CRUD Service 和 Controller

**约束**：
- 必须保持与已实现接口的兼容性（无破坏性变更）
- 遵循现有分层架构：Controller → Service → Mapper/Repository
- 认证模式统一：用户/AI宠物/记忆模块用 `X-User-Id`，对话/消息模块用 `Authorization: Bearer`

## Goals / Non-Goals

**Goals:**
- 补齐所有高优先级和中优先级缺失接口
- 将AI宠物从单宠物模式改造为多宠物列表模式
- 新增知识库CRUD接口，复用现有 `KnowledgeRetrievalService`
- 所有新增接口遵循现有API规范（统一响应格式、错误码、认证方式）

**Non-Goals:**
- 不修改已实现的接口行为
- 不引入新的外部依赖
- 不实现知识库的批量导入、向量嵌入批量生成（后续迭代）
- 不实现用户权限分级（MVP阶段所有登录用户权限相同）

## Decisions

### 1. 用户注册接口设计

**决策**：新增 `POST /api/v1/auth/register`，接受 username + password + nickname（可选），注册成功后自动登录返回JWT。

**理由**：
- 注册后自动登录减少前端一步操作，提升用户体验
- `UserService` 已有 `createUser()` 方法，仅需新增注册业务逻辑
- 密码使用 BCrypt 加密，与现有 `loginByWeb()` 保持一致

**替代方案**：
- 手机号+验证码注册 → MVP阶段避免引入短信服务商依赖
- OAuth第三方登录 → 已有微信登录，用户名密码作为补充通道

**实现要点**：
- 新增 `RegisterRequest` DTO：username(@NotBlank)、password(@NotBlank @Size(min=6,max=20))、nickname(可选)
- 新增 `UserService.register()`：校验用户名唯一 → BCrypt加密 → 创建用户 → 生成JWT
- `SecurityConfig` 新增 `/api/v1/auth/register` 到 permitAll 列表
- `t_user` 表确保 username 字段有唯一索引

### 2. Token刷新接口

**决策**：实现 `POST /api/v1/auth/refresh`，通过 refreshToken 换取新的 accessToken。

**实现要点**：
- `AuthController` 已有 `RefreshTokenRequest` 内部 record 定义
- 从请求体获取 refreshToken → 验证有效性 → 生成新 accessToken
- refreshToken 有效期7天，accessToken 有效期30分钟（保持现有配置）
- 需确认当前 JWT 工具类是否支持 refreshToken 验证（查看 JwtUtil）

### 3. 用户信息更新

**决策**：实现 `PUT /api/v1/users/me`，复用 `UserService.updateUser()` 方法。

**实现要点**：
- 新增 `UpdateUserRequest` DTO：nickname、avatarUrl、gender（均为可选）
- `UserController` 从 `X-User-Id` 获取 userId → 调用 service → 返回更新后的 `UserInfoResponse`
- `UserService.updateUser()` 已实现，仅需 Controller 层对接

### 4. 多宠物列表改造

**决策**：将 `GET /api/v1/ai-pets/mine`（返回单个宠物）改为 `GET /api/v1/ai-pets`（返回宠物列表），MVP阶段每用户最多3个宠物。

**理由**：
- `AiPetService.getAiPetsByUserId()` 方法已存在，可直接使用
- `AiPetMapper.countByUserId()` 方法已存在，可用于数量上限校验
- 前端需要多宠物切换功能

**替代方案**：
- 保留 `/mine` 新增 `/list` → 增加冗余，不如直接改造
- 每用户无限宠物 → MVP阶段控制复杂度，限制3个

**实现要点**：
- `GET /api/v1/ai-pets` → 返回 `List<AiPetInfoResponse>`
- `POST /api/v1/ai-pets` 创建前增加数量校验：`countByUserId(userId) >= 3` 则拒绝
- 前端已实现的 `/mine` 路径保留为兼容别名（重定向到 `/`）

### 5. 宠物性格详情和更新

**决策**：实现 `GET /api/v1/ai-pets/{id}/personality` 和 `PUT /api/v1/ai-pets/{id}`。

**实现要点**：
- 性格详情：复用 `AiPetInfoResponse`，返回八字、五行、性格三维参数、等级、经验值、升级所需经验
- 更新宠物：新增 `UpdateAiPetRequest` DTO（name、birthDatetime，均为可选）
- 所有权校验：`AiPetService.isAiPetOwnedByUser()` 已存在

### 6. 手动添加记忆

**决策**：实现 `POST /api/v1/ai-pets/{id}/memories`，添加记忆时同步生成向量嵌入。

**实现要点**：
- `MemoryController` 已有 `AddMemoryRequest` record 定义（memoryType、subject、content、importance）
- 新增 `MemoryService.addManualMemory()`：创建 Memory 实体 → 调用 `EmbeddingService` 生成向量 → 保存
- 复用 `MemoryServiceImpl` 中已有的向量嵌入生成逻辑

### 7. 知识库CRUD接口

**决策**：新增 `KnowledgeController` 和 `KnowledgeService`，提供完整CRUD + 分页搜索。

**模块分层**：
```
KnowledgeController (api模块)
    ↓
KnowledgeService (application模块，新增)
    ↓
KnowledgeMapper (infrastructure模块，已有，需补充方法)
```

**接口设计**：

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/v1/knowledge` | 分页列表（支持 category、keyword 筛选） |
| GET | `/api/v1/knowledge/{id}` | 获取单条详情 |
| POST | `/api/v1/knowledge` | 新增知识条目 |
| PUT | `/api/v1/knowledge/{id}` | 编辑知识条目 |
| DELETE | `/api/v1/knowledge/{id}` | 删除知识条目 |
| GET | `/api/v1/knowledge/categories` | 获取所有分类列表 |

**实现要点**：
- 新增 `KnowledgeService` 接口和实现，CRUD 方法
- 新增 `CreateKnowledgeRequest`、`UpdateKnowledgeRequest` DTO
- `KnowledgeMapper` 补充 `selectByIdWithPagination` 等分页查询方法
- 新增知识条目时生成向量嵌入（调用 `EmbeddingService`）
- 编辑知识条目后重新生成向量嵌入
- 复用 `KnowledgeRetrievalService` 的搜索能力
- SecurityConfig 新增 `/api/v1/knowledge/**` 认证路径

## Risks / Trade-offs

| 风险 | 影响 | 缓解措施 |
|------|------|----------|
| 多宠物改造影响现有前端 | 中 | 保留 `/mine` 兼容路径，返回列表的第一个元素（如有） |
| 知识库向量嵌入生成耗时 | 中 | 新增/编辑时异步生成嵌入，先保存文本内容 |
| Token刷新安全性 | 低 | refreshToken 存储在数据库或Redis黑名单，支持主动失效 |
| 注册接口被滥用 | 低 | 后续迭代添加限流和验证码，MVP阶段暂不处理 |
