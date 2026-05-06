## ADDED Requirements

### Requirement: 知识库列表展示
系统 SHALL 以表格形式展示知识库条目列表。

#### Scenario: 加载列表
- **WHEN** 用户访问知识库管理页面
- **THEN** 展示知识条目表格，包含标题、分类、更新时间、操作（编辑/删除）列

#### Scenario: 分页加载
- **WHEN** 知识条目超过一页
- **THEN** 支持分页浏览

### Requirement: 新增知识条目
系统 SHALL 允许新增知识条目。

#### Scenario: 新增成功
- **WHEN** 用户填写标题、分类、内容（纯文本），点击保存
- **THEN** 调用后端新增接口，成功后列表更新，显示新增条目

#### Scenario: 必填校验
- **WHEN** 标题或内容为空
- **THEN** 保存按钮禁用，显示"标题和内容不能为空"提示

### Requirement: 编辑知识条目
系统 SHALL 允许编辑已有知识条目。

#### Scenario: 编辑成功
- **WHEN** 用户点击编辑按钮，修改内容后保存
- **THEN** 调用后端更新接口，成功后列表更新

#### Scenario: 取消编辑
- **WHEN** 用户点击编辑后选择取消
- **THEN** 恢复原始内容，不执行更新

### Requirement: 删除知识条目
系统 SHALL 允许删除知识条目。

#### Scenario: 删除成功
- **WHEN** 用户点击删除按钮，在确认弹窗中确认
- **THEN** 调用后端删除接口，成功后从列表移除

#### Scenario: 取消删除
- **WHEN** 用户在确认弹窗中选择取消
- **THEN** 不执行删除操作

### Requirement: 知识库搜索
系统 SHALL 支持按关键词搜索知识条目。

#### Scenario: 搜索成功
- **WHEN** 用户输入关键词搜索
- **THEN** 列表过滤展示匹配的知识条目

#### Scenario: 无结果
- **WHEN** 搜索无匹配结果
- **THEN** 显示"未找到相关知识"提示
