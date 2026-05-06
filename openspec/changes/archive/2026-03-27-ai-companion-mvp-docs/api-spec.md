# AI情感陪伴产品 - API规范文档

## API概览

### 基础URL

```
开发环境：http://localhost:8080/api/v1
生产环境：https://api.ai-companion.com/api/v1
```

### 通用响应格式

所有REST API统一使用以下响应格式：

```json
{
  "code": 200,
  "message": "success",
  "data": {},
  "timestamp": 1640000000000
}
```

**状态码说明**：
- `200`: 成功
- `400`: 请求参数错误
- `401`: 未认证
- `403`: 无权限
- `404`: 资源不存在
- `429`: 请求过于频繁（限流）
- `500`: 服务器内部错误

### 认证方式

**支持多种认证方式**：

1. **JWT Token（Authorization Header）**：
   ```
   Authorization: Bearer <token>
   ```
   适用于：对话、消息等模块

2. **自定义Header（X-User-Id）**：
   ```
   X-User-Id: <user_id>
   ```
   适用于：用户、AI宠物等模块（内部认证）

3. **JWT Token（HttpOnly Cookie）**：Web端可选，Token存储在Cookie自动携带

**后端认证优先级**：Authorization Header > Cookie > X-User-Id

### 限流策略

| 接口类型 | 限制 |
|---------|------|
| 聊天接口 | 60次/分钟 |
| 搜索接口 | 30次/分钟 |
| 其他接口 | 100次/分钟 |

超过限流返回：
```json
{
  "code": 429,
  "message": "Too many requests",
  "data": {
    "retry_after": 30
  },
  "timestamp": 1640000000000
}
```

## REST API接口

### 1. 认证授权模块

#### 1.1 微信小程序登录

**接口**：`POST /api/v1/auth/wx-mini-login`

**请求参数**：
```json
{
  "code": "微信授权code（必填）",
  "unionid": "微信UnionID（可选，开放平台账号下唯一）",
  "nickname": "用户昵称（可选）",
  "avatarUrl": "用户头像URL（可选）",
  "gender": 1
}
```

**响应数据**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "accessToken": "JWT访问令牌",
    "refreshToken": "JWT刷新令牌",
    "tokenType": "Bearer",
    "expiresIn": 1800,
    "userId": 123,
    "aiPetId": null,
    "newUser": false,
    "hasAiPet": false
  },
  "timestamp": "2026-01-01T00:00:00"
}
```

#### 1.2 用户注册

**接口**：`POST /api/v1/auth/register`

**请求参数**：
```json
{
  "username": "用户名（必填，3-32个字符）",
  "password": "密码（必填，6-20个字符）",
  "nickname": "昵称（可选，最多32个字符）"
}
```

**响应数据**：同 1.1 微信小程序登录响应格式（`LoginResponse`）。

#### 1.3 Web端用户名密码登录

**接口**：`POST /api/v1/auth/web-login`

**请求参数**：
```json
{
  "username": "用户名（必填）",
  "password": "密码（必填）"
}
```

**响应数据**：同 1.1 微信小程序登录响应格式（`LoginResponse`）。

#### 1.4 刷新Token

**接口**：`POST /api/v1/auth/refresh`

**请求参数**：
```json
{
  "refreshToken": "刷新令牌"
}
```

**响应数据**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "accessToken": "新的访问令牌",
    "refreshToken": "原刷新令牌",
    "tokenType": "Bearer",
    "expiresIn": 1800,
    "userId": 123,
    "aiPetId": null,
    "newUser": false,
    "hasAiPet": false
  },
  "timestamp": "2026-01-01T00:00:00"
}
```

#### 1.5 登出

**接口**：`POST /api/v1/auth/logout`

**响应数据**：
```json
{
  "code": 200,
  "message": "success",
  "data": null,
  "timestamp": "2026-01-01T00:00:00"
}
```

### 2. 用户模块

#### 2.1 获取用户信息

**接口**：`GET /api/v1/users/me`

**认证方式**：通过 `X-User-Id` header 传递用户ID

**请求头**：
```
X-User-Id: 123
```

