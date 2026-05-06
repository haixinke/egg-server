## ADDED Requirements

### Requirement: 知识库分页列表
系统 SHALL 提供 `GET /api/v1/knowledge` 接口，支持分页查询知识条目，支持按 category 和 keyword 筛选。

#### Scenario: 分页查询全部知识
- **WHEN** 请求 GET /api/v1/knowledge?page=1&size=20
- **THEN** 系统返回 HTTP 200，响应体包含 total、page、size、records（List<KnowledgeVO>）

#### Scenario: 按分类筛选
- **WHEN** 请求 GET /api/v1/knowledge?category=emotion_psychology&page=1&size=20
- **THEN** 系统返回 HTTP 200，records 仅包含该分类下的知识条目

#### Scenario: 按关键词搜索
- **WHEN** 请求 GET /api/v1/knowledge?keyword=情绪管理&page=1&size=20
- **THEN** 系统返回 HTTP 200，records 包含标题或内容匹配关键词的知识条目

### Requirement: 获取知识条目详情
系统 SHALL 提供 `GET /api/v1/knowledge/{id}` 接口，返回指定知识条目的完整信息。

#### Scenario: 知识条目存在
- **WHEN** 请求 GET /api/v1/knowledge/1
- **THEN** 系统返回 HTTP 200，响应体包含该知识条目的 id、category、title、content、tags、reference、createdAt

#### Scenario: 知识条目不存在
- **WHEN** 请求 GET /api/v1/knowledge/99999
- **THEN** 系统返回 HTTP 404，code=17001，message="知识条目不存在"

### Requirement: 新增知识条目
系统 SHALL 提供 `POST /api/v1/knowledge` 接口，创建新的知识条目并生成向量嵌入。

#### Scenario: 新增成功
- **WHEN** 请求 POST /api/v1/knowledge，body 包含 category、title、content（均为必填）、tags 和 reference（可选）
- **THEN** 系统创建知识条目，生成向量嵌入，返回 HTTP 200，响应体包含新创建的 KnowledgeVO

#### Scenario: 缺少必填字段
- **WHEN** 请求 body 缺少 category、title 或 content
- **THEN** 系统返回 HTTP 400，code=400，message 包含参数校验错误信息

#### Scenario: 向量嵌入生成失败
- **WHEN** EmbeddingService 调用失败
- **THEN** 系统仍保存知识条目（文本内容），vectorEmbedding 字段为 null，返回 HTTP 200 并在响应中标记嵌入生成失败

### Requirement: 编辑知识条目
系统 SHALL 提供 `PUT /api/v1/knowledge/{id}` 接口，更新知识条目并重新生成向量嵌入。

#### Scenario: 编辑成功
- **WHEN** 请求 PUT /api/v1/knowledge/1，body 包含要更新的字段（title、content、category、tags 等）
- **THEN** 系统更新知识条目，如果 content 或 title 变化则重新生成向量嵌入，返回 HTTP 200

#### Scenario: 知识条目不存在
- **WHEN** 请求 PUT /api/v1/knowledge/99999
- **THEN** 系统返回 HTTP 404，code=17001

### Requirement: 删除知识条目
系统 SHALL 提供 `DELETE /api/v1/knowledge/{id}` 接口，删除指定知识条目。

#### Scenario: 删除成功
- **WHEN** 请求 DELETE /api/v1/knowledge/1
- **THEN** 系统删除该知识条目，返回 HTTP 200，data=null

#### Scenario: 知识条目不存在
- **WHEN** 请求 DELETE /api/v1/knowledge/99999
- **THEN** 系统返回 HTTP 404，code=17001

### Requirement: 获取知识分类列表
系统 SHALL 提供 `GET /api/v1/knowledge/categories` 接口，返回所有知识分类及其条目数量。

#### Scenario: 获取分类列表
- **WHEN** 请求 GET /api/v1/knowledge/categories
- **THEN** 系统返回 HTTP 200，响应体为分类列表，每个分类包含 category 名称和 count 数量

### Requirement: 知识库接口认证
系统 SHALL 要求所有 `/api/v1/knowledge/**` 接口通过 JWT 认证（Authorization Header 或 HttpOnly Cookie）。

#### Scenario: 未认证访问
- **WHEN** 未携带认证信息请求 GET /api/v1/knowledge
- **THEN** 系统返回 HTTP 401
