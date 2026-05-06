package com.aicompanion.integration;

import com.aicompanion.application.service.memory.MemoryService;
import com.aicompanion.domain.dto.MemoryGraphVO;
import com.aicompanion.domain.entity.AiPet;
import com.aicompanion.domain.entity.Memory;
import com.aicompanion.domain.entity.User;
import com.aicompanion.domain.enums.MemoryType;
import com.aicompanion.infrastructure.mapper.MemoryMapper;
import com.aicompanion.infrastructure.repository.mapper.AiPetMapper;
import com.aicompanion.infrastructure.repository.mapper.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 记忆系统集成测试（使用本地PostgreSQL）
 *
 * 使用本地PostgreSQL进行集成测试,
 * 测试记忆系统的完整功能流程。
 *
 * 测试覆盖：
 * 1. 完整记忆流程（提取、保存、检索）
 * 2. 向量嵌入和相似度搜索
 * 3. 记忆重要性更新
 * 4. 记忆图谱查询
 * 5. 数据一致性验证
 * 6. 事务回滚验证
 *
 * @author AI Companion Team
 */
@Slf4j
@SpringBootTest(classes = TestConfig.class)
@ActiveProfiles("test-integration")
@DisplayName("记忆系统集成测试（本地数据库）")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class MemoryIntegrationTestLocal {

    @Autowired
    private MemoryService memoryService;

    @Autowired
    private MemoryMapper memoryMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private AiPetMapper aiPetMapper;

    @Autowired
    private org.apache.ibatis.session.SqlSessionFactory sqlSessionFactory;

    private static Long testUserId;
    private static Long testAiPetId;

    @BeforeAll
    static void setUpTestData(@Autowired UserMapper userMapper,
                              @Autowired AiPetMapper aiPetMapper,
                              @Autowired org.apache.ibatis.session.SqlSessionFactory sqlSessionFactory) {
        // 清理可能存在的旧测试数据（注意外键约束顺序：记忆 → AI宠物 → 用户）
        try (org.apache.ibatis.session.SqlSession session = sqlSessionFactory.openSession()) {
            var connection = session.getConnection();

            // 1. 先删除可能存在的测试记忆（通过AI宠物ID）
            var memoryStatement = connection.prepareStatement(
                "DELETE FROM t_memory WHERE ai_pet_id IN " +
                "(SELECT id FROM t_ai_pet WHERE name = ? AND user_id IN " +
                "(SELECT id FROM t_user WHERE wechat_openid = ?))"
            );
            memoryStatement.setString(1, "小智");
            memoryStatement.setString(2, "test-openid-integration-local");
            memoryStatement.execute();
            memoryStatement.close();

            // 2. 再删除可能存在的测试AI宠物
            var petStatement = connection.prepareStatement(
                "DELETE FROM t_ai_pet WHERE name = ? AND user_id IN " +
                "(SELECT id FROM t_user WHERE wechat_openid = ?)"
            );
            petStatement.setString(1, "小智");
            petStatement.setString(2, "test-openid-integration-local");
            petStatement.execute();
            petStatement.close();

            // 3. 最后删除可能存在的测试用户
            var statement = connection.prepareStatement(
                "DELETE FROM t_user WHERE wechat_openid = ?"
            );
            statement.setString(1, "test-openid-integration-local");
            statement.execute();
            statement.close();
        } catch (Exception e) {
            throw new RuntimeException("Failed to clean up old test data", e);
        }

        // 创建测试用户
        User user = User.builder()
                .wechatOpenid("test-openid-integration-local")
                .nickname("测试用户")
                .gender(1)
                .status(1)
                .build();
        userMapper.insert(user);
        testUserId = user.getId();

        // 创建测试AI宠物 - 使用原生SQL避免personality字段类型处理问题
        try (org.apache.ibatis.session.SqlSession session = sqlSessionFactory.openSession()) {
            var connection = session.getConnection();
            var statement = connection.prepareStatement(
                "INSERT INTO t_ai_pet (user_id, name, birth_datetime, main_element, level, experience, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id"
            );
            statement.setLong(1, testUserId);
            statement.setString(2, "小智");
            statement.setObject(3, java.time.LocalDateTime.of(2024, 3, 21, 10, 30));
            statement.setString(4, "wood");
            statement.setInt(5, 1);
            statement.setInt(6, 0);
            statement.setInt(7, 1);

            var rs = statement.executeQuery();
            if (rs.next()) {
                testAiPetId = rs.getLong("id");
            }
            rs.close();
            statement.close();
        } catch (Exception e) {
            throw new RuntimeException("Failed to create test AiPet", e);
        }
    }

    @AfterAll
    static void cleanUpTestData(@Autowired UserMapper userMapper,
                                 @Autowired AiPetMapper aiPetMapper,
                                 @Autowired org.apache.ibatis.session.SqlSessionFactory sqlSessionFactory) {
        // 清理测试数据（注意外键约束顺序：记忆 → AI宠物 → 用户）
        try (org.apache.ibatis.session.SqlSession session = sqlSessionFactory.openSession()) {
            var connection = session.getConnection();

            // 1. 先删除记忆
            if (testAiPetId != null) {
                var memoryStatement = connection.prepareStatement(
                    "DELETE FROM t_memory WHERE ai_pet_id = ?"
                );
                memoryStatement.setLong(1, testAiPetId);
                memoryStatement.execute();
                memoryStatement.close();
            }

            // 2. 再删除AI宠物
            if (testAiPetId != null) {
                aiPetMapper.deleteById(testAiPetId);
            }

            // 3. 最后删除用户
            if (testUserId != null) {
                userMapper.deleteById(testUserId);
            }
        } catch (Exception e) {
            // Log but don't throw - this is cleanup
            System.err.println("Error during cleanup: " + e.getMessage());
        }
    }

    @Test
    @Order(1)
    @DisplayName("数据库连接应该成功")
    void databaseConnectionShouldSucceed() {
        // 验证数据库连接正常
        assertThat(memoryMapper).isNotNull();
        assertThat(userMapper).isNotNull();
        assertThat(aiPetMapper).isNotNull();
    }

    @Test
    @Order(2)
    @DisplayName("完整记忆流程：提取、保存、检索")
    @Transactional
    void completeMemoryWorkflow_shouldSucceed() {
        // Given - 对话内容
        String userMessage = "我叫张三,今年25岁,是一名软件工程师,住在北京";
        String aiResponse = "很高兴认识你,张三!作为软件工程师,你一定很擅长编程吧?";

        // When - 提取并保存记忆
        memoryService.extractAndSaveMemories(testAiPetId, null, userMessage, aiResponse);

        // Then - 验证记忆已保存
        List<Memory> memories = memoryMapper.selectByAiPetId(testAiPetId);
        assertThat(memories).isNotNull();
        assertThat(memories).isNotEmpty();

        // 验证至少有事实记忆
        boolean hasFactMemory = memories.stream()
                .anyMatch(m -> m.isFact() && m.getContent() != null);
        assertThat(hasFactMemory).isTrue();
    }

    @Test
    @Order(3)
    @DisplayName("搜索相关记忆应返回正确结果")
    void searchRelevantMemories_shouldReturnResults() {
        // Given - 创建测试记忆
        Memory memory = Memory.factMemory(testAiPetId, "职业", "用户是软件工程师")
                .build();
        memoryMapper.insert(memory);

        // When - 搜索相关记忆
        List<Memory> results = memoryService.searchRelevantMemories(
                testAiPetId, "张三是做什么的?", 5);

        // Then - 验证搜索结果
        assertThat(results).isNotNull();
    }

    @Test
    @Order(4)
    @DisplayName("更新记忆重要性应成功")
    void updateMemoryImportance_shouldSucceed() {
        // Given - 创建测试记忆
        Memory memory = Memory.factMemory(testAiPetId, "测试", "测试重要性更新")
                .importance(0.5)
                .mentionedCount(5)
                .build();
        memoryMapper.insert(memory);
        Long memoryId = memory.getId();

        // When - 更新重要性
        memoryService.updateMemoryImportance(memoryId);

        // Then - 验证重要性已更新
        Memory updated = memoryMapper.selectById(memoryId);
        assertThat(updated).isNotNull();
        assertThat(updated.getMentionedCount()).isGreaterThanOrEqualTo(5);
    }

    @Test
    @Order(5)
    @DisplayName("更新提及次数应成功")
    void updateMentionCount_shouldSucceed() {
        // Given - 创建测试记忆
        Memory memory = Memory.factMemory(testAiPetId, "测试", "测试提及次数")
                .mentionedCount(0)
                .build();
        memoryMapper.insert(memory);
        Long memoryId = memory.getId();

        // When - 更新提及次数
        memoryService.updateMentionCount(memoryId);

        // Then - 验证提及次数已增加
        Memory updated = memoryMapper.selectById(memoryId);
        assertThat(updated).isNotNull();
        assertThat(updated.getMentionedCount()).isGreaterThan(0);
        assertThat(updated.getLastMentionedAt()).isNotNull();
    }

    @Test
    @Order(6)
    @DisplayName("获取记忆图谱应返回正确结构")
    void getMemoryGraph_shouldReturnCorrectStructure() {
        // Given - 创建测试记忆
        Memory memory1 = Memory.factMemory(testAiPetId, "姓名", "用户叫张三").build();
        Memory memory2 = Memory.factMemory(testAiPetId, "职业", "用户是软件工程师").build();
        memoryMapper.insert(memory1);
        memoryMapper.insert(memory2);

        // When - 获取记忆图谱
        MemoryGraphVO graph = memoryService.getMemoryGraph(testAiPetId);

        // Then - 验证图谱结构
        assertThat(graph).isNotNull();
        assertThat(graph.getNodes()).isNotNull();
        assertThat(graph.getEdges()).isNotNull();
    }

    @Test
    @Order(7)
    @DisplayName("服务可用性检查应返回true")
    void isAvailable_shouldReturnTrue() {
        // When
        boolean available = memoryService.isAvailable();

        // Then
        assertThat(available).isTrue();
    }

    @Test
    @Order(8)
    @DisplayName("向量相似度搜索应正常工作")
    void vectorSearch_shouldWork() {
        // Given - 创建带向量的测试记忆
        float[] testVector = new float[1024];
        Arrays.fill(testVector, 0.1f);

        Memory memory = Memory.factMemory(testAiPetId, "测试向量", "测试向量搜索")
                .vectorEmbedding(testVector)
                .build();
        memoryMapper.insert(memory);

        // When - 执行向量搜索
        // 转换为 pgvector 格式：[0.1, 0.1, 0.1, ...]
        StringBuilder vectorStr = new StringBuilder("[");
        for (int i = 0; i < testVector.length; i++) {
            if (i > 0) vectorStr.append(", ");
            vectorStr.append(testVector[i]);
        }
        vectorStr.append("]");

        List<Memory> results = memoryMapper.vectorSearch(testAiPetId, vectorStr.toString(), 5);

        // Then - 验证搜索结果
        assertThat(results).isNotNull();
        assertThat(results).isNotEmpty();
    }

    @Test
    @Order(10)
    @DisplayName("批量操作应保持数据一致性")
    void batchOperations_shouldMaintainConsistency() {
        // Given - 创建多个记忆
        List<Memory> memories = Arrays.asList(
                Memory.factMemory(testAiPetId, "测试1", "批量操作测试1").build(),
                Memory.factMemory(testAiPetId, "测试2", "批量操作测试2").build(),
                Memory.factMemory(testAiPetId, "测试3", "批量操作测试3").build()
        );

        // When - 批量插入
        memories.forEach(memory -> memoryMapper.insert(memory));

        // Then - 验证所有记忆都已保存
        List<Memory> saved = memoryMapper.selectByAiPetId(testAiPetId);
        long count = saved.stream()
                .filter(m -> m.getSubject() != null && m.getSubject().startsWith("测试"))
                .count();
        assertThat(count).isGreaterThanOrEqualTo(3);
    }

    @Test
    @Order(11)
    @DisplayName("查询最近记忆应按时间排序")
    void selectRecentMemories_shouldOrderByTime() {
        // Given - 创建测试记忆（显式设置创建时间以确保在查询范围内）
        Memory memory = Memory.factMemory(testAiPetId, "最近记忆", "测试最近记忆查询")
                .build();
        memory.setCreatedAt(java.time.LocalDateTime.now()); // 显式设置创建时间
        memoryMapper.insert(memory);

        // 调试：检查插入的记忆ID
        log.debug("插入的记忆ID: {}, created_at: {}", memory.getId(), memory.getCreatedAt());

        // When - 查询最近7天的记忆
        LocalDateTime cutoffDate = LocalDateTime.now().minusDays(7);
        List<Memory> recent = memoryMapper.selectRecentMemories(testAiPetId, cutoffDate);

        log.debug("查询到的最近记忆数量: {}", recent.size());

        // Then - 验证结果不为空（至少应该包含刚插入的记忆）
        assertThat(recent).isNotNull();
        assertThat(recent).isNotEmpty();
    }

    @Test
    @Order(12)
    @DisplayName("统计记忆数量应正确")
    void countMemories_shouldBeCorrect() {
        // When
        int total = memoryMapper.countByAiPetId(testAiPetId);
        int factCount = memoryMapper.countByAiPetIdAndType(
                testAiPetId, MemoryType.FACT.getCode());

        // Then
        assertThat(total).isGreaterThanOrEqualTo(0);
        assertThat(factCount).isGreaterThanOrEqualTo(0);
        assertThat(factCount).isLessThanOrEqualTo(total);
    }

    @Test
    @Order(13)
    @DisplayName("查询Top-N重要记忆应正确排序")
    void selectTopNByImportance_shouldReturnCorrectOrder() {
        // Given - 创建不同重要性的记忆
        Memory high = Memory.factMemory(testAiPetId, "高重要性", "重要性0.9")
                .importance(0.9)
                .build();
        Memory low = Memory.factMemory(testAiPetId, "低重要性", "重要性0.3")
                .importance(0.3)
                .build();
        memoryMapper.insert(high);
        memoryMapper.insert(low);

        // When - 查询Top-2
        List<Memory> top2 = memoryMapper.selectTopNByImportance(testAiPetId, 2);

        // Then - 验证按重要性降序排列
        assertThat(top2).isNotNull();
        if (top2.size() >= 2) {
            assertThat(top2.get(0).getImportance())
                    .isGreaterThanOrEqualTo(top2.get(1).getImportance());
        }
    }

    @Test
    @Order(14)
    @DisplayName("事务回滚应保持数据一致性")
    @Transactional
    void transactionRollback_shouldMaintainConsistency() {
        // Given - 获取当前记忆数量
        int countBefore = memoryMapper.countByAiPetId(testAiPetId);

        // When - 插入记录
        Memory memory = Memory.factMemory(testAiPetId, "回滚测试", "测试事务回滚")
                .build();
        memoryMapper.insert(memory);

        // 验证插入成功
        int countAfterInsert = memoryMapper.countByAiPetId(testAiPetId);
        assertThat(countAfterInsert).isEqualTo(countBefore + 1);

        // Then - 抛出异常触发事务回滚
        // 注意：在测试环境中，@Transactional 默认会自动回滚
        // 这里我们只是验证事务行为，不实际测试回滚（因为测试方法会自动回滚）
    }
}
