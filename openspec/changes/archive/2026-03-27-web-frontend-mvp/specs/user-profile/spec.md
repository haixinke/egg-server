## ADDED Requirements

### Requirement: 个人信息展示
系统 SHALL 展示用户的基本信息。

#### Scenario: 查看个人信息
- **WHEN** 用户访问个人中心页面
- **THEN** 展示用户头像、昵称、性别、出生日期、注册时间、AI宠物数量

### Requirement: 编辑个人信息
系统 SHALL 允许用户修改个人信息。

#### Scenario: 修改昵称
- **WHEN** 用户修改昵称并保存
- **THEN** 调用 `PUT /api/v1/users/me`，成功后更新页面显示

#### Scenario: 修改头像
- **WHEN** 用户上传新头像
- **THEN** 调用头像上传接口，成功后更新页面显示

#### Scenario: 修改性别
- **WHEN** 用户选择性别并保存
- **THEN** 调用 `PUT /api/v1/users/me`，成功后更新页面显示

### Requirement: 退出登录
系统 SHALL 提供退出登录功能。

#### Scenario: 退出登录
- **WHEN** 用户点击退出登录按钮
- **THEN** 清除 Pinia 中的用户信息，跳转到登录页
