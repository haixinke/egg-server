# AI 成长引擎实施计划

## 概览

**目标**：实现 AI 情感陪伴产品的成长引擎，让 AI 性格随对话动态成长并持久化

**背景**：
- 项目当前处于 Week 5-6 高级功能开发阶段
- 记忆系统已完成，对话系统已集成 LLM 和记忆检索
- AI 性格参数已存储在数据库中，但尚未实现动态成长机制

**实施时间**：预计 6-8 小时（1-2 个工作日）

**步骤总数**：6 个主步骤，每个步骤独立可测试

---

## 架构设计要点

### 事件驱动架构

```
用户发送消息
    ↓
MessageService 处理对话（同步）
    ↓
发布 DialogueCompletedEvent（异步）
    ↓
GrowthEngine 监听事件
    ↓
更新 AI 性格参数（数据库 + Redis 缓存失效）
```

### 核心组件

1. **事件定义层**：`DialogueCompletedEvent`、`MemoryCreatedEvent`
2. **成长服务层**：`GrowthEngine` 接口和实现
3. **事件监听层**：`GrowthEventListener`（@EventListener + @Async）
4. **缓存管理层**：Redis Cache-Aside 模式

---

## Step 1: 定义成长事件

### 目标
创建事件类，用于在对话完成后触发 AI 成长逻辑

### 任务列表

- [x] 创建 `DialogueCompletedEvent` 事件类
  - 字段：`aiPetId`、`userId`、`userMessage`、`aiResponse`、`emotionAnalysis`、`timestamp`
  - 使用 Lombok `@Data` 和 `@Builder`
  - 添加构造函数验证（非空检查）
  - 添加辅助方法：`isNegativeEmotion()`、`isPositiveEmotion()`、`isDeepConversation()`

- [x] 创建 `MemoryCreatedEvent` 事件类（可选，后续迭代）
  - 字段：`aiPetId`、`memoryId`、`memoryType`、`subject`、`content`、`importance`、`timestamp`
  - 添加辅助方法：`isHighImportance()`、`isEmotionMemory()` 等

### 代码位置
- `domain/src/main/java/com/aicompanion/domain/event/DialogueCompletedEvent.java`
- `domain/src/main/java/com/aicompanion/domain/event/MemoryCreatedEvent.java`

### 验证命令
```bash
# 编译检查
mvn clean compile -pl domain

# 确认类创建成功
ls -la ai-companion-backend/domain/src/main/java/com/aicompanion/domain/event/
```

### 退出标准
- ✅ 事件类创建完成，包含所有必要字段
- ✅ 编译通过，无语法错误
- ✅ 事件类可被其他模块引用
- ✅ **Step 1 已完成** (2026-03-25 17:51)

---

## Step 2: 实现 GrowthEngine 核心服务

### 目标
实现 AI 性格成长的核心逻辑

### 任务列表

- [ ] 创建 `GrowthEngine` 接口
  - 方法：`growAfterChat(DialogueCompletedEvent event)`
  - 方法：`recordGrowthMilestone(Long aiPetId, String milestone)`（可选）

- [ ] 实现 `GrowthEngineImpl` 服务类
  - **性格微调逻辑**：
    - 基于用户情绪调整（用户悲伤时增加共情，用户理性时增加理性）
    - 基于对话长度调整（长对话增加共情，短对话增加幽默）
    - 每次调整幅度：0.01-0.02（微小调整，避免剧变）
  - **Clamp 机制**：
    - 使用 `Math.max(0.0, Math.min(1.0, value))` 确保参数在 0-1 范围
  - **成长里程碑记录**（可选）：
    - 记录重要成长事件（首次深度对话、共情值达到 0.8 等）
  - **经验值更新**：
    - 每次对话增加 5-10 经验值
    - 每 100 经验值升 1 级

- [ ] 集成 `AiPetService`
  - 调用 `updatePersonality()` 方法（乐观锁）
  - 调用 `addExperience()` 方法

### 关键代码示例

