## ADDED Requirements

### Requirement: Token刷新
系统 SHALL 提供 `POST /api/v1/auth/refresh` 接口，通过 refreshToken 换取新的 accessToken。

#### Scenario: 刷新成功
- **WHEN** 请求 POST /api/v1/auth/refresh，body 包含有效的 refreshToken
- **THEN** 系统返回 HTTP 200，响应体包含新的 accessToken 和 expiresIn

#### Scenario: refreshToken无效或过期
- **WHEN** 请求 body 包含无效或已过期的 refreshToken
- **THEN** 系统返回 HTTP 401，code=15002，message="Refresh Token无效或已过期"

#### Scenario: 缺少refreshToken参数
- **WHEN** 请求 body 不包含 refreshToken 字段
- **THEN** 系统返回 HTTP 400，code=400，message 包含参数校验错误信息
