package com.aicompanion.application.service.knowledge;

import com.aicompanion.application.service.embedding.EmbeddingService;
import com.aicompanion.domain.dto.request.CreateKnowledgeRequest;
import com.aicompanion.domain.dto.request.UpdateKnowledgeRequest;
import com.aicompanion.domain.dto.response.KnowledgeVO;
import com.aicompanion.domain.entity.Knowledge;
import com.aicompanion.domain.enums.ErrorCode;
import com.aicompanion.domain.exception.BizException;
import com.aicompanion.infrastructure.mapper.KnowledgeMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 知识库CRUD服务实现
 *
 * @author AI Companion Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeServiceImpl implements KnowledgeService {

    private final KnowledgeMapper knowledgeMapper;
    private final EmbeddingService embeddingService;

    @Override
    @Transactional
    public KnowledgeVO create(CreateKnowledgeRequest request) {
        log.info("创建知识: category={}, title={}", request.getCategory(), request.getTitle());

        Knowledge knowledge = Knowledge.builder()
                .category(request.getCategory())
                .subcategory(request.getSubcategory())
                .title(request.getTitle())
                .content(request.getContent())
                .tags(request.getTags())
                .reference(request.getReference())
                .build();

        // 生成向量嵌入
        generateEmbedding(knowledge);

        knowledgeMapper.insert(knowledge);
        log.info("知识创建成功: id={}", knowledge.getId());

        return KnowledgeVO.from(knowledge);
    }

    @Override
    public KnowledgeVO getById(Long id) {
        if (id == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "知识ID不能为空");
        }

        Knowledge knowledge = knowledgeMapper.selectById(id);
        if (knowledge == null) {
            throw new BizException(ErrorCode.KNOWLEDGE_NOT_FOUND, "知识不存在: id=" + id);
        }

        return KnowledgeVO.from(knowledge);
    }

    @Override
    @Transactional
    public KnowledgeVO update(Long id, UpdateKnowledgeRequest request) {
        log.info("更新知识: id={}", id);

        Knowledge knowledge = knowledgeMapper.selectById(id);
        if (knowledge == null) {
            throw new BizException(ErrorCode.KNOWLEDGE_NOT_FOUND, "知识不存在: id=" + id);
        }

        boolean contentChanged = false;

        if (request.getCategory() != null) {
            knowledge.setCategory(request.getCategory());
        }
        if (request.getSubcategory() != null) {
            knowledge.setSubcategory(request.getSubcategory());
        }
        if (request.getTitle() != null) {
            knowledge.setTitle(request.getTitle());
        }
        if (request.getContent() != null && !request.getContent().equals(knowledge.getContent())) {
            knowledge.setContent(request.getContent());
            contentChanged = true;
        }
        if (request.getTags() != null) {
            knowledge.setTags(request.getTags());
        }
        if (request.getReference() != null) {
            knowledge.setReference(request.getReference());
        }

        // 内容变更时重新生成向量
        if (contentChanged) {
            generateEmbedding(knowledge);
        }

        knowledgeMapper.updateById(knowledge);
        log.info("知识更新成功: id={}", id);

        return KnowledgeVO.from(knowledge);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        log.info("删除知识: id={}", id);

        Knowledge knowledge = knowledgeMapper.selectById(id);
        if (knowledge == null) {
            throw new BizException(ErrorCode.KNOWLEDGE_NOT_FOUND, "知识不存在: id=" + id);
        }

        knowledgeMapper.deleteById(id);
        log.info("知识删除成功: id={}", id);
    }

    @Override
    public KnowledgePageResult list(String category, String keyword, int page, int size) {
        QueryWrapper<Knowledge> wrapper = new QueryWrapper<>();

        if (StringUtils.hasText(category)) {
            wrapper.eq("category", category);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like("title", keyword).or().like("content", keyword));
        }
        wrapper.orderByAsc("category").orderByDesc("created_at");

        Page<Knowledge> pageParam = new Page<>(page, size, true);
        Page<Knowledge> result = knowledgeMapper.selectPage(pageParam, wrapper);
        List<KnowledgeVO> records = result.getRecords().stream().map(KnowledgeVO::from).toList();
        return new KnowledgePageResult(records, result.getTotal());
    }

    @Override
    public List<String> getCategories() {
        return knowledgeMapper.selectAllCategories();
    }

    /**
     * 为知识生成向量嵌入
     */
    private void generateEmbedding(Knowledge knowledge) {
        if (embeddingService != null && embeddingService.isAvailable()) {
            try {
                String embedText = knowledge.getTitle() + " " + knowledge.getContent();
                float[] embedding = embeddingService.embed(embedText);
                knowledge.setVectorEmbedding(embedding);
            } catch (Exception e) {
                log.warn("生成向量嵌入失败: title={}, error={}", knowledge.getTitle(), e.getMessage());
            }
        }
    }
}
