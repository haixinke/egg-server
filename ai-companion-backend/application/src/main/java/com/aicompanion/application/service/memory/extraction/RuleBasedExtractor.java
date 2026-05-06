package com.aicompanion.application.service.memory.extraction;

import com.aicompanion.domain.entity.Memory;
import com.aicompanion.domain.entity.MemoryRelation;
import com.aicompanion.domain.enums.MemoryType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 基于规则的记忆提取器
 *
 * 使用正则表达式和关键词匹配从对话中提取结构化记忆
 * 适用于常见模式，速度快（<500ms）
 *
 * @author AI Companion Team
 */
@Slf4j
@Component
public class RuleBasedExtractor implements MemoryExtractor {

    // ========== 实体识别模式 ==========

    /**
     * 姓名模式（中文姓名）
     */
    private static final Pattern NAME_PATTERN = Pattern.compile(
            "([张王李赵刘陈杨黄周吴徐孙马朱胡郭何罗高林][\\u4e00-\\u9fa5]{1,2})"
    );

    /**
     * 年龄模式
     */
    private static final Pattern AGE_PATTERN = Pattern.compile(
            "(\\d+)\\s*(岁|周年)"
    );

    /**
     * 电话号码模式
     */
    private static final Pattern PHONE_PATTERN = Pattern.compile(
            "(1[3-9]\\d{9})"
    );

    /**
     * 日期模式（YYYY-MM-DD或YYYY年MM月DD日）
     */
    private static final Pattern DATE_PATTERN = Pattern.compile(
            "((?:20[2-9]\\d)-(?:0[1-9]|1[0-2])-(?:0[1-9]|[12]\\d|3[01])|(?:20[2-9]\\d)年(?:0[1-9]|1[0-2])月(?:0[1-9]|[12]\\d|3[01])日)"
    );

    /**
     * 地点模式（城市名）
     */
    private static final Pattern LOCATION_PATTERN = Pattern.compile(
            "(北京|上海|广州|深圳|杭州|成都|重庆|武汉|西安|南京|天津|苏州|长沙|郑州|东莞|青岛|沈阳|宁波|昆明|大连|厦门|合肥|哈尔滨|济南|佛山|长春|温州|石家庄|南宁|常州|泉州|南昌|贵阳|太原|福州|嘉兴|烟台|汕头、兰州)"
    );

    /**
     * 职业模式
     */
    private static final Pattern JOB_PATTERN = Pattern.compile(
            "(工程师|医生|老师|律师|会计|设计师|产品经理|程序员|销售|学生|公务员|警察|司机|厨师|护士|警察|军人|画家|音乐家|作家|记者|编辑|翻译)"
    );

    /**
     * 情感词模式
     */
    private static final List<String> EMOTION_KEYWORDS = List.of(
            "开心", "快乐", "幸福", "高兴", "兴奋", "满意",
            "难过", "伤心", "痛苦", "悲伤", "沮丧", "失落",
            "生气", "愤怒", "恼火", "烦躁",
            "焦虑", "担心", "紧张", "害怕", "恐惧",
            "失望", "绝望", "郁闷", "抑郁"
    );

    /**
     * 事件触发词
     */
    private static final List<String> EVENT_KEYWORDS = List.of(
            "昨天", "今天", "明天", "刚才", "刚刚", "最近",
            "去了", "来到", "参加", "完成", "开始", "结束",
            "面试", "考试", "会议", "约会", "聚会", "旅行",
            "生病", "住院", "搬家", "换工作", "升职", "加薪"
    );

    @Override
    public List<Memory> extractMemories(Long aiPetId, String userMessage, String aiResponse) throws MemoryExtractionException {
        List<Memory> memories = new ArrayList<>();

        if (userMessage == null || userMessage.isBlank()) {
            return memories;
        }

        try {
            // 合并用户消息和AI回复进行分析
            String content = userMessage + " " + (aiResponse != null ? aiResponse : "");

            // 提取事实记忆（实体信息）
            memories.addAll(extractFactMemories(aiPetId, content));

            // 提取情感记忆
            memories.addAll(extractEmotionMemories(aiPetId, content));

            // 提取事件记忆
            memories.addAll(extractEventMemories(aiPetId, content));

            log.debug("规则提取器提取了{}个记忆", memories.size());

            return memories;

        } catch (Exception e) {
            log.error("规则提取器提取记忆失败", e);
            throw MemoryExtractionException.extractionFailed("规则提取失败", e);
        }
    }