**响应数据**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 123,
    "wechatOpenid": "oxxxxxxx",
    "nickname": "用户昵称",
    "avatarUrl": "头像URL",
    "gender": 1,
    "genderDescription": "男",
    "birthDate": "1990-01-01",
    "createdAt": "2026-01-01T00:00:00",
    "aiPetId": null,
    "aiPetName": null,
    "aiPetLevel": null
  },
  "timestamp": "2026-01-01T00:00:00"
}
```

**字段说明**：
- `gender`: 0-未知 1-男 2-女
- `aiPetId`/`aiPetName`/`aiPetLevel`: 用户已创建AI宠物时返回对应值，否则为 null

#### 2.2 更新用户资料

**接口**：`PUT /api/v1/users/me`

**认证方式**：通过 `X-User-Id` header 传递用户ID

**请求头**：
```
X-User-Id: 123
```

**请求参数**：
```json
{
  "nickname": "新昵称（可选，最多64个字符）",
  "avatarUrl": "新头像URL（可选，最多512个字符）",
  "gender": 1,
  "birthDate": "1990-01-01（可选）"
}
```

**字段说明**：
- `gender`: 0-未知 1-男 2-女
- 所有字段均为可选，只传需要更新的字段

**响应数据**：返回更新后的用户信息（同 2.1）

### 3. AI宠物模块

#### 3.1 获取AI宠物列表

**接口**：`GET /api/v1/ai-pets`

**认证方式**：通过 `X-User-Id` header 传递用户ID

**请求头**：
```
X-User-Id: 123
```

**响应数据**：
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 456,
      "name": "小智",
      "birthDatetime": "2026-01-01T12:00:00",
      "eightChar": "甲子 乙丑 丙寅 丁卯",
      "mainElement": "水",
      "mainElementDescription": "水主智，性格聪明灵活",
      "personality": {
        "rationality": 0.7,
        "empathy": 0.8,
        "humor": 0.6
      },
      "level": 4,
      "experience": 350,
      "nextLevelExperience": 500,
      "createdAt": "2026-01-01T00:00:00"
    }
  ],
  "timestamp": "2026-01-01T00:00:00"
}
```

#### 3.2 创建AI宠物

**接口**：`POST /api/v1/ai-pets`

**认证方式**：通过 `X-User-Id` header 传递用户ID

**请求头**：
```
X-User-Id: 123
```

**请求参数**：
```json
{
  "name": "AI宠物的名字（必填，最多64个字符）",
  "birthDatetime": "2026-01-01T12:00:00（必填，用于八字计算）",
  "autoCalculateEightChar": true
}
```

**字段说明**：
- `autoCalculateEightChar`: 是否自动计算八字，默认 true

**响应数据**：返回创建的AI宠物信息（`AiPetInfoResponse`，同 3.1 列表中的单个对象）

#### 3.3 获取我的AI宠物

**接口**：`GET /api/v1/ai-pets/mine`

**认证方式**：通过 `X-User-Id` header 传递用户ID

**请求头**：
```
X-User-Id: 123
```

**说明**：获取当前用户的第一个（活跃）AI宠物。

**响应数据**：返回单个 `AiPetInfoResponse` 对象（同 3.1 列表中的单个对象）

#### 3.4 获取AI性格详情

**接口**：`GET /api/v1/ai-pets/{id}/personality`

**认证方式**：通过 `X-User-Id` header 传递用户ID

**请求头**：
```
X-User-Id: 123
```

**路径参数**：
- `id`: AI宠物ID

