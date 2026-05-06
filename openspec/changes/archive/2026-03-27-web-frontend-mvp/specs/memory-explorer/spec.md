## ADDED Requirements

### Requirement: 记忆列表展示
系统 SHALL 展示当前AI宠物的记忆列表。

#### Scenario: 加载记忆列表
- **WHEN** 用户访问记忆页面
- **THEN** 展示当前宠物的记忆条目，按重要性排序，每条显示类型（fact/emotion/event）、主题（subject）、内容摘要、重要度、提及次数

#### Scenario: 按类型筛选
- **WHEN** 用户选择记忆类型筛选（fact/emotion/event）
- **THEN** 列表只显示对应类型的记忆

### Requirement: 记忆搜索
系统 SHALL 支持按关键词搜索记忆。

#### Scenario: 搜索成功
- **WHEN** 用户输入关键词并搜索
- **THEN** 调用 `GET /api/v1/ai-pets/{id}/memories/search?query=xxx`，展示匹配的记忆列表

#### Scenario: 无结果
- **WHEN** 搜索无匹配结果
- **THEN** 显示"未找到相关记忆"提示

### Requirement: 记忆图谱展示
系统 SHALL 展示AI宠物的记忆关系图谱。

#### Scenario: 展示图谱
- **WHEN** 用户访问记忆图谱视图
- **THEN** 调用 `GET /api/v1/ai-pets/{id}/memories/graph`，以节点-连线图形式展示记忆实体和关系

### Requirement: 手动添加记忆
系统 SHALL 允许用户手动添加记忆条目。

#### Scenario: 添加成功
- **WHEN** 用户填写记忆类型、主题、内容、重要度，点击保存
- **THEN** 调用 `POST /api/v1/ai-pets/{id}/memories`，成功后更新记忆列表