    @Override
    public List<MemoryRelation> extractRelations(List<Memory> memories, List<Memory> existingMemories) throws MemoryExtractionException {
        // 关联提取仅由LLM完成，规则提取器不提取关联
        return new ArrayList<>();
    }

    @Override
    public boolean isAvailable() {
        return true; // 规则提取器总是可用
    }

    /**
     * 提取事实记忆
     *
     * @param aiPetId AI宠物ID
     * @param content 对话内容
     * @return 事实记忆列表
     */
    private List<Memory> extractFactMemories(Long aiPetId, String content) {
        List<Memory> memories = new ArrayList<>();

        // 提取姓名
        Matcher nameMatcher = NAME_PATTERN.matcher(content);
        while (nameMatcher.find()) {
            String name = nameMatcher.group(1);
            memories.add(Memory.factMemory(aiPetId, "姓名", "用户名叫" + name)
                    .importance(0.5)
                    .build());
        }

        // 提取年龄
        Matcher ageMatcher = AGE_PATTERN.matcher(content);
        while (ageMatcher.find()) {
            String age = ageMatcher.group(1);
            memories.add(Memory.factMemory(aiPetId, "年龄", "用户" + age + "岁")
                    .importance(0.4)
                    .build());
        }

        // 提取电话
        Matcher phoneMatcher = PHONE_PATTERN.matcher(content);
        while (phoneMatcher.find()) {
            String phone = phoneMatcher.group(1);
            // 电话号码敏感信息，只记录长度不记录完整号码
            memories.add(Memory.factMemory(aiPetId, "电话", "用户提供了电话号码")
                    .importance(0.6)
                    .build());
        }

        // 提取职业
        Matcher jobMatcher = JOB_PATTERN.matcher(content);
        while (jobMatcher.find()) {
            String job = jobMatcher.group(1);
            memories.add(Memory.factMemory(aiPetId, "职业", "用户的职业是" + job)
                    .importance(0.6)
                    .build());
        }

        // 提取地点
        Matcher locationMatcher = LOCATION_PATTERN.matcher(content);
        while (locationMatcher.find()) {
            String location = locationMatcher.group(1);
            memories.add(Memory.factMemory(aiPetId, "地点", "用户提到" + location)
                    .importance(0.3)
                    .build());
        }

        return memories;
    }

    /**
     * 提取情感记忆
     *
     * @param aiPetId AI宠物ID
     * @param content 对话内容
     * @return 情感记忆列表
     */
    private List<Memory> extractEmotionMemories(Long aiPetId, String content) {
        List<Memory> memories = new ArrayList<>();

        for (String emotion : EMOTION_KEYWORDS) {
            if (content.contains(emotion)) {
                // 判断情感类型
                String sentiment = getEmotionSentiment(emotion);

                memories.add(Memory.emotionMemory(aiPetId, emotion,
                                String.format("用户表达了%s情绪：%s", sentiment, emotion))
                        .importance(0.7)
                        .build());
            }
        }

        return memories;
    }

    /**
     * 提取事件记忆
     *
     * @param aiPetId AI宠物ID
     * @param content 对话内容
     * @return 事件记忆列表
     */
    private List<Memory> extractEventMemories(Long aiPetId, String content) {
        List<Memory> memories = new ArrayList<>();

        for (String keyword : EVENT_KEYWORDS) {
            if (content.contains(keyword)) {
                memories.add(Memory.eventMemory(aiPetId, keyword,
                                String.format("用户提到了事件：%s", keyword))
                        .importance(0.7)
                        .build());
            }
        }

        // 提取具体日期
        Matcher dateMatcher = DATE_PATTERN.matcher(content);
        while (dateMatcher.find()) {
            String date = dateMatcher.group(1);
            memories.add(Memory.eventMemory(aiPetId, "日期事件",
                            String.format("用户提到了日期：%s", date))
                    .importance(0.5)
                    .build());
        }

        return memories;
    }

    /**
     * 判断情感极性
     *
     * @param emotion 情感词
     * @return 积极或消极
     */
    private String getEmotionSentiment(String emotion) {
        List<String> positive = List.of("开心", "快乐", "幸福", "高兴", "兴奋", "满意");
        List<String> negative = List.of("难过", "伤心", "痛苦", "悲伤", "沮丧", "失落",
                "生气", "愤怒", "恼火", "烦躁", "焦虑", "担心", "紧张", "害怕",
                "恐惧", "失望", "绝望", "郁闷", "抑郁");

        if (positive.contains(emotion)) {
            return "积极";
        } else if (negative.contains(emotion)) {
            return "消极";
        } else {
            return "中性";
        }
    }
}
