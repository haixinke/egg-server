## ADDED Requirements

### Requirement: 八字信息展示
系统 SHALL 在聊天页面右侧面板展示当前AI宠物的八字信息。

#### Scenario: 展示八字
- **WHEN** 用户在聊天页面
- **THEN** 右侧面板展示当前宠物的四柱八字（年柱、月柱、日柱、时柱）

### Requirement: 五行属性展示
系统 SHALL 展示AI宠物的主五行属性及五行分布。

#### Scenario: 展示主五行
- **WHEN** 用户在聊天页面
- **THEN** 右侧面板展示当前宠物的主五行（金/木/水/火/土），使用对应的五行色彩标识

#### Scenario: 展示五行分布
- **WHEN** 宠物有五行分布数据
- **THEN** 展示各五行元素的占比（进度条或比例图）

### Requirement: 性格参数可视化
系统 SHALL 实时展示AI宠物的性格参数。

#### Scenario: 展示性格参数
- **WHEN** 用户在聊天页面
- **THEN** 右侧面板展示当前宠物的性格参数：理性（rationality）、共情（empathy）、幽默（humor），使用雷达图可视化

#### Scenario: 参数更新
- **WHEN** AI完成一次回复（收到 `ai_complete`）
- **THEN** 重新拉取宠物性格数据，更新雷达图展示

### Requirement: 成长信息展示
系统 SHALL 展示AI宠物的成长等级和经验值。

#### Scenario: 展示成长等级
- **WHEN** 用户在聊天页面
- **THEN** 右侧面板展示当前宠物的等级（level）、当前经验值（experience）、升级所需经验值（next_level_exp）

### Requirement: 宠物切换
系统 SHALL 允许在聊天页面切换当前AI宠物。

#### Scenario: 切换宠物
- **WHEN** 用户在宠物面板中点击切换按钮或下拉选择其他宠物
- **THEN** 加载新宠物的八字五行和性格参数，对话列表切换到该宠物的对话

#### Scenario: 无其他宠物
- **WHEN** 用户只有一个宠物
- **THEN** 切换入口隐藏或禁用
