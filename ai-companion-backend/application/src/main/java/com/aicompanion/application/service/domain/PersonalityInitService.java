package com.aicompanion.application.service.domain;

import com.aicompanion.application.service.domain.EightCharCalculator.EightCharResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * AI性格初始化服务
 *
 * 功能：根据八字五行初始化AI性格参数
 *
 * @author AI Companion Team
 */
@Slf4j
@Service
public class PersonalityInitService {

    /**
     * 根据八字计算结果初始化性格参数
     *
     * @param eightCharResult 八字结果
     * @return 性格参数Map（rationality, empathy, humor）
     */
    public Map<String, Double> initPersonality(EightCharResult eightCharResult) {
        String mainElement = eightCharResult.getMainElement();

        Map<String, Double> personality = new HashMap<>();

        switch (mainElement) {
            case "metal" -> {
                // 金主义：性格坚毅果断，理性高
                personality.put("rationality", 0.8);
                personality.put("empathy", 0.5);
                personality.put("humor", 0.4);
            }
            case "wood" -> {
                // 木主仁：性格温和善良，共情高
                personality.put("rationality", 0.6);
                personality.put("empathy", 0.9);
                personality.put("humor", 0.5);
            }
            case "water" -> {
                // 水主智：性格聪明灵活，均衡发展
                personality.put("rationality", 0.7);
                personality.put("empathy", 0.6);
                personality.put("humor", 0.7);
            }
            case "fire" -> {
                // 火主礼：性格热情开朗，幽默高
                personality.put("rationality", 0.5);
                personality.put("empathy", 0.7);
                personality.put("humor", 0.9);
            }
            case "earth" -> {
                // 土主信：性格稳重踏实，理性均衡
                personality.put("rationality", 0.7);
                personality.put("empathy", 0.7);
                personality.put("humor", 0.5);
            }
            default -> {
                // 默认均衡性格
                personality.put("rationality", 0.6);
                personality.put("empathy", 0.6);
                personality.put("humor", 0.6);
            }
        }

        log.info("性格初始化: 五行={} -> 性格参数={}", mainElement, personality);

        return personality;
    }

    /**
     * 根据主五行直接初始化性格参数
     *
     * @param mainElement 主五行（金木水火土）
     * @return 性格参数Map
     */
    public Map<String, Double> initPersonality(String mainElement) {
        EightCharResult mockResult = EightCharResult.builder()
                .mainElement(mainElement)
                .build();

        return initPersonality(mockResult);
    }

    /**
     * 验证性格参数是否合法
     *
     * @param personality 性格参数
     * @return true-合法，false-不合法
     */
    public boolean validatePersonality(Map<String, Double> personality) {
        if (personality == null || personality.size() != 3) {
            return false;
        }

        Double rationality = personality.get("rationality");
        Double empathy = personality.get("empathy");
        Double humor = personality.get("humor");

        if (rationality == null || empathy == null || humor == null) {
            return false;
        }

        // 检查范围是否在0-1之间
        if (rationality < 0.0 || rationality > 1.0 ||
            empathy < 0.0 || empathy > 1.0 ||
            humor < 0.0 || humor > 1.0) {
            return false;
        }

        return true;
    }

    /**
     * Clamp性格参数到合法范围
     *
     * @param personality 性格参数
     * @return Clamp后的性格参数
     */
    public Map<String, Double> clampPersonality(Map<String, Double> personality) {
        Map<String, Double> clamped = new HashMap<>();

        if (personality == null) {
            // 返回默认值
            clamped.put("rationality", 0.5);
            clamped.put("empathy", 0.5);
            clamped.put("humor", 0.5);
            return clamped;
        }

        clamped.put("rationality", clamp(personality.get("rationality")));
        clamped.put("empathy", clamp(personality.get("empathy")));
        clamped.put("humor", clamp(personality.get("humor")));

        return clamped;
    }

    /**
     * Clamp单个值到0-1范围
     */
    private double clamp(Double value) {
        if (value == null) {
            return 0.5;
        }
        return Math.max(0.0, Math.min(1.0, value));
    }
}
