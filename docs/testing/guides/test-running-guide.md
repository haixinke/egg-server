# Controller 层测试运行指南

## 前置条件

### 1. 环境要求
- Java 17+
- Maven 3.6+
- 网络连接（用于下载 Maven 依赖）

### 2. 项目状态
- ✅ 代码已编译通过
- ✅ 测试代码已编写完成
- ⏸️ 测试尚未运行（受限于当前环境的 Maven 仓库权限）

---

## 方法一：命令行运行（推荐）

### 1. 运行所有 Controller 测试
```bash
cd /Users/minwang/codes/projects/ai-companion/ai-companion-backend

# 运行 ConversationController 测试
mvn test -Dtest=ConversationControllerTest -pl api

# 运行 MessageController 测试
mvn test -Dtest=MessageControllerTest -pl api

# 运行所有 Controller 测试
mvn test -Dtest=*ControllerTest -pl api
```

### 2. 运行特定测试方法
```bash
# 运行单个测试方法
mvn test -Dtest=ConversationControllerTest#createConversation_success -pl api

# 运行嵌套测试类
mvn test -Dtest=ConversationControllerTest\$CreateConversationTests -pl api
```

### 3. 生成测试覆盖率报告
```bash
# 运行测试并生成 JaCoCo 覆盖率报告
mvn test jacoco:report -pl api

# 查看报告
open api/target/site/jacoco/index.html
```

---

## 方法二：IDE 运行（最方便）

### IntelliJ IDEA

#### 1. 打开项目
```bash
# 打开项目目录
file -> Open -> /Users/minwang/codes/projects/ai-companion/ai-companion-backend
```

#### 2. 运行测试
- 方式1：右键点击测试类 → Run 'ConversationControllerTest'
- 方式2：右键点击测试方法 → Run 'createConversation_success()'
- 方式3：点击方法旁边的绿色箭头 → Run

#### 3. 查看测试结果
- 测试运行器窗口会显示：
  - ✅ 通过的测试（绿色）
  - ❌ 失败的测试（红色）
  - ⏭️ 跳过的测试（黄色）

#### 4. 查看覆盖率
- 右键点击测试类 → Run 'ConversationControllerTest' with Coverage
- 查看覆盖率报告窗口

### Eclipse

#### 1. 导入项目
```bash
File -> Import -> Maven -> Existing Maven Projects
```

#### 2. 运行测试
- 右键点击测试类 → Run As → JUnit Test

#### 3. 查看覆盖率
- 右键点击测试类 → Coverage As → JUnit Test

### VS Code

#### 1. 安装扩展
- Java Extension Pack
- Code Runner

#### 2. 运行测试
- 点击测试方法上方的 "Run Test" 按钮
- 或使用命令面板：Cmd+Shift+P → "Java: Run Tests"

---

## 方法三：使用 Maven 插件

### 1. Surefire 插件
```bash
# 运行所有测试
mvn surefire:test -pl api

# 运行特定测试类
mvn surefire:test -Dtest=ConversationControllerTest -pl api
```

### 2. Failsafe 插件（集成测试）
```bash
mvn verify -pl api
```

---

## 测试结果验证

### 预期结果

#### ConversationControllerTest
```
Tests run: 20, Failures: 0, Errors: 0, Skipped: 0

✅ createConversation_success
✅ createConversation_aiPetIdNull
✅ createConversation_titleTooLong
✅ createConversation_aiPetNotFound
✅ createConversation_noToken
✅ getConversationList_success
✅ getConversationList_empty
✅ getConversationList_defaultParams
✅ getConversationList_invalidPageParams
✅ getConversationDetail_success
✅ getConversationDetail_notFound
✅ getConversationDetail_invalidId
✅ updateConversationTitle_success
✅ updateConversationTitle_empty
✅ updateConversationTitle_tooLong
✅ updateConversationTitle_conversationNotFound
✅ updateConversationTitle_invalidId
✅ deleteConversation_success
✅ deleteConversation_notFound
✅ deleteConversation_accessDenied
✅ deleteConversation_invalidId
```

#### MessageControllerTest
```
Tests run: 18, Failures: 0, Errors: 0, Skipped: 0

✅ sendMessage_success
✅ sendMessage_conversationIdNull
✅ sendMessage_contentEmpty
✅ sendMessage_contentTooLong
✅ sendMessage_messageIdNull
✅ sendMessage_conversationNotFound
✅ sendMessage_contentViolation
✅ sendMessage_noToken
✅ sendMessage_idempotence
✅ getMessageHistory_success
✅ getMessageHistory_empty
✅ getMessageHistory_defaultLimit
✅ getMessageHistory_minLimit
✅ getMessageHistory_maxLimit
✅ getMessageHistory_limitExceeded
✅ getMessageHistory_negativeLimit
✅ getMessageHistory_conversationIdNull
✅ getMessageHistory_noToken
```

