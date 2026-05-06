package com.aicompanion.application.util;

import com.aicompanion.domain.dto.KnowledgeData;
import com.aicompanion.domain.entity.Knowledge;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 知识数据加载器
 *
 * <p>从 JSON 文件加载知识数据并转换为实体
 */
@Slf4j
@Component
public class KnowledgeDataLoader {

    private final ObjectMapper objectMapper;

    public KnowledgeDataLoader() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    /**
     * 从 JSON 文件加载知识数据
     *
     * @param filePath JSON 文件路径
     * @return 知识数据列表
     * @throws IOException 文件读取或解析失败
     */
    public List<KnowledgeData> loadFromJson(String filePath) throws IOException {
        log.info("加载知识数据文件: {}", filePath);

        File file = new File(filePath);
        if (!file.exists()) {
            throw new IOException("知识数据文件不存在: " + filePath);
        }

        KnowledgeData[] dataArray = objectMapper.readValue(file, KnowledgeData[].class);
        List<KnowledgeData> dataList = Arrays.asList(dataArray);

        log.info("成功加载 {} 条知识数据", dataList.size());
        return dataList;
    }

    /**
     * 从目录加载所有 JSON 文件
     *
     * @param directoryPath 目录路径
     * @return 知识数据列表
     * @throws IOException 文件读取或解析失败
     */
    public List<KnowledgeData> loadFromDirectory(String directoryPath) throws IOException {
        log.info("从目录加载知识数据: {}", directoryPath);

        Path dirPath = Paths.get(directoryPath);
        if (!Files.exists(dirPath) || !Files.isDirectory(dirPath)) {
            throw new IOException("知识数据目录不存在: " + directoryPath);
        }

        List<KnowledgeData> allData = new ArrayList<>();

        Files.list(dirPath)
            .filter(path -> path.toString().endsWith(".json"))
            .sorted()
            .forEach(path -> {
                try {
                    List<KnowledgeData> data = loadFromJson(path.toString());
                    allData.addAll(data);
                } catch (IOException e) {
                    log.error("加载知识数据文件失败: {}", path, e);
                    throw new RuntimeException("加载知识数据文件失败: " + path, e);
                }
            });

        log.info("从目录加载了 {} 条知识数据", allData.size());
        return allData;
    }

    /**
     * 将 KnowledgeData DTO 转换为 Knowledge 实体
     *
     * @param data 知识数据 DTO
     * @return Knowledge 实体（不含向量嵌入）
     */
    public Knowledge toEntity(KnowledgeData data) {
        return Knowledge.builder()
            .category(data.category())
            .subcategory(data.subcategory())
            .title(data.title())
            .content(data.content())
            .tags(data.tags())
            .reference(data.reference())
            .build();
    }

    /**
     * 批量转换 DTO 为实体
     *
     * @param dataList 知识数据 DTO 列表
     * @return Knowledge 实体列表
     */
    public List<Knowledge> toEntityList(List<KnowledgeData> dataList) {
        return dataList.stream()
            .map(this::toEntity)
            .toList();
    }
}
