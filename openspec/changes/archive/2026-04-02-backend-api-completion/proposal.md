## Why

Web前端MVP开发需要对接后端API，但当前后端有多个Controller端点仅有桩代码（返回404/501），同时缺少用户注册、知识库管理等关键接口。需要补齐这些缺失的后端接口功能，才能让前端任务正常推进。

## What Changes

- 新增用户名密码注册接口 `POST /api/v1/auth/register`
- 实现Token刷新接口 `POST /api/v1/auth/refresh`
- 实现用户信息更新接口 `PUT /api/v1/users/me`
- 改造AI宠物接口为多宠物模式：`GET /api/v1/ai-pets` 返回宠物列表，MVP阶段每用户最多3个
- 实现获取宠物性格详情 `GET /api/v1/ai-pets/{id}/personality`
- 实现更新宠物信息 `PUT /api/v1/ai-pets/{id}`
- 实现手动添加记忆 `POST /api/v1/ai-pets/{id}/memories`
- 新增知识库CRUD接口：列表、新增、编辑、删除、搜索、分类查询

## Capabilities

### New Capabilities
- `user-registration`: 用户名密码注册功能，含重复用户名校验、BCrypt密码加密
- `knowledge-crud`: 知识库条目的增删改查接口，含分页、分类筛选、关键词搜索

### Modified Capabilities
- `auth-management`: 新增Token刷新逻辑；注册后自动登录返回JWT
- `user-management`: 实现用户资料更新（昵称、头像、性别）
- `ai-pet-management`: 从单宠物改为多宠物列表；实现性格详情和宠物更新接口；新增宠物数量上限校验
- `memory-management`: 实现手动添加记忆接口，含向量嵌入生成

## Impact

- **API层**：AuthController、UserController、AiPetController、MemoryController 修改；新增 KnowledgeController
- **应用层**：新增 KnowledgeService（CRUD）；UserService 新增 register 方法；AiPetService 调整为支持多宠物
- **基础设施层**：UserMapper 新增 selectByUsername；AiPetMapper 新增 countByUserId（已存在）；KnowledgeMapper 新增分页查询和CRUD方法
- **安全配置**：SecurityConfig 新增 `/api/v1/auth/register` 公开路径
- **数据库**：t_user 表确保 username 唯一索引；t_ai_pet 表确保每用户宠物数量上限
- **前端影响**：无破坏性变更，前端按新接口对接即可