---

## 故障排查

### 问题1：Maven 依赖下载失败
**症状**：`Could not transfer artifact`

**解决方案**：
```bash
# 清理 Maven 仓库
rm -rf ~/.m2/repository/.cache

# 使用中央仓库
mvn test -s /tmp/maven-settings.xml

# 或使用阿里云镜像
mvn test -s ~/.m2/settings.xml
```

### 问题2：测试编译失败
**症状**：`找不到符号 ConversationService`

**解决方案**：
```bash
# 先编译依赖模块
mvn clean compile -pl domain,infrastructure,application,api -am

# 再编译测试
mvn test-compile -pl api -am
```

### 问题3：测试运行失败
**症状**：`No qualifying bean of type 'ConversationService'`

**解决方案**：
- 确保使用 `@WebMvcTest` 而不是 `@SpringBootTest`
- 确保 Service 层已使用 `@MockBean` mock

### 问题4：JWT 验证失败
**症状**：`Token invalid`

**解决方案**：
```java
// 在测试中 mock JwtUtil
when(jwtUtil.validateToken(anyString())).thenReturn(true);
when(jwtUtil.getUserIdFromToken(anyString())).thenReturn(USER_ID);
```

---

## 持续集成配置

### GitHub Actions
```yaml
name: Controller Tests

on: [push, pull_request]

jobs:
  test:
    runs-on: ubuntu-latest

    steps:
      - uses: actions/checkout@v3

      - name: Set up JDK 17
        uses: actions/setup-java@v3
        with:
          java-version: '17'
          distribution: 'temurin'

      - name: Run tests
        run: mvn test -Dtest=*ControllerTest -pl api

      - name: Generate coverage report
        run: mvn jacoco:report -pl api

      - name: Upload coverage
        uses: codecov/codecov-action@v3
```

### Jenkins Pipeline
```groovy
pipeline {
    agent any

    stages {
        stage('Build') {
            steps {
                sh 'mvn clean compile -pl api -am'
            }
        }

        stage('Test') {
            steps {
                sh 'mvn test -Dtest=*ControllerTest -pl api'
            }
        }

        stage('Coverage') {
            steps {
                sh 'mvn jacoco:report -pl api'
            }
        }
    }

    post {
        always {
            junit 'api/target/surefire-reports/*.xml'
        }
    }
}
```

---

## 性能测试

### 使用 JMeter
1. 创建测试计划
2. 添加 HTTP Request Sampler
3. 配置并发用户数和循环次数
4. 运行测试并查看结果

### 使用 curl
```bash
# 创建对话
curl -X POST http://localhost:8080/api/v1/conversation/create \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"aiPetId":1,"title":"测试对话"}'

# 获取对话列表
curl -X GET "http://localhost:8080/api/v1/conversation/list?pageNum=1&pageSize=10" \
  -H "Authorization: Bearer YOUR_TOKEN"
```

---

## API 文档验证

### 启动应用
```bash
cd /Users/minwang/codes/projects/ai-companion/ai-companion-backend/api
mvn spring-boot:run
```

### 访问 Swagger UI
```
http://localhost:8080/swagger-ui.html
```

### 验证 API 文档
- ✅ 所有端点都有文档
- ✅ 请求示例正确
- ✅ 响应示例正确
- ✅ 参数描述完整
- ✅ 错误码文档完整

---

## 总结

### 推荐工作流
1. **开发阶段**：在 IDE 中运行测试（快速反馈）
2. **提交前**：运行 `mvn test`（确保全部通过）
3. **CI/CD**：自动化运行测试和覆盖率检查

### 测试策略
- **单元测试**：MockMvc + Mockito（已实现）
- **集成测试**：@SpringBootTest + Testcontainers（后续添加）
- **E2E 测试**：Playwright/Selenium（后续添加）

### 质量目标
- 测试覆盖率：85%+
- 测试通过率：100%
- CI/CD 通过率：100%

---

## 快速命令参考

```bash
# 编译
mvn clean compile -pl api -am

# 运行测试
mvn test -Dtest=*ControllerTest -pl api

# 覆盖率报告
mvn test jacoco:report -pl api

# 启动应用
mvn spring-boot:run -pl api

# 访问 Swagger
open http://localhost:8080/swagger-ui.html
```
