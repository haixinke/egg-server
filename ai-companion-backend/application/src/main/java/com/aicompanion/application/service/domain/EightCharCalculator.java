package com.aicompanion.application.service.domain;

import com.aicompanion.domain.enums.ZodiacSign;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.chrono.ChronoLocalDate;
import java.time.chrono.ChronoLocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 八字计算服务
 *
 * 功能：根据出生时间计算八字（四柱：年柱、月柱、日柱、时柱）
 *
 * @author AI Companion Team
 */
@Slf4j
@Service
public class EightCharCalculator {

    /**
     * 天干（10个）
     */
    private static final String[] HEAVENLY_STEMS = {
        "甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸"
    };

    /**
     * 地支（12个）
     */
    private static final String[] EARTHLY_BRANCHES = {
        "子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥"
    };

    /**
     * 生肖与地支对应关系
     */
    private static final Map<Integer, String> ZODIAC_TO_BRANCH = new HashMap<>();

    static {
        ZODIAC_TO_BRANCH.put(0, "猴"); // 申
        ZODIAC_TO_BRANCH.put(1, "鸡"); // 酉
        ZODIAC_TO_BRANCH.put(2, "狗"); // 戌
        ZODIAC_TO_BRANCH.put(3, "猪"); // 亥
        ZODIAC_TO_BRANCH.put(4, "鼠"); // 子
        ZODIAC_TO_BRANCH.put(5, "牛"); // 丑
        ZODIAC_TO_BRANCH.put(6, "虎"); // 寅
        ZODIAC_TO_BRANCH.put(7, "兔"); // 卯
        ZODIAC_TO_BRANCH.put(8, "龙"); // 辰
        ZODIAC_TO_BRANCH.put(9, "蛇"); // 巳
        ZODIAC_TO_BRANCH.put(10, "马"); // 午
        ZODIAC_TO_BRANCH.put(11, "羊"); // 未
    }

    /**
     * 五行属性
     */
    private static final Map<String, String> STEM_ELEMENT = new HashMap<>();
    private static final Map<String, String> BRANCH_ELEMENT = new HashMap<>();

    static {
        // 天干五行（英文标识）
        STEM_ELEMENT.put("甲", "wood");
        STEM_ELEMENT.put("乙", "wood");
        STEM_ELEMENT.put("丙", "fire");
        STEM_ELEMENT.put("丁", "fire");
        STEM_ELEMENT.put("戊", "earth");
        STEM_ELEMENT.put("己", "earth");
        STEM_ELEMENT.put("庚", "metal");
        STEM_ELEMENT.put("辛", "metal");
        STEM_ELEMENT.put("壬", "water");
        STEM_ELEMENT.put("癸", "water");

        // 地支五行（英文标识）
        BRANCH_ELEMENT.put("子", "water");
        BRANCH_ELEMENT.put("丑", "earth");
        BRANCH_ELEMENT.put("寅", "wood");
        BRANCH_ELEMENT.put("卯", "wood");
        BRANCH_ELEMENT.put("辰", "earth");
        BRANCH_ELEMENT.put("巳", "fire");
        BRANCH_ELEMENT.put("午", "fire");
        BRANCH_ELEMENT.put("未", "earth");
        BRANCH_ELEMENT.put("申", "metal");
        BRANCH_ELEMENT.put("酉", "metal");
        BRANCH_ELEMENT.put("戌", "earth");
        BRANCH_ELEMENT.put("亥", "water");
    }

    /**
     * 根据出生时间计算西方星座
     *
     * @param birthDatetime 出生时间
     * @return 星座英文标识（如 ARIES, TAURUS 等），计算失败返回null
     */
    public String calculateZodiacSign(LocalDateTime birthDatetime) {
        try {
            ZodiacSign sign = ZodiacSign.fromLocalDateTime(birthDatetime);
            return sign != null ? sign.getCode() : null;
        } catch (Exception e) {
            log.error("星座计算失败: {}", birthDatetime, e);
            return null;
        }
    }

    /**
     * 计算八字
     *
     * @param birthDatetime 出生时间
     * @return 八字结果（年柱、月柱、日柱、时柱）
     */
    public EightCharResult calculate(LocalDateTime birthDatetime) {
        try {
            String yearPillar = calculateYearPillar(birthDatetime.getYear());
            String monthPillar = calculateMonthPillar(birthDatetime);
            String dayPillar = calculateDayPillar(birthDatetime);
            String hourPillar = calculateHourPillar(birthDatetime.getHour(), dayPillar.split(" ")[0]);

            String eightChar = String.join(" ", yearPillar, monthPillar, dayPillar, hourPillar);

            log.info("八字计算成功: {} -> {}", birthDatetime, eightChar);

            return EightCharResult.builder()
                    .yearPillar(yearPillar)
                    .monthPillar(monthPillar)
                    .dayPillar(dayPillar)
                    .hourPillar(hourPillar)
                    .eightChar(eightChar)
                    .mainElement(calculateMainElement(yearPillar, monthPillar, dayPillar, hourPillar))
                    .build();

        } catch (Exception e) {
            log.error("八字计算失败: {}", birthDatetime, e);
            // 返回默认值
            return EightCharResult.builder()
                    .yearPillar("甲子")
                    .monthPillar("丙寅")
                    .dayPillar("戊午")
                    .hourPillar("庚申")
                    .eightChar("甲子 丙寅 戊午 庚申")
                    .mainElement("wood")
                    .build();
        }
    }