**响应数据**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "aiPetId": 456,
    "mainElement": "水",
    "mainElementDescription": "水主智，性格聪明灵活",
    "eightChar": "甲子 乙丑 丙寅 丁卯",
    "personality": {
      "rationality": 0.72,
      "empathy": 0.85,
      "humor": 0.63
    },
    "elementTraits": {
      "metal": 0.1,
      "wood": 0.1,
      "water": 0.6,
      "fire": 0.1,
      "earth": 0.1
    },
    "level": 4,
    "experience": 350,
    "nextLevelExp": 500,
    "growthStage": "成长期"
  },
  "timestamp": "2026-01-01T00:00:00"
}
```

**字段说明**：
- `elementTraits`: 五行属性分布，主五行元素值为 0.6，其余为 0.1
- `growthStage`: 根据等级划分，level<5 为"萌芽期"，5-9 为"成长期"，10-19 为"成熟期"，20+ 为"智者期"

#### 3.5 更新AI宠物信息

**接口**：`PUT /api/v1/ai-pets/{id}`

**认证方式**：通过 `X-User-Id` header 传递用户ID

**请求头**：
```
X-User-Id: 123
```

**路径参数**：
- `id`: AI宠物ID

**请求参数**：
```json
{
  "name": "新名字（可选，最多64个字符）",
  "birthDatetime": "2026-01-01T12:00:00（可选）"
}
```

**响应数据**：返回更新后的AI宠物信息（`AiPetInfoResponse`，同 3.1 列表中的单个对象）

### 4. 对话模块

#### 4.1 创建对话会话

**接口**：`POST /api/v1/conversations`

**认证方式**：通过 `Authorization` header 传递JWT Token

**请求头**：
```
Authorization: Bearer <token>
```

**请求参数**：
```json
{
  "aiPetId": 456,
  "title": "对话标题（可选，为空时自动生成，最多256个字符）"
}
```

**响应数据**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 789,
    "aiPetId": 456,
    "title": "对话标题",
    "messageCount": 0,
    "lastMessageAt": null,
    "createdAt": "2026-01-01T00:00:00",
    "updatedAt": "2026-01-01T00:00:00"
  },
  "timestamp": "2026-01-01T00:00:00"
}
```

#### 4.2 获取对话列表

**接口**：`GET /api/v1/conversations`

**认证方式**：通过 `Authorization` header 传递JWT Token

**请求头**：
```
Authorization: Bearer <token>
```

**查询参数**：
- `page`: 页码（默认1，最小1）
- `size`: 每页数量（默认20，最大100）

**响应数据**：
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 789,
      "aiPetId": 456,
      "title": "对话标题",
      "messageCount": 25,
      "lastMessageAt": "2026-01-15T10:30:00",
      "createdAt": "2026-01-01T00:00:00",
      "updatedAt": "2026-01-15T10:30:00"
    }
  ],
  "timestamp": "2026-01-01T00:00:00"
}
```

#### 4.3 获取对话详情

**接口**：`GET /api/v1/conversations/{id}`

**认证方式**：通过 `Authorization` header 传递JWT Token

**请求头**：
```
Authorization: Bearer <token>
```

**路径参数**：
- `id`: 对话ID

**响应数据**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 789,
    "userId": 123,
    "aiPetId": 456,
    "title": "对话标题",
    "messageCount": 25,
    "lastMessageAt": "2026-01-15T10:30:00",
    "createdAt": "2026-01-01T00:00:00",
    "updatedAt": "2026-01-15T10:30:00"
  },
  "timestamp": "2026-01-01T00:00:00"
}
```

**字段说明**：`ConversationDetailResponse` 比列表多返回 `userId` 和 `lastMessageAt` 字段。

#### 4.4 更新对话标题

**接口**：`PUT /api/v1/conversations/{id}/title`

**认证方式**：通过 `Authorization` header 传递JWT Token

**请求头**：
```
Authorization: Bearer <token>
```

**路径参数**：
- `id`: 对话ID

**请求参数**：
```json
{
  "title": "新的对话标题（必填，最多256个字符）"
}
```

**响应数据**：
```json
{
  "code": 200,
  "message": "success",
  "data": null,
  "timestamp": "2026-01-01T00:00:00"
}
```

#### 4.5 发送消息（非流式）

**接口**：`POST /api/v1/conversations/{id}/messages`

**认证方式**：通过 `Authorization` header 传递JWT Token

**请求头**：
```
Authorization: Bearer <token>
```

**路径参数**：
- `id`: 对话ID

**请求参数**：
```json
{
  "content": "用户消息内容（必填，最多5000个字符）",
  "messageId": "client-uuid-12345（必填，用于幂等性，最多64个字符）"
}
```

**响应数据**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "userMessageId": 1000,
    "aiMessageId": 1001,
    "aiContent": "AI回复内容",
    "createdAt": "2026-01-15T10:30:00"
  },
  "timestamp": "2026-01-01T00:00:00"
}
```

**字段说明**：
- `userMessageId`: 保存的用户消息ID
- `aiMessageId`: AI回复的消息ID
- `aiContent`: AI回复的完整内容

#### 4.6 获取对话历史

**接口**：`GET /api/v1/conversations/{id}/messages`

**认证方式**：通过 `Authorization` header 传递JWT Token

**请求头**：
```
Authorization: Bearer <token>
```

**路径参数**：
- `id`: 对话ID

**查询参数**：
- `page`: 页码（默认1，最小1）
- `size`: 每页数量（默认50，最大100）

**响应数据**：
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 1000,
      "conversationId": 789,
      "role": 1,
      "content": "用户消息",
      "emotionScore": null,
      "emotionType": null,
      "createdAt": "2026-01-15T10:29:00"
    },
    {
      "id": 1001,
      "conversationId": 789,
      "role": 2,
      "content": "AI回复",
      "emotionScore": 0.75,
      "emotionType": "happy",
      "createdAt": "2026-01-15T10:30:00"
    }
  ],
  "timestamp": "2026-01-01T00:00:00"
}
```

