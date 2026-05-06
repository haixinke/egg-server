package com.aicompanion.application.service.embedding;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Embedding服务实现
 *
 * 使用EmbeddingProviderManager管理底层Provider，实现故障转移
 *
 * @author AI Companion Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmbeddingServiceImpl implements EmbeddingService {

    private final EmbeddingProviderManager providerManager;

    @Override
    public float[] embed(String text) throws EmbeddingException {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("输入文本不能为空");
        }

        try {
            EmbeddingProvider provider = providerManager.getPrimaryProvider();
            return provider.embed(text);
        } catch (Exception e) {
            log.error("Embedding生成失败: {}", e.getMessage());
            throw EmbeddingException.apiError("Embedding生成失败", e);
        }
    }

    @Override
    public float[][] embedBatch(String[] texts) throws EmbeddingException {
        if (texts == null || texts.length == 0) {
            throw new IllegalArgumentException("文本列表不能为空");
        }

        try {
            EmbeddingProvider provider = providerManager.getPrimaryProvider();
            List<String> textList = List.of(texts);
            List<float[]> results = provider.embedBatch(textList);

            // 转换为数组形式
            float[][] embeddings = new float[results.size()][];
            for (int i = 0; i < results.size(); i++) {
                embeddings[i] = results.get(i);
            }
            return embeddings;
        } catch (Exception e) {
            log.error("批量Embedding生成失败: {}", e.getMessage());
            throw EmbeddingException.apiError("批量Embedding生成失败", e);
        }
    }

    @Override
    public int getDimension() {
        try {
            EmbeddingProvider provider = providerManager.getPrimaryProvider();
            return provider.getDimension();
        } catch (Exception e) {
            log.warn("获取向量维度失败，返回默认值1024: {}", e.getMessage());
            return 1024;
        }
    }

    @Override
    public boolean isAvailable() {
        try {
            EmbeddingProvider provider = providerManager.getPrimaryProvider();
            return provider != null;
        } catch (Exception e) {
            log.warn("Embedding服务不可用: {}", e.getMessage());
            return false;
        }
    }
}
