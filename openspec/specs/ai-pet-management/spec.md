## MODIFIED Requirements

### Requirement: 获取AI宠物列表
系统 SHALL 提供 `GET /api/v1/ai-pets` 接口，返回当前用户的所有AI宠物列表。

#### Scenario: 用户有多个宠物
- **WHEN** 用户已创建2个宠物，请求 GET /api/v1/ai-pets，Header 包含有效的 X-User-Id
- **THEN** 系统返回 HTTP 200，响应体为 List<AiPetInfoResponse>，包含该用户所有宠物的完整信息

#### Scenario: 用户没有宠物
- **WHEN** 用户未创建任何宠物，请求 GET /api/v1/ai-pets
- **THEN** 系统返回 HTTP 200，响应体为空列表 []

#### Scenario: 未认证
- **WHEN** 请求未携带 X-User-Id Header
- **THEN** 系统返回 HTTP 401

### Requirement: AI宠物数量上限
系统 SHALL 限制每个用户最多创建3个AI宠物。

#### Scenario: 创建宠物未达上限
- **WHEN** 用户已有2个宠物，请求 POST /api/v1/ai-pets 创建第3个
- **THEN** 系统正常创建宠物，返回 HTTP 200

#### Scenario: 创建宠物已达上限
- **WHEN** 用户已有3个宠物，请求 POST /api/v1/ai-pets 创建第4个
- **THEN** 系统返回 HTTP 400，code=11003，message="每个用户最多创建3个AI宠物"

## ADDED Requirements

### Requirement: 获取AI宠物性格详情
系统 SHALL 提供 `GET /api/v1/ai-pets/{id}/personality` 接口，返回指定AI宠物的性格详情，包括八字、五行、性格三维参数、等级和经验值。

#### Scenario: 获取自己的宠物性格详情
- **WHEN** 请求 GET /api/v1/ai-pets/1/personality，Header 包含有效的 X-User-Id，宠物ID=1属于该用户
- **THEN** 系统返回 HTTP 200，响应体包含 mainElement、elementTraits、personality（rationality/empathy/humor）、level、experience、nextLevelExperience

#### Scenario: 获取他人的宠物
- **WHEN** 请求的宠物ID不属于当前用户
- **THEN** 系统返回 HTTP 403，code=11002，message="无权访问该AI宠物"

#### Scenario: 宠物不存在
- **WHEN** 请求的宠物ID不存在
- **THEN** 系统返回 HTTP 404，code=11001，message="AI宠物不存在"

### Requirement: 更新AI宠物信息
系统 SHALL 提供 `PUT /api/v1/ai-pets/{id}` 接口，允许用户更新宠物的名称和出生时间。

#### Scenario: 更新宠物名称
- **WHEN** 请求 PUT /api/v1/ai-pets/1，body 包含 name="新名字"，宠物属于当前用户
- **THEN** 系统更新宠物名称，返回 HTTP 200，响应体包含更新后的 AiPetInfoResponse

#### Scenario: 更新出生时间
- **WHEN** 请求 PUT /api/v1/ai-pets/1，body 包含 birthDatetime="2026-06-15T10:30:00Z"
- **THEN** 系统重新计算八字和五行，更新宠物信息，返回更新后的 AiPetInfoResponse

#### Scenario: 更新他人宠物
- **WHEN** 请求的宠物ID不属于当前用户
- **THEN** 系统返回 HTTP 403，code=11002
