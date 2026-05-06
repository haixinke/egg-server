package com.aicompanion.tools;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 知识库SQL生成工具
 *
 * 从JSON文件生成包含向量嵌入的SQL插入语句
 *
 * @author AI Companion Team
 */
public class GenerateKnowledgeSql {

    private static final String ZHIPU_API_KEY = System.getenv("ZHIPUAI_API_KEY");
    private static final String ZHIPU_EMBEDDING_URL = "https://open.bigmodel.cn/api/paas/v4/embeddings";
    private static final ObjectMapper objectMapper = new ObjectMapper();

    static {
        objectMapper.registerModule(new JavaTimeModule());
    }

    public static void main(String[] args) throws Exception {
        if (ZHIPU_API_KEY == null || ZHIPU_API_KEY.isEmpty()) {
            System.err.println("错误: 请设置环境变量 ZHIPUAI_API_KEY");
            System.exit(1);
        }

        Path knowledgeDir = Paths.get(System.getProperty("user.home"),
            "codes/projects/ai-companion/data/knowledge");

        Path sqlDir = Paths.get(System.getProperty("user.home"),
            "codes/projects/ai-companion/sql/generated");
        Files.createDirectories(sqlDir);

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));

        // 处理每个JSON文件
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(knowledgeDir, "*.json")) {
            for (Path jsonFile : stream) {
                String fileName = jsonFile.getFileName().toString().replace(".json", "");
                Path sqlFile = sqlDir.resolve(fileName + "_" + timestamp + ".sql");

                System.out.println("处理文件: " + jsonFile);
                processJsonFile(jsonFile, sqlFile);
                System.out.println("生成SQL: " + sqlFile);
            }
        }

        // 生成汇总SQL文件
        Path allSqlFile = sqlDir.resolve("all_knowledge_" + timestamp + ".sql");
        generateCombinedSql(sqlDir, allSqlFile, timestamp);
        System.out.println("\n汇总SQL文件: " + allSqlFile);
    }

    private static void processJsonFile(Path jsonFile, Path sqlFile) throws Exception {
        // 读取JSON数据
        String jsonContent = Files.readString(jsonFile);
        List<Map<String, Object>> knowledgeList = objectMapper.readValue(jsonContent,
            objectMapper.getTypeFactory().constructCollectionType(List.class, Map.class));

        try (PrintWriter writer = new PrintWriter(Files.newBufferedWriter(sqlFile))) {
            writer.println("-- 知识库数据导入SQL");
            writer.println("-- 生成时间: " + LocalDateTime.now());
            writer.println("-- 数据源: " + jsonFile.getFileName());
            writer.println();
            writer.println("BEGIN;");
            writer.println();

            for (int i = 0; i < knowledgeList.size(); i++) {
                Map<String, Object> knowledge = knowledgeList.get(i);

                String category = (String) knowledge.get("category");
                String subcategory = (String) knowledge.get("subcategory");
                String title = (String) knowledge.get("title");
                String content = (String) knowledge.get("content");
                List<String> tags = (List<String>) knowledge.get("tags");
                String reference = (String) knowledge.get("reference");

                System.out.println(String.format("  [%d/%d] 生成向量: %s",
                    i + 1, knowledgeList.size(), title));

                // 生成向量嵌入
                float[] embedding = generateEmbedding(title + ": " + content);

                // 生成INSERT语句
                String insertSql = generateInsertSql(category, subcategory, title, content, tags, reference, embedding);
                writer.println(insertSql);
                writer.println();
            }

            writer.println("COMMIT;");
        }
    }

    private static float[] generateEmbedding(String text) throws Exception {
        // 构建请求体
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", "embedding-3");
        requestBody.put("input", text);
        requestBody.put("dimensions", 1024);  // 指定向量维度为1024

        String requestJson = objectMapper.writeValueAsString(requestBody);

        // 发送HTTP请求
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(ZHIPU_EMBEDDING_URL))
            .header("Authorization", "Bearer " + ZHIPU_API_KEY)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(requestJson))
            .build();

        HttpClient client = HttpClient.newHttpClient();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new RuntimeException("Embedding API调用失败: " + response.statusCode() + " - " + response.body());
        }

        // 解析响应
        Map<String, Object> responseMap = objectMapper.readValue(response.body(), Map.class);
        List<Map<String, Object>> data = (List<Map<String, Object>>) responseMap.get("data");
        List<Number> embeddingList = (List<Number>) data.get(0).get("embedding");

        // 转换为float数组
        float[] embedding = new float[embeddingList.size()];
        for (int i = 0; i < embeddingList.size(); i++) {
            embedding[i] = embeddingList.get(i).floatValue();
        }

        return embedding;
    }

    private static String generateInsertSql(String category, String subcategory, String title,
                                            String content, List<String> tags, String reference,
                                            float[] embedding) {
        StringBuilder sql = new StringBuilder();
        sql.append("INSERT INTO t_knowledge ");
        sql.append("(category, subcategory, title, content, tags, vector_embedding, reference, created_at) ");
        sql.append("VALUES (");

        // category
        sql.append("'").append(escapeSql(category)).append("', ");

        // subcategory
        sql.append(subcategory != null ? "'" + escapeSql(subcategory) + "'" : "NULL").append(", ");

        // title
        sql.append(title != null ? "'" + escapeSql(title) + "'" : "NULL").append(", ");

        // content
        sql.append("'").append(escapeSql(content)).append("', ");

        // tags (PostgreSQL数组格式)
        if (tags != null && !tags.isEmpty()) {
            sql.append("ARRAY[");
            sql.append(tags.stream()
                .map(tag -> "'" + escapeSql(tag) + "'")
                .collect(Collectors.joining(", ")));
            sql.append("]::TEXT[], ");
        } else {
            sql.append("NULL, ");
        }

        // vector_embedding (PostgreSQL vector格式)
        sql.append("'[");
        for (int i = 0; i < embedding.length; i++) {
            if (i > 0) sql.append(",");
            sql.append(String.format("%.8f", embedding[i]));
        }
        sql.append("]'::vector, ");

        // reference
        sql.append(reference != null ? "'" + escapeSql(reference) + "'" : "NULL").append(", ");

        // created_at
        sql.append("CURRENT_TIMESTAMP");

        sql.append(");");

        return sql.toString();
    }

    private static String escapeSql(String str) {
        if (str == null) return null;
        return str.replace("'", "''");
    }

    private static void generateCombinedSql(Path sqlDir, Path allSqlFile, String timestamp) throws IOException {
        try (PrintWriter writer = new PrintWriter(Files.newBufferedWriter(allSqlFile))) {
            writer.println("-- 知识库完整数据导入SQL");
            writer.println("-- 生成时间: " + LocalDateTime.now());
            writer.println("-- 包含所有知识类别");
            writer.println();
            writer.println("-- 清空现有数据");
            writer.println("TRUNCATE TABLE t_knowledge CASCADE;");
            writer.println();

            // 合并所有SQL文件
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(sqlDir, "*_" + timestamp + ".sql")) {
                for (Path sqlFile : stream) {
                    if (!sqlFile.equals(allSqlFile)) {
                        List<String> lines = Files.readAllLines(sqlFile);
                        // 跳过BEGIN和COMMIT，只保留INSERT语句
                        for (String line : lines) {
                            if (!line.trim().equals("BEGIN;") && !line.trim().equals("COMMIT;")) {
                                writer.println(line);
                            }
                        }
                        writer.println();
                    }
                }
            }

            writer.println("-- 验证导入结果");
            writer.println("SELECT category, COUNT(*) as count FROM t_knowledge GROUP BY category ORDER BY category;");
        }
    }
}
