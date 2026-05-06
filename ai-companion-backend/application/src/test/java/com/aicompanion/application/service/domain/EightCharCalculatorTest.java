package com.aicompanion.application.service.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 八字计算服务测试
 *
 * @author AI Companion Team
 */
@DisplayName("八字计算服务测试")
class EightCharCalculatorTest {

    private final EightCharCalculator eightCharCalculator = new EightCharCalculator();

    @Test
    @DisplayName("根据出生日期计算星座 - 白羊座")
    void calculateZodiacSign_aries_shouldReturnAries() {
        LocalDateTime birth = LocalDateTime.of(2000, 4, 1, 12, 0);
        assertThat(eightCharCalculator.calculateZodiacSign(birth)).isEqualTo("ARIES");
    }

    @Test
    @DisplayName("根据出生日期计算星座 - 摩羯座跨年")
    void calculateZodiacSign_capricorn_crossYear_shouldReturnCapricorn() {
        LocalDateTime dec = LocalDateTime.of(2000, 12, 25, 12, 0);
        assertThat(eightCharCalculator.calculateZodiacSign(dec)).isEqualTo("CAPRICORN");

        LocalDateTime jan = LocalDateTime.of(2001, 1, 5, 12, 0);
        assertThat(eightCharCalculator.calculateZodiacSign(jan)).isEqualTo("CAPRICORN");
    }

    @ParameterizedTest
    @CsvSource({
            "3, 21, ARIES",        "4, 19, ARIES",
            "4, 20, TAURUS",       "5, 20, TAURUS",
            "5, 21, GEMINI",       "6, 21, GEMINI",
            "6, 22, CANCER",       "7, 22, CANCER",
            "7, 23, LEO",          "8, 22, LEO",
            "8, 23, VIRGO",        "9, 22, VIRGO",
            "9, 23, LIBRA",        "10, 23, LIBRA",
            "10, 24, SCORPIO",     "11, 22, SCORPIO",
            "11, 23, SAGITTARIUS", "12, 21, SAGITTARIUS",
            "12, 22, CAPRICORN",   "1, 19, CAPRICORN",
            "1, 20, AQUARIUS",     "2, 18, AQUARIUS",
            "2, 19, PISCES",       "3, 20, PISCES"
    })
    @DisplayName("12个星座的边界日期计算应正确")
    void calculateZodiacSign_boundaryDates_shouldReturnCorrect(int month, int day, String expected) {
        LocalDateTime birth = LocalDateTime.of(2000, month, day, 12, 0);
        assertThat(eightCharCalculator.calculateZodiacSign(birth)).isEqualTo(expected);
    }

    @Test
    @DisplayName("计算2024年1月1日午时的八字")
    void calculate_2024_01_01_12_00_shouldReturnCorrectEightChar() {
        // Given
        LocalDateTime birthTime = LocalDateTime.of(2024, 1, 1, 12, 0);

        // When
        EightCharCalculator.EightCharResult result = eightCharCalculator.calculate(birthTime);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getEightChar()).isNotNull();
        assertThat(result.getYearPillar()).isNotNull();
        assertThat(result.getMonthPillar()).isNotNull();
        assertThat(result.getDayPillar()).isNotNull();
        assertThat(result.getHourPillar()).isNotNull();
        assertThat(result.getMainElement()).isNotNull();

        // 验证格式：每柱应该是2个字符
        assertThat(result.getYearPillar()).hasSize(2);
        assertThat(result.getMonthPillar()).hasSize(2);
        assertThat(result.getDayPillar()).hasSize(2);
        assertThat(result.getHourPillar()).hasSize(2);

