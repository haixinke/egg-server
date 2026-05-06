package com.aicompanion.application.service.prompt;

import com.aicompanion.domain.entity.AiPet;
import com.aicompanion.domain.entity.Message;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 系统提示词构建器使用示例
 *
 * 演示如何使用SystemPromptBuilder构建完整的LLM提示词
 *
 * @author AI Companion Team
 */
@Slf4j
public class SystemPromptBuilderUsageExample {

    public static void main(String[] args) {
        // 注意：这是一个示例类，实际使用时应该通过依赖注入获取实例
        // 这里传null仅用于演示，实际运行会抛出NullPointerException
        SystemPromptBuilder promptBuilder = new SystemPromptBuilderImpl(null, null, new ObjectMapper(), null);

        // 示例1：基础提示词构建
        example1_BasePrompt(promptBuilder);

        // 示例2：包含对话历史的提示词
        example2_WithHistory(promptBuilder);

        // 示例3：完整提示词（历史+知识）
        example3_CompletePrompt(promptBuilder);

        // 示例4：Token估算
        example4_TokenEstimation(promptBuilder);
    }

    /**
     * 示例1：构建基础提示词
     */
    private static void example1_BasePrompt(SystemPromptBuilder promptBuilder) {
        log.info("=== 示例1：基础提示词 ===");

        AiPet aiPet = AiPet.builder()
                .name("小智")
                .mainElement("水")
                .level(5)
                .rationality(0.7).empathy(0.8).humor(0.6)
                .build();

        String prompt = promptBuilder.build(aiPet, List.of(), List.of());

        log.info("提示词长度: {} 字符", prompt.length());
        log.info("估算Token数: {}", promptBuilder.estimateTokens(prompt));
        log.info("提示词预览（前200字符）:\n{}...", prompt.substring(0, Math.min(200, prompt.length())));
    }

    /**
     * 示例2：包含对话历史的提示词
     */
    private static void example2_WithHistory(SystemPromptBuilder promptBuilder) {
        log.info("\n=== 示例2：包含对话历史 ===");

        AiPet aiPet = AiPet.builder()
                .name("阿火")
                .mainElement("火")
                .level(3)
                .build();

        List<Message> history = List.of(
                Message.builder()
                        .role(Message.ROLE_USER)
                        .content("今天工作有点累")
                        .createdAt(LocalDateTime.now().minusMinutes(10))
                        .build(),
                Message.builder()
                        .role(Message.ROLE_AI)
                        .content("辛苦了！要不要听听音乐放松一下？")
                        .createdAt(LocalDateTime.now().minusMinutes(9))
                        .build(),
                Message.builder()
                        .role(Message.ROLE_USER)
                        .content("好主意，有什么推荐的吗？")
                        .createdAt(LocalDateTime.now().minusMinutes(5))
                        .build()
        );

        String prompt = promptBuilder.build(aiPet, history, List.of());

        log.info("提示词长度: {} 字符", prompt.length());
        log.info("历史消息数: {}", history.size());
        log.info("提示词预览（前300字符）:\n{}...", prompt.substring(0, Math.min(300, prompt.length())));
    }

    /**
     * 示例3：完整提示词（包含历史和知识）
     */
    private static void example3_CompletePrompt(SystemPromptBuilder promptBuilder) {
        log.info("\n=== 示例3：完整提示词 ===");

        AiPet aiPet = AiPet.builder()
                .name("阿土")
                .mainElement("土")
                .level(8)
                .experience(750)
                .eightChar("甲子乙丑丙寅丁卯")
                .rationality(0.6).empathy(0.9).humor(0.4)
                .build();

        List<Message> history = List.of(
                Message.builder()
                        .role(Message.ROLE_USER)
                        .content("我最近在学心理学，感觉很有意思")
                        .createdAt(LocalDateTime.now().minusMinutes(15))
                        .build(),
                Message.builder()
                        .role(Message.ROLE_AI)
                        .content("心理学确实是个很深的学问，你对哪个方向最感兴趣？")
                        .createdAt(LocalDateTime.now().minusMinutes(14))
                        .build()
        );

        List<String> knowledge = List.of(
                "用户喜欢户外运动，特别是徒步",
                "用户最近在学习心理学",
                "用户性格比较内向，需要鼓励"
        );

        String prompt = promptBuilder.build(aiPet, history, knowledge);

        log.info("提示词长度: {} 字符", prompt.length());
        log.info("估算Token数: {}", promptBuilder.estimateTokens(prompt));
        log.info("知识库条目数: {}", knowledge.size());
        log.info("\n完整提示词:\n{}", prompt);
    }

    /**
     * 示例4：Token估算
     */
    private static void example4_TokenEstimation(SystemPromptBuilder promptBuilder) {
        log.info("\n=== 示例4：Token估算 ===");

        // 纯中文
        String chinese = "这是一段包含中文字符的文本，用于测试Token估算的准确性。";
        int chineseTokens = promptBuilder.estimateTokens(chinese);
        log.info("中文文本: '{}' ({} 字符)", chinese, chinese.length());
        log.info("估算Token数: {}", chineseTokens);

        // 纯英文
        String english = "This is a sample English text for testing token estimation accuracy.";
        int englishTokens = promptBuilder.estimateTokens(english);
        log.info("英文文本: '{}' ({} 字符)", english, english.length());
        log.info("估算Token数: {}", englishTokens);

        // 混合文本
        String mixed = "这是中英混合的文本，with mixed Chinese and English characters.";
        int mixedTokens = promptBuilder.estimateTokens(mixed);
        log.info("混合文本: '{}' ({} 字符)", mixed, mixed.length());
        log.info("估算Token数: {}", mixedTokens);

        // 最大Token限制
        log.info("最大Token限制: {}", promptBuilder.getMaxTokens());
    }
}
