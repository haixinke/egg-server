## ADDED Requirements

### Requirement: WebSocket连接管理
系统 SHALL 在聊天页面建立WebSocket连接，支持流式消息接收。

#### Scenario: 进入聊天页面
- **WHEN** 用户进入聊天页面
- **THEN** 自动建立WebSocket连接

#### Scenario: 断线重连
- **WHEN** WebSocket连接意外断开
- **THEN** 自动重连（指数退避，最大间隔30秒），并在界面显示"正在重连..."提示

#### Scenario: 退出聊天页面
- **WHEN** 用户离开聊天页面
- **THEN** 关闭WebSocket连接

### Requirement: 发送消息
系统 SHALL 允许用户发送文字消息给当前选中的AI宠物。

#### Scenario: 发送成功
- **WHEN** 用户在输入框输入文字，点击发送或按Enter
- **THEN** 消息立即显示在聊天区域（用户气泡），通过WebSocket发送，生成唯一message_id

#### Scenario: 空消息
- **WHEN** 用户输入为空时点击发送
- **THEN** 不发送，发送按钮禁用

#### Scenario: 发送失败
- **WHEN** WebSocket发送失败
- **THEN** 消息显示发送失败状态，支持重试

### Requirement: 接收AI回复
系统 SHALL 流式接收并渲染AI回复。

#### Scenario: 流式渲染
- **WHEN** 收到 `ai_token` 类型消息
- **THEN** 逐字追加到AI消息气泡中，显示打字动画效果

#### Scenario: 回复完成
- **WHEN** 收到 `ai_complete` 类型消息
- **THEN** 停止打字动画，显示情绪标签（emotion + score）

#### Scenario: 接收错误
- **WHEN** 收到 `error` 类型消息
- **THEN** 在消息区域显示错误提示

### Requirement: 消息展示
系统 SHALL 以对话气泡形式展示聊天消息。

#### Scenario: 用户消息
- **WHEN** 消息角色为用户
- **THEN** 消息靠右显示，使用用户气泡样式

#### Scenario: AI消息
- **WHEN** 消息角色为AI
- **THEN** 消息靠左显示，使用AI气泡样式

#### Scenario: 历史消息加载
- **WHEN** 用户进入一个已有对话
- **THEN** 自动加载该对话的历史消息（分页，默认50条）

#### Scenario: 上拉加载更多
- **WHEN** 用户滚动到消息列表顶部
- **THEN** 加载更早的历史消息

### Requirement: 心跳保活
系统 SHALL 定期发送心跳消息保持WebSocket连接。

#### Scenario: 心跳发送
- **WHEN** WebSocket连接处于打开状态
- **THEN** 每30秒发送一次 `ping` 消息
