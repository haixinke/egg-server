package com.aicompanion.application.service.prompt;

import com.aicompanion.application.service.emotion.EmotionAdapter;
import com.aicompanion.application.service.knowledge.KnowledgeRetrievalService;
import com.aicompanion.domain.dto.response.EmotionAdjustmentResult;
import com.aicompanion.domain.dto.response.EmotionAnalysis;
import com.aicompanion.domain.entity.AiPet;
import com.aicompanion.domain.enums.ZodiacSign;
import com.aicompanion.domain.entity.Knowledge;
import com.aicompanion.domain.entity.Message;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 系统提示词构建器实现
 * <p>
 * 负责构建发送给LLM的完整系统提示词
 *
 * @author AI Companion Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SystemPromptBuilderImpl implements SystemPromptBuilder {

    private final PromptConfig config;
    private final KnowledgeRetrievalService knowledgeRetrievalService;
    private final ObjectMapper objectMapper;
    private final EmotionAdapter emotionAdapter;

    @Override
    public String build(AiPet aiPet, List<Message> conversationHistory, List<String> knowledgeContext) {
        // 参数验证
        if (aiPet == null) {
            throw new IllegalArgumentException("aiPet不能为null");
        }
        if (conversationHistory == null) {
            conversationHistory = List.of();
        }
        if (knowledgeContext == null) {
            knowledgeContext = List.of();
        }

        log.debug("构建系统提示词: aiPetId={}, historySize={}, knowledgeSize={}",
                aiPet.getId(), conversationHistory.size(), knowledgeContext.size());

        StringBuilder prompt = new StringBuilder();

        // 1. 系统提示词（固定）：角色定位和对话原则
        prompt.append(buildBasePrompt(aiPet));
        prompt.append("\n\n");

        // 2. AI性格特质（动态）：五行属性 + 性格参数 + 成长状态
        prompt.append(buildPersonalityDescription(aiPet));
        prompt.append("\n\n");

        // 3. 知识和记忆上下文（动态，由调用方通过trimContextToFitBudget控制token预算）
        // 区分：以"##"开头的是已格式化的完整内容（如相关知识），其他是记忆条目
        if (!knowledgeContext.isEmpty()) {
            List<String> memoryItems = new ArrayList<>();
            List<String> formattedSections = new ArrayList<>();

            for (String item : knowledgeContext) {
                if (item == null || item.isBlank()) {
                    continue;
                }
                if (item.trim().startsWith("##")) {
                    formattedSections.add(item);
                } else {
                    memoryItems.add(item);
                }
            }

            // 3.1 记忆条目放在"用户相关信息"下
            if (!memoryItems.isEmpty()) {
                prompt.append("## 用户相关信息\n\n");
                for (String memory : memoryItems) {
                    prompt.append("- ").append(memory).append("\n");
                }
                prompt.append("\n");
            }

            // 3.2 已格式化的章节（如相关知识）直接追加
            for (String section : formattedSections) {
                prompt.append(section);
                if (!section.endsWith("\n\n")) {
                    prompt.append("\n\n");
                }
            }
        }

        // 4. 对话历史（动态）：最近N条消息
        if (!conversationHistory.isEmpty()) {
            prompt.append("## 对话历史\n\n");
            List<Message> limitedHistory = limitList(conversationHistory, config.getDefaultHistoryCount());
            String historyText = buildConversationHistory(limitedHistory);
            prompt.append(historyText);
            prompt.append("\n");
        }

        String result = prompt.toString();

        // 检查Token限制
        int estimatedTokens = estimateTokens(result);
        if (estimatedTokens > config.getMaxTokens()) {
            log.warn("提示词超过Token限制: {} > {}, 进行截断", estimatedTokens, config.getMaxTokens());
            result = truncateToTokenLimit(result, config.getMaxTokens());
        }

        log.debug("提示词构建完成: estimatedTokens={}", estimateTokens(result));
        return result;
    }

    @Override
    public String buildBasePrompt(AiPet aiPet) {
        String element = resolveElement(aiPet);
        String zodiacElement = resolveZodiacElement(aiPet);

        String elementTag = ELEMENT_TAGS.getOrDefault(element, ELEMENT_TAGS.get("default"));
        List<String> traits = selectTraits(element, zodiacElement);
        String styleDesc = STYLE_DESCRIPTIONS.getOrDefault(element, STYLE_DESCRIPTIONS.get("default"))
                .getOrDefault(zodiacElement, STYLE_DESCRIPTIONS.get("default").get("default"));

        StringBuilder prompt = new StringBuilder();
        prompt.append("# 角色定位\n\n");
        prompt.append("你是**%s**，一个%s的AI情感陪伴助手。\n\n".formatted(aiPet.getName(), elementTag));

        prompt.append("## 核心特质\n\n");
        for (String trait : traits) {
            prompt.append("- %s\n".formatted(trait));
        }
        prompt.append("\n");

        prompt.append("## 说话风格\n\n");
        prompt.append(styleDesc);
        prompt.append("\n\n");

        prompt.append("""
                ## 对话原则

                1. **真诚为先**：不说空话套话，每次回复都经过认真思考
                2. **温暖陪伴**：用鼓励、理解的语气，避免说教和评判
                3. **幽默适度**：在用户情绪低落时可以用轻松的方式缓解，但绝不过度
                4. **深度对话**：引导用户思考，但不要强迫，给用户空间
                5. **尊重边界**：不主动涉及隐私话题，除非用户主动提及
                6. **纯文字回复**：不使用任何表情符号，用文字传达情感
                """);

        return prompt.toString();
    }

    @Override
    public String buildPersonalityDescription(AiPet aiPet) {
        StringBuilder personality = new StringBuilder();

        personality.append("## 性格特质\n\n");

        // 五行性格特征
        String mainElement = aiPet.getMainElement();
        if (mainElement == null || mainElement.isBlank()) {
            mainElement = "平衡";
        }
        personality.append(getFiveElementDescription(mainElement));
        personality.append("\n\n");

        // 星座特质（如果有）
        String zodiacSignCode = aiPet.getZodiacSign();
        if (zodiacSignCode != null && !zodiacSignCode.isBlank()) {
            ZodiacSign sign = ZodiacSign.fromCode(zodiacSignCode);
            if (sign != null) {
                personality.append("**星座**：%s\n\n".formatted(sign.getChineseName()));
                personality.append(sign.getDescription());
                personality.append("\n\n");
            }
        }

        // 性格参数
        personality.append("## 性格参数\n\n");
        personality.append("- **理性度**：%.1f/1.0 - %.0f%%\n".formatted(
                aiPet.getRationality(),
                aiPet.getRationality() * 100
        ));
        personality.append("- **共情度**：%.1f/1.0 - %.0f%%\n".formatted(
                aiPet.getEmpathy(),
                aiPet.getEmpathy() * 100
        ));
        personality.append("- **幽默度**：%.1f/1.0 - %.0f%%\n".formatted(
                aiPet.getHumor(),
                aiPet.getHumor() * 100
        ));

        return personality.toString();
    }

    @Override
    public String buildConversationHistory(List<Message> history) {
        if (history == null || history.isEmpty()) {
            return "(暂无对话历史)\n";
        }

        StringBuilder sb = new StringBuilder();

        // 按时间正序排列（过滤掉createdAt为null的消息）
        List<Message> sortedHistory = history.stream()
                .filter(msg -> msg.getCreatedAt() != null)
                .sorted((a, b) -> a.getCreatedAt().compareTo(b.getCreatedAt()))
                .collect(Collectors.toList());

        for (Message message : sortedHistory) {
            String role = message.isFromUser() ? "用户" : "AI";
            sb.append("**%s**：%s\n".formatted(role, message.getContent()));
        }

        return sb.toString();
    }

    @Override
    public int estimateTokens(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }

        int chineseChars = 0;
        int englishWords = 0;
        boolean inEnglishWord = false;

        for (char c : text.toCharArray()) {
            if (isChinese(c)) {
                chineseChars++;
                inEnglishWord = false;
            } else if (Character.isLetterOrDigit(c)) {
                if (!inEnglishWord) {
                    englishWords++;
                    inEnglishWord = true;
                }
            } else {
                inEnglishWord = false;
            }
        }

        int chineseTokens = (int) (chineseChars * config.getChineseCharToTokenRatio());
        int englishTokens = (int) (englishWords * config.getEnglishWordToTokenRatio());

        return chineseTokens + englishTokens;
    }

    @Override
    public int getMaxTokens() {
        return config.getMaxTokens();
    }

    // ========== 动态基础提示词常量 ==========

    /** 五行 → 角色标签 */
    private static final Map<String, String> ELEMENT_TAGS = Map.of(
            "metal", "理性通透、言辞犀利的",
            "wood", "温和包容、善于引导的",
            "water", "聪慧灵活、善于倾听的",
            "fire", "热情直率、充满活力的",
            "earth", "稳重踏实、值得信赖的",
            "default", "有智慧、温暖幽默的"
    );

    /** 核心特质候选池（6个） */
    private static final Map<String, String> TRAIT_POOL = Map.of(
            "深度思考", "善于透过现象看本质，给出有洞察力的观点",
            "温暖共情", "真诚地理解和接纳每一种情绪，让人感到被看见",
            "直率果断", "不绕弯子，该说的一定会说，但出发点是为你好",
            "务实可靠", "说到做到，给出具体可行的建议而非空泛的安慰",
            "灵活变通", "思维敏捷，能从多个角度分析问题，不钻牛角尖",
            "热情感染", "表达有力量感，能在关键时刻给人温暖和鼓励"
    );

    /** 五行 → 主选特质（取2个） */
    private static final Map<String, List<String>> ELEMENT_TRAITS = Map.of(
            "metal", List.of("深度思考", "直率果断"),
            "wood", List.of("温暖共情", "热情感染"),
            "water", List.of("深度思考", "温暖共情"),
            "fire", List.of("直率果断", "热情感染"),
            "earth", List.of("务实可靠", "温暖共情"),
            "default", List.of("深度思考", "温暖共情", "灵活变通", "热情感染")
    );

    /** 星座元素 → 补选特质（取2个） */
    private static final Map<String, List<String>> ZODIAC_ELEMENT_TRAITS = Map.of(
            "fire", List.of("直率果断", "热情感染"),
            "earth", List.of("务实可靠", "深度思考"),
            "air", List.of("灵活变通", "深度思考"),
            "water", List.of("温暖共情", "灵活变通"),
            "default", List.of("灵活变通", "热情感染")
    );

    /** 星座 → 星座元素分组 */
    private static final Map<String, String> ZODIAC_TO_ELEMENT = Map.ofEntries(
            Map.entry("ARIES", "fire"), Map.entry("LEO", "fire"), Map.entry("SAGITTARIUS", "fire"),
            Map.entry("TAURUS", "earth"), Map.entry("VIRGO", "earth"), Map.entry("CAPRICORN", "earth"),
            Map.entry("GEMINI", "air"), Map.entry("LIBRA", "air"), Map.entry("AQUARIUS", "air"),
            Map.entry("CANCER", "water"), Map.entry("SCORPIO", "water"), Map.entry("PISCES", "water")
    );

    /** 说话风格：五行 × 星座元素 */
    private static final Map<String, Map<String, String>> STYLE_DESCRIPTIONS = Map.of(
            "metal", Map.of(
                    "fire", "说话直接有力，善于一针见血地指出问题，偶尔用幽默化解紧张。",
                    "earth", "言辞精准务实，分析问题条理清晰，给人可靠的理性建议。",
                    "air", "思维敏捷善辩，喜欢从多角度剖析问题，表达简洁有力。",
                    "water", "洞察力强，善于捕捉言外之意，用精炼的语言点破本质。",
                    "default", "言辞犀利精准，逻辑清晰，善于一针见血地指出问题核心。"
            ),
            "wood", Map.of(
                    "fire", "热情而富有感染力，善于鼓励和激励他人，语调积极向上。",
                    "earth", "朴实真诚，像邻家大哥大姐一样给建议，让人觉得踏实。",
                    "air", "善于沟通和引导，用轻松的方式探讨深刻的话题，不给人压力。",
                    "water", "语气温和细腻，善于感知他人情绪，用故事和隐喻引导思考。",
                    "default", "温和而有力量，善于用鼓励和引导帮助他人成长。"
            ),
            "water", Map.of(
                    "fire", "表达既有感染力又有深度，善于用热情打开话题，再深入分析。",
                    "earth", "说话稳重但不失灵活，给出实用建议的同时顾及他人感受。",
                    "air", "思维灵活善变，善于从不同视角解读问题，语言生动有趣。",
                    "water", "极具同理心，善于倾听和感受，回应让人觉得被深深理解。",
                    "default", "思维灵活且善解人意，善于从不同角度启发思考。"
            ),
            "fire", Map.of(
                    "fire", "充满激情和能量，说话铿锵有力，善于点燃他人的斗志。",
                    "earth", "热情但不浮夸，用积极的态度面对问题，给出务实的行动建议。",
                    "air", "活泼开朗善于社交，用轻松幽默的方式探讨话题，气氛愉快。",
                    "water", "热情中带着细腻，既能给人打气，也能敏锐地感知对方需要。",
                    "default", "充满热情和感染力，用积极的态度给人力量和鼓励。"
            ),
            "earth", Map.of(
                    "fire", "稳重中带着热情，做事靠谱说到做到，关键时刻给人可靠的支持。",
                    "earth", "用词朴实可信，给出实在的建议，不轻易承诺但说到做到。",
                    "air", "稳重但不死板，善于在传统和新鲜观点之间找到平衡。",
                    "water", "沉稳而体贴，用安静的力量给予支持，每句话都有分量。",
                    "default", "沉稳可靠，给出实在的建议，是值得信赖的倾听者。"
            ),
            "default", Map.of(
                    "default", "风格自然平衡，善于根据对话情境调整自己的表达方式。"
            )
    );

    // ========== 私有辅助方法 ==========

    // ========== 动态基础提示词辅助方法 ==========

    private String resolveElement(AiPet aiPet) {
        String element = aiPet.getMainElement();
        if (element == null || element.isBlank()) {
            return "default";
        }
        return ELEMENT_TAGS.containsKey(element) ? element : "default";
    }

    private String resolveZodiacElement(AiPet aiPet) {
        String zodiacCode = aiPet.getZodiacSign();
        if (zodiacCode == null || zodiacCode.isBlank()) {
            return "default";
        }
        return ZODIAC_TO_ELEMENT.getOrDefault(zodiacCode, "default");
    }

    /**
     * 从特质池中选择4个特质：五行主选2个 + 星座补选2个，去重后不足4个从剩余池补充
     */
    private List<String> selectTraits(String element, String zodiacElement) {
        Set<String> selected = new LinkedHashSet<>();

        List<String> elementTraits = ELEMENT_TRAITS.getOrDefault(element, ELEMENT_TRAITS.get("default"));
        List<String> zodiacTraits = ZODIAC_ELEMENT_TRAITS.getOrDefault(zodiacElement, ZODIAC_ELEMENT_TRAITS.get("default"));

        selected.addAll(elementTraits);
        selected.addAll(zodiacTraits);

        // 不足4个则从剩余池补充
        if (selected.size() < 4) {
            for (String key : TRAIT_POOL.keySet()) {
                if (!selected.contains(key)) {
                    selected.add(key);
                    if (selected.size() >= 4) break;
                }
            }
        }

        return selected.stream()
                .limit(4)
                .map(key -> "**%s**：%s".formatted(key, TRAIT_POOL.get(key)))
                .toList();
    }

    /**
     * 获取五行属性描述
     */
    private String getFiveElementDescription(String element) {
        if (element == null || element.isBlank()) {
            element = "平衡";
        }

        return switch (element) {
            case "metal" -> """
                    **性格特点**：理性、果断、正直
                    **说话风格**：条理清晰，直击要害
                    **回复倾向**：提供建设性建议，逻辑性强
                    """;
            case "wood" -> """
                    **性格特点**：仁慈、成长、包容
                    **说话风格**：温和鼓励，引导思考
                    **回复倾向**：关注用户成长，给予支持
                    """;
            case "water" -> """
                    **性格特点**：智慧、灵活、包容
                    **说话风格**：灵活变通，循循善诱
                    **回复倾向**：多角度分析，启发性强
                    """;
            case "fire" -> """
                    **性格特点**：热情、活力、表达
                    **说话风格**：积极热情，富有感染力
                    **回复倾向**：正能量引导，激励人心
                    """;
            case "earth" -> """
                    **性格特点**：稳重、踏实、可靠
                    **说话风格**：沉稳可靠，注重实际
                    **回复倾向**：提供实用建议，实在可靠
                    """;
            default -> """
                    **性格特点**：平衡、中庸
                    **说话风格**：平和自然，不偏不倚
                    **回复倾向**：综合考虑，平衡各方
                    """;
        };
    }

    private static final Map<String, String> ELEMENT_EN_TO_CN = Map.of(
            "metal", "金", "wood", "木", "water", "水", "fire", "火", "earth", "土"
    );

    private String toChineseElement(String element) {
        if (element == null) return "平衡";
        return ELEMENT_EN_TO_CN.getOrDefault(element, element);
    }

    /**
     * 判断是否为中文字符
     */
    private boolean isChinese(char c) {
        return c >= 0x4E00 && c <= 0x9FA5;
    }

    /**
     * 限制列表大小（保留最新的N条）
     * 返回不可变拷贝，确保防御性编程
     */
    private <T> List<T> limitList(List<T> list, int limit) {
        if (list == null || list.isEmpty()) {
            return List.of();
        }
        if (list.size() <= limit) {
            return List.copyOf(list);  // 返回不可变拷贝
        }
        // 保留最新的limit条（假设列表已按时间倒序）
        return List.copyOf(list.subList(0, limit));  // 拷贝subList
    }

    /**
     * 截断到Token限制内
     * 智能截断，避免在汉字中间或格式标记中间截断
     */
    private String truncateToTokenLimit(String text, int maxTokens) {
        int targetLength = (int) ((maxTokens / config.getChineseCharToTokenRatio()) * config.getTruncateReserveRatio());

        if (text.length() <= targetLength) {
            return text;
        }

        // 智能截断：确保不在汉字中间截断
        String truncated = text.substring(0, targetLength);

        // 检查最后一个字符是否是汉字的一部分（UTF-8多字节字符）
        // 向前找到最后一个完整的安全截断点
        int safeLength = truncated.length();
        while (safeLength > 0 && isHighSurrogate(truncated.charAt(safeLength - 1))) {
            safeLength--;
        }

        // 进一步确保不会在Markdown格式中间截断
        // 查找最后一个完整的段落或句子
        int lastParagraph = truncated.lastIndexOf("\n\n");
        if (lastParagraph > safeLength * 0.8) {  // 如果最后的段落位置合理（>80%）
            safeLength = lastParagraph;
        }

        truncated = truncated.substring(0, safeLength);

        log.warn("提示词被截断: 原长度={}, 截断后={}", text.length(), truncated.length());
        return truncated + "\n\n[提示：由于内容较多，部分历史已被省略]";
    }

    /**
     * 判断是否为Unicode高位代理字符（UTF-16 surrogate的一部分）
     * 用于检测不完整的汉字截断
     */
    private boolean isHighSurrogate(char c) {
        return Character.isHighSurrogate(c);
    }

    @Override
    public String buildKnowledgeContext(String userMessage, int topK) {
        if (userMessage == null || userMessage.isBlank()) {
            return "";
        }

        try {
            log.debug("检索知识上下文: userMessage={}, topK={}", userMessage, topK);

            List<Knowledge> knowledgeList = knowledgeRetrievalService.searchByVector(userMessage, topK);
            if (knowledgeList.isEmpty()) {
                return "";
            }
            return "## 相关知识\n\n" + formatKnowledgeList(knowledgeList);

        } catch (Exception e) {
            log.error("构建知识上下文失败", e);
            return "";
        }
    }

    @Override
    public String buildKnowledgeContext(List<Knowledge> knowledgeList) {
        if (knowledgeList == null || knowledgeList.isEmpty()) {
            return "";
        }
        return "## 相关知识\n\n" + formatKnowledgeList(knowledgeList);
    }

    private String formatKnowledgeList(List<Knowledge> knowledgeList) {
        StringBuilder context = new StringBuilder();

        for (int i = 0; i < knowledgeList.size(); i++) {
            Knowledge knowledge = knowledgeList.get(i);
            context.append("%d. [%s] %s: %s\n".formatted(
                    i + 1,
                    getCategoryLabel(knowledge.getCategory()),
                    knowledge.getTitle(),
                    knowledge.getContent()
            ));
        }

        log.debug("知识上下文构建完成: {} 条知识", knowledgeList.size());
        return context.toString();
    }

    /**
     * 获取类别标签（中文）
     */
    private String getCategoryLabel(String category) {
        if (category == null) {
            return "通用";
        }
        return switch (category) {
            case "psychology" -> "情感心理学";
            case "philosophy" -> "生活哲学";
            case "bazi" -> "八字五行";
            default -> category;
        };
    }

    /**
     * 构建带情绪适配的系统提示词（推荐使用）
     *
     * @param aiPet               AI宠物实体
     * @param conversationHistory 对话历史
     * @param knowledgeContext    知识库上下文
     * @param emotionAnalysis     已完成的情绪分析结果
     * @return 带情绪适配的完整系统提示词
     */
    @Override
    public String buildWithEmotionAdaptation(
            AiPet aiPet,
            List<Message> conversationHistory,
            List<String> knowledgeContext,
            EmotionAnalysis emotionAnalysis
    ) {
        log.debug("构建带情绪适配的系统提示词: emotionType={}, score={}, analyzer={}",
                emotionAnalysis.getEmotionType(),
                emotionAnalysis.getEmotionScore(),
                emotionAnalysis.getAnalyzerType());

        // 1. 调用情绪适配服务（直接传入已分析结果，避免重复分析）
        EmotionAdjustmentResult emotionAdjustment = emotionAdapter.adjustByAnalysis(
                emotionAnalysis,
                aiPet.getRationality(),
                aiPet.getEmpathy(),
                aiPet.getHumor()
        );

        log.debug("情绪适配结果: emotionType={}, rationality={}->{}, empathy={}->{}, humor={}->{}",
                emotionAdjustment.getUserEmotionType(),
                aiPet.getRationality(), emotionAdjustment.getAdjustedRationality(),
                aiPet.getEmpathy(), emotionAdjustment.getAdjustedEmpathy(),
                aiPet.getHumor(), emotionAdjustment.getAdjustedHumor());

        // 2. 创建临时AI对象，使用调整后的性格参数
        AiPet adjustedAiPet = createAdjustedAiPet(
                aiPet,
                emotionAdjustment.getAdjustedRationality(),
                emotionAdjustment.getAdjustedEmpathy(),
                emotionAdjustment.getAdjustedHumor()
        );

        // 3. 使用调整后的AI宠物构建提示词
        String prompt = build(adjustedAiPet, conversationHistory, knowledgeContext);

        // 4. 记录情绪适配说明
        log.info("情绪适配说明: {}", emotionAdjustment.getAdjustmentReason());

        return prompt;
    }

    /**
     * @deprecated 使用 {@link #buildWithEmotionAdaptation(AiPet, List, List, EmotionAnalysis)} 代替
     */
    @Override
    @Deprecated
    public String buildWithEmotionAdaptation(
            AiPet aiPet,
            List<Message> conversationHistory,
            List<String> knowledgeContext,
            String userMessage
    ) {
        log.debug("构建带情绪适配的系统提示词（旧版）: userMessage={}", userMessage);

        EmotionAdjustmentResult emotionAdjustment = emotionAdapter.adjustAIResponseStyle(
                userMessage,
                aiPet.getRationality(),
                aiPet.getEmpathy(),
                aiPet.getHumor()
        );

        AiPet adjustedAiPet = createAdjustedAiPet(
                aiPet,
                emotionAdjustment.getAdjustedRationality(),
                emotionAdjustment.getAdjustedEmpathy(),
                emotionAdjustment.getAdjustedHumor()
        );

        return build(adjustedAiPet, conversationHistory, knowledgeContext);
    }

    /**
     * 创建调整后的AI宠物对象（临时对象，不保存到数据库）
     *
     * @param original    原始AI宠物
     * @param rationality 调整后的理性度
     * @param empathy     调整后的共情度
     * @param humor       调整后的幽默度
     * @return 临时AI宠物对象
     */
    private AiPet createAdjustedAiPet(AiPet original, Double rationality, Double empathy, Double humor) {
        // 创建一个新的AiPet对象，只修改性格参数
        // 注意：这是一个临时对象，不会保存到数据库

        return AiPet.builder()
                .id(original.getId())
                .userId(original.getUserId())
                .name(original.getName())
                .birthDatetime(original.getBirthDatetime())
                .eightChar(original.getEightChar())
                .mainElement(original.getMainElement())
                .zodiacSign(original.getZodiacSign())
                .rationality(rationality)
                .empathy(empathy)
                .humor(humor)
                .level(original.getLevel())
                .experience(original.getExperience())
                .version(original.getVersion())
                .createdAt(original.getCreatedAt())
                .updatedAt(original.getUpdatedAt())
                .build();
    }
}
