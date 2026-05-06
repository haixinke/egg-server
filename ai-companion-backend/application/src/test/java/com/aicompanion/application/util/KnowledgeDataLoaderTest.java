package com.aicompanion.application.util;

import com.aicompanion.domain.dto.KnowledgeData;
import com.aicompanion.domain.entity.Knowledge;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * KnowledgeDataLoader 单元测试
 */
@DisplayName("KnowledgeDataLoader 测试")
class KnowledgeDataLoaderTest {

    private KnowledgeDataLoader dataLoader;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        dataLoader = new KnowledgeDataLoader();
    }

    @Test
    @DisplayName("从 JSON 文件加载知识数据")
    void loadFromJson() throws IOException {
        // 准备测试 JSON 文件
        String jsonContent = """
            [
              {
                "category": "psychology",
                "subcategory": "emotional_support",
                "title": "同理心倾听",
                "content": "积极倾听是理解他人情感的关键技巧。",
                "tags": ["empathy", "listening"],
                "reference": "心理学导论"
              },
              {
                "category": "philosophy",
                "subcategory": "mindfulness",
                "title": "正念冥想",
                "content": "正念是一种专注于当下的实践方法。",
                "tags": ["mindfulness"],
                "reference": null
              }
            ]
            """;

        Path jsonFile = tempDir.resolve("test-knowledge.json");
        Files.writeString(jsonFile, jsonContent);

        // 执行
        List<KnowledgeData> dataList = dataLoader.loadFromJson(jsonFile.toString());

        // 验证
        assertThat(dataList).hasSize(2);

        KnowledgeData data1 = dataList.get(0);
        assertThat(data1.category()).isEqualTo("psychology");
        assertThat(data1.subcategory()).isEqualTo("emotional_support");
        assertThat(data1.title()).isEqualTo("同理心倾听");
        assertThat(data1.content()).isEqualTo("积极倾听是理解他人情感的关键技巧。");
        assertThat(data1.tags()).containsExactly("empathy", "listening");
        assertThat(data1.reference()).isEqualTo("心理学导论");

        KnowledgeData data2 = dataList.get(1);
        assertThat(data2.category()).isEqualTo("philosophy");
        assertThat(data2.reference()).isNull();
    }

    @Test
    @DisplayName("加载 JSON 文件失败 - 文件不存在")
    void loadFromJson_fileNotFound() {
        String nonExistentFile = "/path/to/non-existent.json";

        assertThatThrownBy(() -> dataLoader.loadFromJson(nonExistentFile))
            .isInstanceOf(IOException.class)
            .hasMessageContaining("知识数据文件不存在");
    }

    @Test
    @DisplayName("加载 JSON 文件失败 - 格式错误")
    void loadFromJson_invalidFormat() throws IOException {
        String invalidJson = "{ invalid json }";
        Path jsonFile = tempDir.resolve("invalid.json");
        Files.writeString(jsonFile, invalidJson);

        assertThatThrownBy(() -> dataLoader.loadFromJson(jsonFile.toString()))
            .isInstanceOf(IOException.class);
    }

    @Test
    @DisplayName("从目录加载所有 JSON 文件")
    void loadFromDirectory() throws IOException {
        // 准备多个 JSON 文件
        String json1 = """
            [
              {
                "category": "psychology",
                "subcategory": "test",
                "title": "测试1",
                "content": "内容1",
                "tags": ["tag1"],
                "reference": "ref1"
              }
            ]
            """;

        String json2 = """
            [
              {
                "category": "philosophy",
                "subcategory": "test",
                "title": "测试2",
                "content": "内容2",
                "tags": ["tag2"],
                "reference": "ref2"
              }
            ]
            """;

        Files.writeString(tempDir.resolve("psychology.json"), json1);
        Files.writeString(tempDir.resolve("philosophy.json"), json2);

        // 执行
        List<KnowledgeData> dataList = dataLoader.loadFromDirectory(tempDir.toString());

        // 验证
        assertThat(dataList).hasSize(2);
        assertThat(dataList.stream().map(KnowledgeData::category))
            .containsExactlyInAnyOrder("psychology", "philosophy");
    }

    @Test
    @DisplayName("从目录加载失败 - 目录不存在")
    void loadFromDirectory_notFound() {
        String nonExistentDir = "/path/to/non-existent-dir";

        assertThatThrownBy(() -> dataLoader.loadFromDirectory(nonExistentDir))
            .isInstanceOf(IOException.class)
            .hasMessageContaining("知识数据目录不存在");
    }

    @Test
    @DisplayName("将 DTO 转换为实体")
    void toEntity() {
        KnowledgeData data = new KnowledgeData(
            "psychology",
            "emotional_support",
            "同理心倾听",
            "积极倾听是理解他人情感的关键技巧。",
            new String[]{"empathy", "listening"},
            "心理学导论"
        );

        Knowledge entity = dataLoader.toEntity(data);

        assertThat(entity.getCategory()).isEqualTo("psychology");
        assertThat(entity.getSubcategory()).isEqualTo("emotional_support");
        assertThat(entity.getTitle()).isEqualTo("同理心倾听");
        assertThat(entity.getContent()).isEqualTo("积极倾听是理解他人情感的关键技巧。");
        assertThat(entity.getTags()).containsExactly("empathy", "listening");
        assertThat(entity.getReference()).isEqualTo("心理学导论");
        assertThat(entity.getVectorEmbedding()).isNull();  // 向量嵌入未生成
    }

    @Test
    @DisplayName("批量转换 DTO 为实体")
    void toEntityList() {
        List<KnowledgeData> dataList = List.of(
            new KnowledgeData(
                "psychology",
                "test1",
                "标题1",
                "内容1",
                new String[]{"tag1"},
                "ref1"
            ),
            new KnowledgeData(
                "philosophy",
                "test2",
                "标题2",
                "内容2",
                new String[]{"tag2"},
                "ref2"
            )
        );

        List<Knowledge> entities = dataLoader.toEntityList(dataList);

        assertThat(entities).hasSize(2);
        assertThat(entities.get(0).getCategory()).isEqualTo("psychology");
        assertThat(entities.get(1).getCategory()).isEqualTo("philosophy");
    }
}
