package com.aicompanion.application.service.growth;

import com.aicompanion.domain.event.DialogueCompletedEvent;

/**
 * AI成长引擎接口
 * <p>
 * 负责处理AI性格的动态成长逻辑，包括性格参数微调、经验值更新等
 * </p>
 *
 * @author AI Companion Team
 */
public interface GrowthEngine {

    /**
     * 处理对话完成后的AI成长逻辑
     *
     * @param event 对话完成事件
     */
    void growAfterChat(DialogueCompletedEvent event);

    /**
     * 记录AI成长里程碑（可选功能，后续迭代）
     *
     * @param aiPetId   AI宠物ID
     * @param milestone 里程碑描述
     */
    default void recordGrowthMilestone(Long aiPetId, String milestone) {
        // 默认空实现，后续迭代补充
    }
}