**字段说明**：
- `role`: 1-用户 2-AI
- `emotionScore`: 情绪分数（-1到1），无情绪分析时为 null
- `emotionType`: 情绪类型（如 happy、sad、angry），无情绪分析时为 null

#### 4.7 删除对话

**接口**：`DELETE /api/v1/conversations/{id}`

**认证方式**：通过 `Authorization` header 传递JWT Token

**请求头**：
```
Authorization: Bearer <token>
```

**路径参数**：
- `id`: 对话ID

**响应数据**：
```json
{
  "code": 200,
  "message": "success",
  "data": null,
  "timestamp": "2026-01-01T00:00:00"
}
```

### 5. 记忆模块

#### 5.1 获取AI记忆列表

**接口**：`GET /api/v1/ai-pets/{id}/memories`

**认证方式**：通过 `X-User-Id` header 传递用户ID

**请求头**：
```
X-User-Id: 123
```

**路径参数**：
- `id`: AI宠物ID

**查询参数**：
- `memoryType`: 记忆类型（fact/emotion/event，可选）

**响应数据**：
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 201,
      "memoryType": "fact",
      "subject": "工作",
      "content": "用户在互联网公司做产品经理",
      "importance": 0.85,
      "mentionedCount": 12,
      "lastMentionedAt": "2026-01-14T15:20:00",
      "createdAt": "2026-01-01T10:00:00",
      "updatedAt": "2026-01-14T15:20:00"
    }
  ],
  "timestamp": "2026-01-01T00:00:00"
}
```

#### 5.2 搜索AI记忆

**接口**：`GET /api/v1/ai-pets/{id}/memories/search`

**认证方式**：通过 `X-User-Id` header 传递用户ID

**请求头**：
```
X-User-Id: 123
```

**路径参数**：
- `id`: AI宠物ID

**查询参数**：
- `query`: 搜索关键词（必填）
- `memoryType`: 记忆类型（fact/emotion/event，可选）
- `page`: 页码（默认1，最小1）
- `size`: 每页数量（默认20，最大100）

**响应数据**：返回 `List<MemoryVO>`（同 5.1 列表中的单个对象）

#### 5.3 获取记忆图谱

**接口**：`GET /api/v1/ai-pets/{id}/memories/graph`

**认证方式**：通过 `X-User-Id` header 传递用户ID

**请求头**：
```
X-User-Id: 123
```

**路径参数**：
- `id`: AI宠物ID

**响应数据**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "nodes": [
      {
        "id": 201,
        "label": "工作",
        "memoryType": "fact",
        "subject": "工作",
        "content": "用户在互联网公司做产品经理",
        "importance": 0.85,
        "createdAt": "2026-01-01T10:00:00",
        "size": 20,
        "color": "#4CAF50"
      }
    ],
    "edges": [
      {
        "id": 1,
        "source": 201,
        "target": 202,
        "relationType": "related",
        "label": "相关",
        "weight": 0.9
      }
    ],
    "nodeCount": 15,
    "edgeCount": 12
  },
  "timestamp": "2026-01-01T00:00:00"
}
```

**字段说明**：
- **Node**:
  - `id`: 记忆ID（Long）
  - `memoryType`: 记忆类型枚举（fact/emotion/event）
  - `size`: 节点大小（根据 importance 计算）
  - `color`: 节点颜色（根据 memoryType 区分）
- **Edge**:
  - `source`/`target`: 源/目标记忆ID（Long）
  - `relationType`: 关系类型枚举
  - `weight`: 边权重（影响粗细）

#### 5.4 手动添加记忆

**接口**：`POST /api/v1/ai-pets/{id}/memories`

**认证方式**：通过 `X-User-Id` header 传递用户ID