```java
@Service
@RequiredArgsConstructor
public class GrowthEngineImpl implements GrowthEngine {

    private final AiPetService aiPetService;

    @Override
    public void growAfterChat(DialogueCompletedEvent event) {
        // 1. 计算性格调整值
        Map<String, Double> adjustments = calculatePersonalityAdjustments(event);

        // 2. 更新性格（乐观锁 + Clamp 机制）
        aiPetService.updatePersonality(
            event.getAiPetId(),
            adjustments.get("rationality"),
            adjustments.get("empathy"),
            adjustments.get("humor")
        );

        // 3. 增加经验值
        aiPetService.addExperience(event.getAiPetId(), calculateExperience(event));
    }

    private Map<String, Double> calculatePersonalityAdjustments(DialogueCompletedEvent event) {
        double rationalityDelta = 0.0;
        double empathyDelta = 0.0;
        double humorDelta = 0.0;

        // 基于用户情绪调整
        if (event.getEmotionAnalysis().isNegative()) {
            empathyDelta += 0.01; // 用户悲伤时增加共情
        }

        // 基于对话长度调整
        if (event.getUserMessage().length() > 100) {
            empathyDelta += 0.01; // 长对话增加共情
        } else {
            humorDelta += 0.01; // 短对话增加幽默
        }

        return Map.of(
            "rationality", rationalityDelta,
            "empathy", empathyDelta,
            "humor", humorDelta
        );
    }
}
```

### 代码位置
- `application/src/main/java/com/aicompanion/application/service/growth/GrowthEngine.java`
- `application/src/main/java/com/aicompanion/application/service/growth/GrowthEngineImpl.java`

### 验证命令
```bash
# 编译检查
mvn clean compile -pl application

# 单元测试（下一步编写）
mvn test -Dtest=GrowthEngineImplTest
```

### 退出标准
- ✅ GrowthEngine 接口和实现类创建完成
- ✅ 性格微调逻辑实现（0.01-0.02 调整幅度）
- ✅ Clamp 机制实现（0-1 范围约束）
- ✅ 经验值更新逻辑实现
- ✅ 编译通过，无语法错误

---

## Step 3: 实现异步事件监听

### 目标
配置 Spring 事件监听器，异步处理成长逻辑

### 任务列表

- [ ] 创建 `GrowthEventListener` 事件监听器
  - 使用 `@Component` 注解
  - 使用 `@EventListener` 监听 `DialogueCompletedEvent`
  - 使用 `@Async("growthTaskExecutor")` 异步执行

- [ ] 配置异步线程池
  - 创建 `AsyncConfig` 配置类（如果尚未存在）
  - 配置专用线程池：`growthTaskExecutor`
    - 核心线程数：2
    - 最大线程数：4
    - 队列容量：50
    - 线程名前缀：`growth-`

- [ ] 处理事务一致性
  - 使用 `@Transactional(propagation = Propagation.REQUIRES_NEW)`
  - 确保成长逻辑独立事务，失败不影响对话流程

### 关键代码示例

```java
@Component
@RequiredArgsConstructor
public class GrowthEventListener {

    private final GrowthEngine growthEngine;

    @EventListener
    @Async("growthTaskExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleDialogueCompleted(DialogueCompletedEvent event) {
        try {
            growthEngine.growAfterChat(event);
        } catch (Exception e) {
            // 成长失败不影响对话流程，仅记录日志
            log.error("AI成长处理失败: aiPetId={}, error={}",
                     event.getAiPetId(), e.getMessage(), e);
        }
    }
}

@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean(name = "growthTaskExecutor")
    public Executor growthTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("growth-");
        executor.initialize();
        return executor;
    }
}
```

### 代码位置
- `application/src/main/java/com/aicompanion/application/listener/GrowthEventListener.java`
- `infrastructure/src/main/java/com/aicompanion/infrastructure/config/AsyncConfig.java`

### 验证命令
```bash
# 编译检查
mvn clean compile -pl application,infrastructure

# 检查线程池配置
grep -r "growthTaskExecutor" ai-companion-backend/
```

### 退出标准
- ✅ 事件监听器创建完成
- ✅ 异步线程池配置完成
- ✅ 事务传播配置正确（REQUIRES_NEW）
- ✅ 编译通过，无语法错误

---

## Step 4: 集成到对话流程

### 目标
在对话完成后发布成长事件

### 任务列表

- [ ] 修改 `MessageServiceImpl.sendMessage()` 方法
  - 注入 `ApplicationEventPublisher`
  - 在对话完成后发布 `DialogueCompletedEvent`
  - 确保事件发布在事务提交后

- [ ] 添加 Redis 缓存失效逻辑
  - 在 `AiPetServiceImpl.updatePersonality()` 中删除 Redis 缓存
  - 缓存键：`ai:personality:{aiPetId}`

- [ ] 验证事件发布时机
  - 确保在消息保存成功后发布
  - 确保在 LLM 调用成功后发布

### 关键代码示例