        // 验证完整八字：4个柱，3个空格分隔
        assertThat(result.getEightChar()).matches("^[\\u4e00-\\u9fa5]{2}\\s[\\u4e00-\\u9fa5]{2}\\s[\\u4e00-\\u9fa5]{2}\\s[\\u4e00-\\u9fa5]{2}$");
    }

    @Test
    @DisplayName("八字计算应返回有效的五行属性")
    void calculate_shouldReturnValidElement() {
        // Given
        LocalDateTime birthTime = LocalDateTime.of(1990, 5, 15, 14, 30);

        // When
        EightCharCalculator.EightCharResult result = eightCharCalculator.calculate(birthTime);

        // Then
        assertThat(result.getMainElement()).isIn("金", "木", "水", "火", "土");
    }

    @ParameterizedTest
    @CsvSource({
        "2024, 1, 1, 12, 0",   // 2024年春节
        "1990, 5, 15, 14, 30", // 示例日期
        "2000, 1, 1, 0, 0",    // 千年之交
        "1988, 8, 8, 8, 8"     // 示例日期2
    })
    @DisplayName("多个日期的八字计算应该成功")
    void calculate_variousDates_shouldSucceed(int year, int month, int day, int hour, int minute) {
        // Given
        LocalDateTime birthTime = LocalDateTime.of(year, month, day, hour, minute);

        // When
        EightCharCalculator.EightCharResult result = eightCharCalculator.calculate(birthTime);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getEightChar()).isNotNull();
        assertThat(result.getMainElement()).isIn("金", "木", "水", "火", "土");
    }

    @Test
    @DisplayName("八字计算应包含四柱")
    void calculate_shouldIncludeFourPillars() {
        // Given
        LocalDateTime birthTime = LocalDateTime.of(1995, 3, 21, 10, 30);

        // When
        EightCharCalculator.EightCharResult result = eightCharCalculator.calculate(birthTime);

        // Then
        assertThat(result.getYearPillar()).isNotNull();
        assertThat(result.getMonthPillar()).isNotNull();
        assertThat(result.getDayPillar()).isNotNull();
        assertThat(result.getHourPillar()).isNotNull();

        // 验证四柱都不同（虽然理论上可能相同，但概率极低）
        // 这里我们只验证它们都存在
        assertThat(result.getEightChar().split("\\s+")).hasSize(4);
    }

    @Test
    @DisplayName("同一时间多次计算应返回相同结果")
    void calculate_sameTimeMultipleTimes_shouldReturnSameResult() {
        // Given
        LocalDateTime birthTime = LocalDateTime.of(2000, 6, 15, 15, 30);

        // When
        EightCharCalculator.EightCharResult result1 = eightCharCalculator.calculate(birthTime);
        EightCharCalculator.EightCharResult result2 = eightCharCalculator.calculate(birthTime);

        // Then
        assertThat(result1.getEightChar()).isEqualTo(result2.getEightChar());
        assertThat(result1.getMainElement()).isEqualTo(result2.getMainElement());
    }

    @Test
    @DisplayName("八字计算失败时应返回默认值")
    void calculate_whenException_shouldReturnDefaultValue() {
        // Given - 使用极端值可能导致计算失败
        LocalDateTime birthTime = LocalDateTime.of(1800, 1, 1, 0, 0); // 太早的日期

        // When
        EightCharCalculator.EightCharResult result = eightCharCalculator.calculate(birthTime);

        // Then - 应该返回默认值而不是null
        assertThat(result).isNotNull();
        assertThat(result.getEightChar()).isNotNull();
        assertThat(result.getMainElement()).isNotNull();
    }

    @Test
    @DisplayName("验证Builder模式正常工作")
    void calculate_resultBuilder_shouldWork() {
        // Given
        LocalDateTime birthTime = LocalDateTime.of(1992, 12, 25, 18, 45);

        // When
        EightCharCalculator.EightCharResult result = eightCharCalculator.calculate(birthTime);

        // Then - 验证所有字段都能通过Builder创建
        assertThat(result).isNotNull();
        assertThat(EightCharCalculator.EightCharResult.builder()
                .yearPillar("test")
                .monthPillar("test")
                .dayPillar("test")
                .hourPillar("test")
                .eightChar("test test test test")
                .mainElement("木")
                .build()).isNotNull();
    }
}
