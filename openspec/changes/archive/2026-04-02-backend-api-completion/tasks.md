## 1. 用户注册

- [x] 1.1 新增 `RegisterRequest` DTO（username、password、nickname）
- [x] 1.2 `UserService` 新增 `register()` 方法：校验用户名唯一 → BCrypt加密 → 创建用户 → 生成JWT
- [x] 1.3 `AuthController` 新增 `POST /api/v1/auth/register` 端点
- [x] 1.4 `SecurityConfig` 新增 `/api/v1/auth/register` 到 permitAll
- [x] 1.5 确保 `t_user` 表 username 字段有唯一索引（如没有则新增SQL迁移）

## 2. Token刷新

- [x] 2.1 `AuthController` 实现 `POST /api/v1/auth/refresh`：验证 refreshToken → 生成新 accessToken
- [x] 2.2 确认 JwtUtil 支持 refreshToken 验证和生成逻辑

## 3. 用户信息更新

- [x] 3.1 新增 `UpdateUserRequest` DTO（nickname、avatarUrl、gender，均为可选）
- [x] 3.2 `UserController` 实现 `PUT /api/v1/users/me`：调用 `userService.updateUser()` → 返回 `UserInfoResponse`

## 4. AI宠物多宠物改造

- [x] 4.1 `AiPetController` 改造 `GET /api/v1/ai-pets`：调用 `aiPetService.getAiPetsByUserId()` 返回列表
- [x] 4.2 `POST /api/v1/ai-pets` 创建前增加数量校验：`countByUserId(userId) >= 3` 则拒绝
- [x] 4.3 保留 `GET /api/v1/ai-pets/mine` 兼容路径（返回列表第一个元素）

## 5. 宠物性格详情和更新

- [x] 5.1 `AiPetController` 实现 `GET /api/v1/ai-pets/{id}/personality`：所有权校验 → 返回性格详情
- [x] 5.2 新增 `UpdateAiPetRequest` DTO（name、birthDatetime，均为可选）
- [x] 5.3 `AiPetService` 新增 `updateAiPet()` 方法：更新名称/出生时间（如出生时间变化则重新计算八字五行）
- [x] 5.4 `AiPetController` 实现 `PUT /api/v1/ai-pets/{id}`：所有权校验 → 更新 → 返回

## 6. 手动添加记忆

- [x] 6.1 `MemoryService` 新增 `addManualMemory()` 方法：创建 Memory 实体 → EmbeddingService 生成向量 → 保存
- [x] 6.2 `MemoryController` 实现 `POST /api/v1/ai-pets/{id}/memories`：所有权校验 → 调用 service → 返回 MemoryVO

## 7. 知识库CRUD

- [x] 7.1 新增 `CreateKnowledgeRequest` DTO（category、title、content 必填；tags、reference 可选）
- [x] 7.2 新增 `UpdateKnowledgeRequest` DTO（与 Create 类似，所有字段可选）
- [x] 7.3 新增 `KnowledgeService` 接口：create、getById、update、delete、list、getCategories
- [x] 7.4 实现 `KnowledgeServiceImpl`：CRUD + 分页 + 向量嵌入生成
- [x] 7.5 `KnowledgeMapper` 补充分页查询方法（selectPageWithFilter）
- [x] 7.6 新增 `KnowledgeController`：GET /knowledge、GET /knowledge/{id}、POST /knowledge、PUT /knowledge/{id}、DELETE /knowledge/{id}、GET /knowledge/categories
- [x] 7.7 `SecurityConfig` 新增 `/api/v1/knowledge/**` 认证路径