```java
@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final ApplicationEventPublisher eventPublisher;
    // ... 其他依赖

    @Override
    @Transactional
    public SendMessageResponse sendMessage(Long userId, SendMessageRequest request) {
        // ... 现有对话逻辑

        // 保存用户消息和AI回复
        messageMapper.insert(userMessage);
        messageMapper.insert(aiMessage);

        // 发布成长事件（异步处理）
        DialogueCompletedEvent event = DialogueCompletedEvent.builder()
            .aiPetId(aiPet.getId())
            .userId(userId)
            .userMessage(request.getContent())
            .aiResponse(aiResponse)
            .emotionAnalysis(emotionAnalysis)
            .timestamp(LocalDateTime.now())
            .build();

        eventPublisher.publishEvent(event);

        return buildResponse(userMessage, aiMessage);
    }
}
```

### 代码位置
- `application/src/main/java/com/aicompanion/application/service/impl/MessageServiceImpl.java`
- `application/src/main/java/com/aicompanion/application/service/impl/AiPetServiceImpl.java`

### 验证命令
```bash
# 编译检查
mvn clean compile -pl application

# 检查事件发布
grep -A 10 "eventPublisher.publishEvent" ai-companion-backend/application/
```

### 退出标准
- ✅ MessageServiceImpl 发布事件成功
- ✅ Redis 缓存失效逻辑实现
- ✅ 事件发布时机正确（对话完成后）
- ✅ 编译通过，无语法错误

---

## Step 5: 编写单元测试

### 目标
使用 TDD 模式测试成长引擎的所有功能

### 任务列表

- [ ] 编写 `GrowthEngineImplTest` 单元测试
  - 测试性格微调逻辑（正向、负向情绪）
  - 测试 Clamp 机制（边界值 0 和 1）
  - 测试经验值增加逻辑
  - 测试成长里程碑记录（可选）

- [ ] 编写 `GrowthEventListenerTest` 单元测试
  - 测试事件监听器异步执行
  - 测试异常处理（成长失败不影响对话）

- [ ] 编写集成测试 `GrowthIntegrationTest`
  - 测试完整流程：对话 → 发布事件 → AI 成长
  - 使用 `@SpringBootTest` 和 `@Testcontainers`

### 关键测试用例

```java
@ExtendWith(MockitoExtension.class)
class GrowthEngineImplTest {

    @Mock
    private AiPetService aiPetService;

    @InjectMocks
    private GrowthEngineImpl growthEngine;

    @Test
    @DisplayName("用户悲伤时应该增加共情值")
    void growAfterChat_sadEmotion_shouldIncreaseEmpathy() {
        // Given
        EmotionAnalysis emotion = new EmotionAnalysis("sad", 0.8);
        DialogueCompletedEvent event = DialogueCompletedEvent.builder()
            .aiPetId(1L)
            .userMessage("今天工作被批评了，很难过")
            .emotionAnalysis(emotion)
            .build();

        // When
        growthEngine.growAfterChat(event);

        // Then
        verify(aiPetService).updatePersonality(eq(1L), eq(0.0), gt(0.0), eq(0.0));
    }

    @Test
    @DisplayName("性格参数应该在 0-1 范围内")
    void clamp_shouldKeepValuesInRange() {
        // Given
        AiPet aiPet = AiPet.builder()
            .id(1L)
            .personality(Map.of("empathy", 0.99))
            .build();

        when(aiPetService.getAiPetById(1L)).thenReturn(aiPet);

        // When - 尝试增加超过 1.0
        aiPet.setEmpathy(1.05);

        // Then - 应该被 clamp 到 1.0
        assertThat(aiPet.getEmpathy()).isEqualTo(1.0);
    }
}
```

### 代码位置
- `application/src/test/java/com/aicompanion/application/service/growth/GrowthEngineImplTest.java`
- `application/src/test/java/com/aicompanion/application/listener/GrowthEventListenerTest.java`
- `application/src/test/java/com/aicompanion/integration/GrowthIntegrationTest.java`

### 验证命令
```bash
# 运行单元测试
mvn test -Dtest=GrowthEngineImplTest

# 运行集成测试
mvn test -Dtest=GrowthIntegrationTest

# 检查测试覆盖率
mvn jacoco:report
```

### 退出标准
- ✅ 单元测试覆盖率 > 85%
- ✅ 所有测试用例通过
- ✅ 测试覆盖正常流程和异常场景
- ✅ 测试覆盖边界条件（Clamp 机制）

---

## Step 6: 集成测试和文档

### 目标
完成端到端测试并更新项目文档

### 任务列表

- [ ] 编写端到端测试
  - 测试完整成长流程：用户发送消息 → AI 回复 → 性格成长 → 数据库持久化
  - 验证 Redis 缓存失效
  - 验证多轮对话的成长效果