**请求头**：
```
X-User-Id: 123
```

**路径参数**：
- `id`: AI宠物ID

**请求参数**：
```json
{
  "memoryType": "fact",
  "subject": "记忆主体",
  "content": "记忆内容详细描述",
  "importance": 0.8
}
```

**响应数据**：返回创建的 `MemoryVO` 对象（同 5.1 列表中的单个对象）

### 6. 知识库模块

知识库管理接口，用于管理情感心理学、生活哲学、八字五行等知识条目。

#### 6.1 查询知识列表

**接口**：`GET /api/v1/knowledge`

**查询参数**：
- `category`: 知识分类（可选，如 psychology/philosophy/bazi）
- `keyword`: 搜索关键词（可选）
- `page`: 页码（默认1，最小1）
- `size`: 每页数量（默认20，最大100）

**响应数据**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [
      {
        "id": 1,
        "category": "psychology",
        "subcategory": "emotional_support",
        "title": "同理心倾听",
        "content": "积极倾听包括...",
        "tags": ["empathy", "communication"],
        "reference": "来源：心理学今日",
        "createdAt": "2026-01-01T00:00:00"
      }
    ],
    "total": 50
  },
  "timestamp": "2026-01-01T00:00:00"
}
```

#### 6.2 获取所有分类

**接口**：`GET /api/v1/knowledge/categories`

**响应数据**：
```json
{
  "code": 200,
  "message": "success",
  "data": ["psychology", "philosophy", "bazi"],
  "timestamp": "2026-01-01T00:00:00"
}
```

#### 6.3 获取知识详情

**接口**：`GET /api/v1/knowledge/{id}`

**路径参数**：
- `id`: 知识ID

**响应数据**：返回单个 `KnowledgeVO` 对象（同 6.1 列表中的单个对象）

#### 6.4 创建知识

**接口**：`POST /api/v1/knowledge`

**请求参数**：
```json
{
  "category": "psychology（必填，最多64个字符）",
  "subcategory": "emotional_support（可选，最多64个字符）",
  "title": "知识标题（必填，最多256个字符）",
  "content": "知识内容（必填）",
  "tags": ["empathy", "communication"],
  "reference": "引用来源（可选，最多512个字符）"
}
```

**响应数据**：返回创建的 `KnowledgeVO` 对象

#### 6.5 更新知识

**接口**：`PUT /api/v1/knowledge/{id}`

**路径参数**：
- `id`: 知识ID

**请求参数**：
```json
{
  "category": "psychology（可选，最多64个字符）",
  "subcategory": "emotional_support（可选，最多64个字符）",
  "title": "知识标题（可选，最多256个字符）",
  "content": "知识内容（可选）",
  "tags": ["empathy", "communication"],
  "reference": "引用来源（可选，最多512个字符）"
}
```

**响应数据**：返回更新后的 `KnowledgeVO` 对象

#### 6.6 删除知识

**接口**：`DELETE /api/v1/knowledge/{id}`

**路径参数**：
- `id`: 知识ID

**响应数据**：
```json
{
  "code": 200,
  "message": "success",
  "data": null,
  "timestamp": "2026-01-01T00:00:00"
}
```

## WebSocket API

### 连接URL

```
ws://localhost:8080/ws?token={jwt_token}
```

### 消息协议

所有消息使用 camelCase 字段命名。

#### 客户端 → 服务端

**基类字段（ClientMessage）**：
- `type`: 消息类型（string）
- `conversationId`: 对话ID（Long）
- `timestamp`: 客户端时间戳（Long）

**发送消息（type: "message"）**：
```json
{
  "type": "message",
  "conversationId": 789,
  "content": "用户消息内容",
  "messageId": "client-uuid-12345"
}
```

**心跳（type: "ping"）**：
```json
{
  "type": "ping",
  "conversationId": null,
  "timestamp": 1640000000000
}
```

#### 服务端 → 客户端

**基类字段（ServerMessage）**：
- `type`: 消息类型（string）
- `conversationId`: 对话ID（Long，心跳和错误消息可能为 null）

**AI回复Token流（type: "ai_token"）**：
```json
{
  "type": "ai_token",
  "conversationId": 789,
  "messageId": 1001,
  "token": "我",
  "isEnd": false
}
```

**AI回复完成（type: "ai_complete"）**：
```json
{
  "type": "ai_complete",
  "conversationId": 789,
  "userMessageId": 1000,
  "aiMessageId": 1001,
  "fullContent": "AI的完整回复内容"
}
```

**错误消息（type: "error"）**：
```json
{
  "type": "error",
  "conversationId": 789,
  "errorCode": "CHAT_ERROR",
  "errorMessage": "消息处理失败: ..."
}
```

**心跳响应（type: "pong"）**：
```json
{
  "type": "pong",
  "conversationId": null,
  "serverTimestamp": 1640000000000
}
```

### 消息类型定义

| 类型 | 方向 | 说明 |
|------|------|------|
| `message` | 客户端→服务端 | 发送消息 |
| `ai_token` | 服务端→客户端 | AI回复Token流 |
| `ai_complete` | 服务端→客户端 | AI回复完成 |
| `error` | 服务端→客户端 | 错误消息 |
| `ping` | 客户端→服务端 | 心跳 |
| `pong` | 服务端→客户端 | 心跳响应 |

## 错误码定义

| 错误码 | 说明 |
|--------|------|
| 4001 | 消息内容为空 |
| 4002 | 消息内容过长 |
| 4003 | 对话不存在 |
| 4004 | AI宠物不存在 |
| 4005 | 消息幂等性校验失败 |
| 4101 | Token无效或已过期 |
| 4102 | Refresh Token无效 |
| 4201 | 超出限流 |
| 5001 | LLM服务不可用 |
| 5002 | 向量服务不可用 |
| 5003 | 内容审核失败 |

## 幂等性设计

### 消息去重机制

**客户端实现**：
```javascript
// 生成唯一消息ID（UUID）
const messageId = crypto.randomUUID()

