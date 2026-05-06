package com.aicompanion.application.service.knowledge;

import com.aicompanion.domain.dto.request.CreateKnowledgeRequest;
import com.aicompanion.domain.dto.request.UpdateKnowledgeRequest;
import com.aicompanion.domain.dto.response.KnowledgeVO;

import java.util.List;

/**
 * 知识库CRUD服务接口
 *
 * @author AI Companion Team
 */
public interface KnowledgeService {

    /**
     * 创建知识
     */
    KnowledgeVO create(CreateKnowledgeRequest request);

    /**
     * 根据ID查询知识
     */
    KnowledgeVO getById(Long id);

    /**
     * 更新知识
     */
    KnowledgeVO update(Long id, UpdateKnowledgeRequest request);

    /**
     * 删除知识
     */
    void delete(Long id);

    /**
     * 分页查询知识列表，返回记录和总数
     */
    record KnowledgePageResult(List<KnowledgeVO> records, long total) {}

    KnowledgePageResult list(String category, String keyword, int page, int size);

    /**
     * 获取所有分类
     */
    List<String> getCategories();
}
