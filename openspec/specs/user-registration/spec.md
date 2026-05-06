## ADDED Requirements

### Requirement: 用户名密码注册
系统 SHALL 提供 `POST /api/v1/auth/register` 接口，接受 username、password、nickname（可选）参数，注册成功后自动登录返回 JWT Token。

#### Scenario: 注册成功并自动登录
- **WHEN** 用户提交 username="testuser"、password="123456"、nickname="测试用户"
- **THEN** 系统创建用户，返回 HTTP 200，响应体包含 accessToken、refreshToken、expiresIn 和用户信息（id、nickname、hasAiPet=false）

#### Scenario: 用户名已存在
- **WHEN** 用户提交已注册的 username
- **THEN** 系统返回 HTTP 400，code=10001，message="用户名已存在"

#### Scenario: 密码长度不合规
- **WHEN** 用户提交 password 长度小于6位或大于20位
- **THEN** 系统返回 HTTP 400，code=400，message 包含密码长度校验错误信息

#### Scenario: 缺少必填参数
- **WHEN** 用户提交请求缺少 username 或 password
- **THEN** 系统返回 HTTP 400，code=400，message 包含参数校验错误信息

### Requirement: 注册接口公开访问
系统 SHALL 将 `/api/v1/auth/register` 加入 SecurityConfig 的 permitAll 列表，无需认证即可访问。

#### Scenario: 未登录用户访问注册接口
- **WHEN** 未携带任何认证信息的请求访问 POST /api/v1/auth/register
- **THEN** 系统正常处理注册请求，不返回 401