const message = {
  id: messageId,  // 幂等键
  conversation_id: 123,
  content: "用户消息",
  timestamp: Date.now()
}

// 发送失败时重试，使用相同的messageId
ws.send(JSON.stringify(message))
```

**服务端实现**：
```java
@PostMapping("/conversations/{id}/messages")
public ResponseEntity<MessageVO> sendMessage(
    @PathVariable Long id,
    @RequestBody @Valid ChatRequest request
) {
    // 1. 检查幂等性
    if (messageRepository.existsByMessageId(request.getMessageId())) {
        // 已处理，返回已有消息
        MessageVO existing = messageRepository.findByMessageId(request.getMessageId());
        return ResponseEntity.ok(existing);
    }

    // 2. 处理新消息
    MessageVO response = chatService.sendMessage(request);

    return ResponseEntity.ok(response);
}
```

**数据库支持**：
```sql
-- 添加唯一索引
CREATE UNIQUE INDEX idx_message_message_id ON t_message(message_id);

-- 或使用Redis缓存去重（更快）
SET message:idempotency:{message_id} "processed" EX 3600
```

## 数据模型

### 用户模型（UserVO）

```typescript
{
  id: number,
  nickname: string,
  avatar_url: string,
  gender: number,  // 0:未知 1:男 2:女
  birth_date: string | null,  // ISO 8601格式
  created_at: string,  // ISO 8601格式
  ai_pet: AiPetVO | null
}
```

### AI宠物模型（AiPetVO）

```typescript
{
  id: number,
  name: string,
  birth_datetime: string,  // ISO 8601格式
  eight_char: string,  // 八字
  main_element: string,  // 金木水火土
  personality: {
    rationality: number,  // 0-1
    empathy: number,  // 0-1
    humor: number  // 0-1
  },
  level: number,
  experience: number,
  created_at: string,  // ISO 8601格式
}
```

### 消息模型（MessageVO）

```typescript
{
  id: number,
  conversation_id: number,
  role: number,  // 1:用户 2:AI
  content: string,
  emotion_analysis: {
    emotion: string,  // happy/sad/angry等
    score: number,  // -1到1
    confidence: number  // 0-1
  } | null,
  tokens_used: number | null,
  created_at: string  // ISO 8601格式
}
```

### 记忆模型（MemoryVO）

```typescript
{
  id: number,
  memory_type: string,  // fact/emotion/event
  subject: string,
  content: string,
  importance: number,  // 0-1
  mentioned_count: number,
  last_mentioned_at: string | null,  // ISO 8601格式
  created_at: string  // ISO 8601格式
}
```

---

**文档版本**：v1.0
**创建日期**：2026-03-26
**最后更新**：2026-03-26
