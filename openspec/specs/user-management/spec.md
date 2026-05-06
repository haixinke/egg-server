## ADDED Requirements

### Requirement: 更新用户资料
系统 SHALL 提供 `PUT /api/v1/users/me` 接口，允许用户更新自己的昵称、头像URL和性别。

#### Scenario: 更新昵称
- **WHEN** 请求 PUT /api/v1/users/me，body 包含 nickname="新昵称"，Header 包含有效的 X-User-Id
- **THEN** 系统更新用户昵称，返回 HTTP 200，响应体包含更新后的完整 UserInfoResponse

#### Scenario: 更新性别
- **WHEN** 请求 PUT /api/v1/users/me，body 包含 gender=1（男）
- **THEN** 系统更新用户性别，返回更新后的 UserInfoResponse，genderDescription="男"

#### Scenario: 部分更新
- **WHEN** 请求 body 仅包含 nickname，不包含 avatarUrl 和 gender
- **THEN** 系统仅更新 nickname，其他字段保持不变

#### Scenario: 未认证
- **WHEN** 请求未携带 X-User-Id Header
- **THEN** 系统返回 HTTP 401