- [ ] 性能测试
  - 测试异步成长不影响对话响应时间（P99 < 3 秒）
  - 测试并发场景（10 个并发对话）

- [ ] 更新项目文档
  - 更新 `docs/planning/task-list.md`：标记 5.4 AI 成长引擎为已完成
  - 创建 `docs/summaries/steps/ai-growth-engine-completion-summary.md`
  - 更新 API 文档（如有新增接口）

- [ ] 代码审查和清理
  - 删除 TODO 注释
  - 添加必要的 JavaDoc
  - 检查代码风格（遵循 Java Coding Style）

### 验证命令
```bash
# 运行所有测试
mvn clean test

# 运行集成测试
mvn verify -Dtest=*IntegrationTest

# 检查代码覆盖率
mvn jacoco:report
open ai-companion-backend/target/site/jacoco/index.html
```

### 退出标准
- ✅ 端到端测试通过
- ✅ 性能测试通过（P99 < 3 秒）
- ✅ 文档更新完成
- ✅ 代码审查完成
- ✅ 所有测试通过，覆盖率 > 80%

---

## 技术栈和依赖

### 现有依赖
- Spring Boot 3.1+
- Spring Framework Events
- Spring AOP（@Async、@Transactional）
- MyBatis-Plus（乐观锁）
- Redis（缓存）
- Lombok（简化代码）

### 新增依赖
无（使用 Spring 内置事件机制）

---

## 风险和注意事项

### 并发安全
- **问题**：多个对话同时触发成长可能导致乐观锁冲突
- **解决方案**：
  - 使用数据库乐观锁（version 字段）
  - 成长失败时仅记录日志，不影响对话流程
  - 考虑使用 Redis 分布式锁（如果冲突频繁）

### 性能影响
- **问题**：成长逻辑可能影响对话响应时间
- **解决方案**：
  - 使用 `@Async` 异步执行成长逻辑
  - 独立线程池（growthTaskExecutor）
  - 监控线程池使用率

### 数据一致性
- **问题**：成长失败可能导致性格参数不一致
- **解决方案**：
  - 使用 `REQUIRES_NEW` 事务传播
  - 成长失败仅记录日志，不回滚对话事务
  - 定期检查数据一致性

### 性格剧变
- **问题**：性格参数变化过快导致用户体验不佳
- **解决方案**：
  - 限制每次调整幅度（0.01-0.02）
  - 使用 Clamp 机制确保参数在 0-1 范围
  - 考虑增加冷却时间（可选）

---

## 回滚策略

### 如果 Step 1 失败
- 删除事件类，不影响现有代码

### 如果 Step 2 失败
- 删除 GrowthEngine 接口和实现类
- 不影响现有对话流程

### 如果 Step 3 失败
- 删除事件监听器和线程池配置
- 禁用事件发布（注释掉 `eventPublisher.publishEvent()`）

### 如果 Step 4 失败
- 回滚 MessageServiceImpl 修改
- 保留事件定义和监听器（不影响现有功能）

### 如果 Step 5-6 失败
- 保留已实现的功能
- 修复测试失败用例
- 补充文档

---

## 验收标准

### 功能验收
- ✅ AI 性格随对话动态成长
- ✅ 性格参数持久化到数据库
- ✅ Redis 缓存正确失效
- ✅ 异步处理不影响对话响应时间

### 性能验收
- ✅ 对话响应时间 P99 < 3 秒
- ✅ 成长逻辑异步执行，不阻塞主流程
- ✅ 线程池使用率 < 80%

### 测试验收
- ✅ 单元测试覆盖率 > 85%
- ✅ 集成测试通过
- ✅ 端到端测试通过

### 文档验收
- ✅ task-list.md 更新完成
- ✅ 完成总结文档编写
- ✅ 代码注释完整

---

## 后续迭代计划

### MVP 后续优化（Week 7-8）
- 实现成长里程碑记录
- 实现基于用户性格的长期调整
- 添加成长可视化界面

### 未来功能（用户数 > 5000）
- 基于机器学习的性格成长模型
- A/B 测试不同成长策略
- 个性化成长路径

---

## 参考文档

- [Spring Framework Events](https://docs.spring.io/spring-framework/reference/core/beans/event-integration.html)
- [Spring Async](https://docs.spring.io/spring-framework/reference/integration/scheduling.html)
- [MVP 架构设计文档](../docs/superpowers/specs/2026-03-23-ai-companion-mvp-architecture-v2.md)
- [Task List](../docs/planning/task-list.md)

---

**文档创建时间**：2026-03-25
**预计完成时间**：2026-03-26
**负责人**：AI Companion Team
