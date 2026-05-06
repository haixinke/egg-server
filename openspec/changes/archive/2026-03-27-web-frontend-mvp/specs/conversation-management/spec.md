## ADDED Requirements

### Requirement: 对话列表展示
系统 SHALL 在聊天页面左侧展示当前宠物的对话列表。

#### Scenario: 加载对话列表
- **WHEN** 用户进入聊天页面
- **THEN** 左侧展示当前宠物的所有对话，按最后消息时间倒序排列，显示对话标题、消息数量、最后消息时间

#### Scenario: 按宠物分组
- **WHEN** 用户有多个宠物
- **THEN** 对话列表按宠物分组展示，每个宠物名称作为分组标题

#### Scenario: 空对话列表
- **WHEN** 当前宠物没有任何对话
- **THEN** 显示"开始和你的AI宠物聊天吧"引导文字

### Requirement: 创建对话
系统 SHALL 允许用户创建新对话。

#### Scenario: 创建成功
- **WHEN** 用户点击"新建对话"按钮
- **THEN** 调用 `POST /api/v1/conversations`，创建成功后选中该对话，消息区域清空等待输入

### Requirement: 删除对话
系统 SHALL 允许用户删除对话。

#### Scenario: 删除成功
- **WHEN** 用户点击对话的删除按钮，确认删除
- **THEN** 调用 `DELETE /api/v1/conversations/{id}`，成功后从列表移除，若删除的是当前对话则清空消息区域

#### Scenario: 取消删除
- **WHEN** 用户点击删除按钮后在确认弹窗中选择取消
- **THEN** 不执行删除操作

### Requirement: 重命名对话
系统 SHALL 允许用户修改对话标题。

#### Scenario: 重命名成功
- **WHEN** 用户双击对话标题进入编辑模式，修改后按Enter或失焦
- **THEN** 调用 `PUT /api/v1/conversations/{id}/title`，成功后更新列表显示

### Requirement: 切换对话
系统 SHALL 允许用户在对话列表中切换当前对话。

#### Scenario: 切换对话
- **WHEN** 用户点击列表中的某个对话
- **THEN** 该对话高亮选中，消息区域加载该对话的历史消息
