package com.aicompanion.domain.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 星座枚举测试
 *
 * @author AI Companion Team
 */
@DisplayName("星座枚举测试")
class ZodiacSignTest {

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
    void fromDate_boundaryDates_shouldReturnCorrect(int month, int day, String expectedCode) {
        ZodiacSign result = ZodiacSign.fromDate(month, day);
        assertThat(result).isNotNull();
        assertThat(result.getCode()).isEqualTo(expectedCode);
    }

    @Test
    @DisplayName("摩羯座跨年：12月25日应返回摩羯座")
    void fromDate_dec25_shouldReturnCapricorn() {
        ZodiacSign result = ZodiacSign.fromDate(12, 25);
        assertThat(result).isEqualTo(ZodiacSign.CAPRICORN);
    }

    @Test
    @DisplayName("摩羯座跨年：1月5日应返回摩羯座")
    void fromDate_jan5_shouldReturnCapricorn() {
        ZodiacSign result = ZodiacSign.fromDate(1, 5);
        assertThat(result).isEqualTo(ZodiacSign.CAPRICORN);
    }

    @Test
    @DisplayName("白羊座起始：3月21日应返回白羊座")
    void fromDate_mar21_shouldReturnAries() {
        ZodiacSign result = ZodiacSign.fromDate(3, 21);
        assertThat(result).isEqualTo(ZodiacSign.ARIES);
    }

    @Test
    @DisplayName("双鱼座结束：3月20日应返回双鱼座")
    void fromDate_mar20_shouldReturnPisces() {
        ZodiacSign result = ZodiacSign.fromDate(3, 20);
        assertThat(result).isEqualTo(ZodiacSign.PISCES);
    }

    @Test
    @DisplayName("fromLocalDateTime应正确计算星座")
    void fromLocalDateTime_shouldReturnCorrectSign() {
        LocalDateTime birth = LocalDateTime.of(2000, 8, 15, 12, 0);
        ZodiacSign result = ZodiacSign.fromLocalDateTime(birth);
        assertThat(result).isEqualTo(ZodiacSign.LEO);
    }

    @Test
    @DisplayName("fromLocalDateTime传入null应返回null")
    void fromLocalDateTime_null_shouldReturnNull() {
        ZodiacSign result = ZodiacSign.fromLocalDateTime(null);
        assertThat(result).isNull();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"INVALID", "aries", "ARIE"})
    @DisplayName("fromCode传入无效值应返回null")
    void fromCode_invalid_shouldReturnNull(String code) {
        ZodiacSign result = ZodiacSign.fromCode(code);
        assertThat(result).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ARIES", "TAURUS", "GEMINI", "CANCER", "LEO", "VIRGO",
            "LIBRA", "SCORPIO", "SAGITTARIUS", "CAPRICORN", "AQUARIUS", "PISCES"})
    @DisplayName("fromCode传入有效值应返回对应枚举")
    void fromCode_valid_shouldReturnEnum(String code) {
        ZodiacSign result = ZodiacSign.fromCode(code);
        assertThat(result).isNotNull();
        assertThat(result.getCode()).isEqualTo(code);
        assertThat(result.getChineseName()).isNotNull();
        assertThat(result.getDescription()).isNotNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ARIES", "TAURUS", "GEMINI", "CANCER", "LEO", "VIRGO",
            "LIBRA", "SCORPIO", "SAGITTARIUS", "CAPRICORN", "AQUARIUS", "PISCES"})
    @DisplayName("isValid应对有效值返回true")
    void isValid_valid_shouldReturnTrue(String code) {
        assertThat(ZodiacSign.isValid(code)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"INVALID", "xyz"})
    @DisplayName("isValid应对无效值返回false")
    void isValid_invalid_shouldReturnFalse(String code) {
        assertThat(ZodiacSign.isValid(code)).isFalse();
    }

    @Test
    @DisplayName("所有星座都应有中文名和描述")
    void allSigns_shouldHaveChineseNameAndDescription() {
        for (ZodiacSign sign : ZodiacSign.values()) {
            assertThat(sign.getCode()).isNotBlank();
            assertThat(sign.getChineseName()).isNotBlank();
            assertThat(sign.getDescription()).isNotBlank();
        }
    }
}
