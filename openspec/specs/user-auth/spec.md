## ADDED Requirements

### Requirement: 用户注册
系统 SHALL 提供用户名密码注册页面，包含用户名、密码、确认密码字段。

#### Scenario: 注册成功
- **WHEN** 用户填写用户名（3-20字符）、密码（8-32字符）、确认密码，点击注册
- **THEN** 系统调用后端注册接口，成功后跳转到登录页并提示"注册成功，请登录"

#### Scenario: 密码不一致
- **WHEN** 用户输入的密码与确认密码不一致
- **THEN** 注册按钮禁用，显示"两次密码输入不一致"提示

#### Scenario: 用户名已存在
- **WHEN** 后端返回用户名已占用错误
- **THEN** 在用户名输入框下方显示"该用户名已被注册"错误信息

#### Scenario: 输入校验
- **WHEN** 用户名少于3字符或密码少于8字符
- **THEN** 实时显示格式要求提示，注册按钮禁用

### Requirement: 用户登录
系统 SHALL 提供用户名密码登录页面。

#### Scenario: 登录成功
- **WHEN** 用户输入正确的用户名和密码，点击登录
- **THEN** 系统调用后端登录接口，成功后由后端设置 HttpOnly Cookie，前端将用户信息存入 Pinia，跳转到聊天页面

#### Scenario: 登录失败
- **WHEN** 后端返回认证失败
- **THEN** 显示"用户名或密码错误"提示

### Requirement: Token管理
系统 SHALL 使用 HttpOnly Cookie 进行身份认证。

#### Scenario: 请求自动携带Cookie
- **WHEN** 前端发起API请求
- **THEN** 浏览器自动携带 HttpOnly Cookie，无需前端手动注入 Authorization header

#### Scenario: Token失效
- **WHEN** 后端返回401响应（Cookie过期或无效）
- **THEN** 清除 Pinia 中的用户信息，跳转到登录页并提示"登录已过期，请重新登录"

### Requirement: 路由守卫
系统 SHALL 对需要认证的页面进行路由守卫。

#### Scenario: 未登录访问受保护页面
- **WHEN** 未登录用户访问 `/chat` 等受保护页面
- **THEN** 重定向到 `/login`

#### Scenario: 已登录访问登录页
- **WHEN** 已登录用户访问 `/login` 或 `/register`
- **THEN** 重定向到 `/chat`