    /**
     * 计算年柱
     *
     * @param year 年份（公历）
     * @return 年柱（天干地支）
     */
    private String calculateYearPillar(int year) {
        // 天干：(年份 - 3) % 10
        int stemIndex = (year - 3) % 10;
        if (stemIndex <= 0) {
            stemIndex += 10;
        }
        String stem = HEAVENLY_STEMS[stemIndex - 1];

        // 地支：(年份 - 3) % 12
        int branchIndex = (year - 3) % 12;
        if (branchIndex <= 0) {
            branchIndex += 12;
        }
        String branch = EARTHLY_BRANCHES[branchIndex - 1];

        return stem + branch;
    }

    /**
     * 计算月柱
     *
     * @param birthDateTime 出生时间
     * @return 月柱（天干地支）
     */
    private String calculateMonthPillar(LocalDateTime birthDateTime) {
        // 农历月份需要考虑节气，这里简化处理
        // 实际应该使用专业的农历库
        int month = birthDateTime.getMonthValue();
        int year = birthDateTime.getYear();

        // 地支：寅(1/2月)开始
        int branchIndex = (month + 1) % 12;
        String branch = EARTHLY_BRANCHES[branchIndex];

        // 天干：根据年干推算（甲己之年丙作首）
        String yearStem = calculateYearPillar(year).substring(0, 1);
        int stemOffset = switch (yearStem) {
            case "甲", "己" -> 2;  // 丙
            case "乙", "庚" -> 4;  // 戊
            case "丙", "辛" -> 6;  // 庚
            case "丁", "壬" -> 8;  // 壬
            case "戊", "癸" -> 0;  // 甲
            default -> 2;
        };

        int stemIndex = (stemOffset + month - 1) % 10;
        String stem = HEAVENLY_STEMS[stemIndex];

        return stem + branch;
    }

    /**
     * 计算日柱
     *
     * @param birthDateTime 出生时间
     * @return 日柱（天干地支）
     */
    private String calculateDayPillar(LocalDateTime birthDateTime) {
        // 使用简化的公式计算日柱
        // 实际应该使用更精确的算法或专业库
        long days = birthDateTime.toLocalDate().toEpochDay();

        // 基准日期：1900年1月1日是甲戌日
        long baseDays = 693962; // 1900-01-01 to epoch day
        long offset = days - baseDays;

        int stemIndex = (int) ((offset + 6) % 10); // 甲=0
        int branchIndex = (int) ((offset + 10) % 12); // 戌=10

        String stem = HEAVENLY_STEMS[Math.floorMod(stemIndex, 10)];
        String branch = EARTHLY_BRANCHES[Math.floorMod(branchIndex, 12)];

        return stem + branch;
    }

    /**
     * 计算时柱
     *
     * @param hour 小时（0-23）
     * @param dayStem 日天干
     * @return 时柱（天干地支）
     */
    private String calculateHourPillar(int hour, String dayStem) {
        // 地支：子时(23-1点)开始
        int branchIndex = (hour + 1) / 2;
        if (branchIndex >= 12) {
            branchIndex = 0;
        }
        String branch = EARTHLY_BRANCHES[branchIndex];

        // 天干：根据日干推算（甲己还生甲）
        int stemOffset = switch (dayStem) {
            case "甲", "己" -> 0;  // 甲
            case "乙", "庚" -> 2;  // 丙
            case "丙", "辛" -> 4;  // 戊
            case "丁", "壬" -> 6;  // 庚
            case "戊", "癸" -> 8;  // 壬
            default -> 0;
        };

        int stemIndex = (stemOffset + branchIndex) % 10;
        String stem = HEAVENLY_STEMS[stemIndex];

        return stem + branch;
    }

    /**
     * 计算主五行
     *
     * @param pillars 四柱
     * @return 主五行属性
     */
    private String calculateMainElement(String... pillars) {
        Map<String, Integer> elementCount = new HashMap<>();

        for (String pillar : pillars) {
            String stem = pillar.substring(0, 1);
            String branch = pillar.substring(1);

            String stemElement = STEM_ELEMENT.get(stem);
            String branchElement = BRANCH_ELEMENT.get(branch);

            elementCount.put(stemElement, elementCount.getOrDefault(stemElement, 0) + 2);
            elementCount.put(branchElement, elementCount.getOrDefault(branchElement, 0) + 1);
        }

        // 找出数量最多的五行
        return elementCount.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("wood"); // 默认木
    }

    /**
     * 八字计算结果
     */
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class EightCharResult {
        /**
         * 年柱
         */
        private String yearPillar;

        /**
         * 月柱
         */
        private String monthPillar;

        /**
         * 日柱
         */
        private String dayPillar;

        /**
         * 时柱
         */
        private String hourPillar;

        /**
         * 完整八字
         */
        private String eightChar;

        /**
         * 主五行
         */
        private String mainElement;
    }
}
