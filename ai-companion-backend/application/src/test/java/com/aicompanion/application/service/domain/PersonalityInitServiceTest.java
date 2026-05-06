package com.aicompanion.application.service.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 性格初始化服务测试
 *
 * @author AI Companion Team
 */
@DisplayName("性格初始化服务测试")
class PersonalityInitServiceTest {

    private final PersonalityInitService personalityInitService = new PersonalityInitService();

    @Test
    @DisplayName("金五行性格初始化应返回高理性值")
    void initPersonality_metal_shouldReturnHighRationality() {
        // Given
        EightCharCalculator.EightCharResult eightCharResult = EightCharCalculator.EightCharResult.builder()
                .mainElement("金")
                .build();

        // When
        Map<String, Double> personality = personalityInitService.initPersonality(eightCharResult);

        // Then
        assertThat(personality).isNotNull();
        assertThat(personality.get("rationality")).isEqualTo(0.8);  // 高理性
        assertThat(personality.get("empathy")).isEqualTo(0.5);
        assertThat(personality.get("humor")).isEqualTo(0.4);
    }

    @Test
    @DisplayName("木五行性格初始化应返回高共情值")
    void initPersonality_wood_shouldReturnHighEmpathy() {
        // Given
        EightCharCalculator.EightCharResult eightCharResult = EightCharCalculator.EightCharResult.builder()
                .mainElement("木")
                .build();

        // When
        Map<String, Double> personality = personalityInitService.initPersonality(eightCharResult);

        // Then
        assertThat(personality).isNotNull();
        assertThat(personality.get("rationality")).isEqualTo(0.6);
        assertThat(personality.get("empathy")).isEqualTo(0.9);  // 高共情
        assertThat(personality.get("humor")).isEqualTo(0.5);
    }

    @Test
    @DisplayName("水五行性格初始化应返回均衡发展")
    void initPersonality_water_shouldReturnBalanced() {
        // Given
        EightCharCalculator.EightCharResult eightCharResult = EightCharCalculator.EightCharResult.builder()
                .mainElement("水")
                .build();

        // When
        Map<String, Double> personality = personalityInitService.initPersonality(eightCharResult);

        // Then
        assertThat(personality).isNotNull();
        assertThat(personality.get("rationality")).isEqualTo(0.7);
        assertThat(personality.get("empathy")).isEqualTo(0.6);
        assertThat(personality.get("humor")).isEqualTo(0.7);  // 均衡但偏幽默
    }

    @Test
    @DisplayName("火五行性格初始化应返回高幽默值")
    void initPersonality_fire_shouldReturnHighHumor() {
        // Given
        EightCharCalculator.EightCharResult eightCharResult = EightCharCalculator.EightCharResult.builder()
                .mainElement("火")
                .build();

        // When
        Map<String, Double> personality = personalityInitService.initPersonality(eightCharResult);

        // Then
        assertThat(personality).isNotNull();
        assertThat(personality.get("rationality")).isEqualTo(0.5);
        assertThat(personality.get("empathy")).isEqualTo(0.7);
        assertThat(personality.get("humor")).isEqualTo(0.9);  // 高幽默
    }

    @Test
    @DisplayName("土五行性格初始化应返回稳重均衡")
    void initPersonality_earth_shouldReturnSteady() {
        // Given
        EightCharCalculator.EightCharResult eightCharResult = EightCharCalculator.EightCharResult.builder()
                .mainElement("土")
                .build();

        // When
        Map<String, Double> personality = personalityInitService.initPersonality(eightCharResult);

        // Then
        assertThat(personality).isNotNull();
        assertThat(personality.get("rationality")).isEqualTo(0.7);
        assertThat(personality.get("empathy")).isEqualTo(0.7);
        assertThat(personality.get("humor")).isEqualTo(0.5);  // 稳重
    }

    @ParameterizedTest
    @CsvSource({
        "金, 0.8, 0.5, 0.4",
        "木, 0.6, 0.9, 0.5",
        "水, 0.7, 0.6, 0.7",
        "火, 0.5, 0.7, 0.9",
        "土, 0.7, 0.7, 0.5"
    })
    @DisplayName("五行性格参数应该在预期范围内")
    void initPersonality_allElements_shouldBeInRange(
            String element, double rationality, double empathy, double humor) {

        // Given
        EightCharCalculator.EightCharResult eightCharResult = EightCharCalculator.EightCharResult.builder()
                .mainElement(element)
                .build();

        // When
        Map<String, Double> personality = personalityInitService.initPersonality(eightCharResult);

        // Then
        assertThat(personality.get("rationality")).isEqualTo(rationality);
        assertThat(personality.get("empathy")).isEqualTo(empathy);
        assertThat(personality.get("humor")).isEqualTo(humor);
    }

    @Test
    @DisplayName("未知五行应返回默认均衡性格")
    void initPersonality_unknownElement_shouldReturnDefault() {
        // Given
        EightCharCalculator.EightCharResult eightCharResult = EightCharCalculator.EightCharResult.builder()
                .mainElement("未知")
                .build();

        // When
        Map<String, Double> personality = personalityInitService.initPersonality(eightCharResult);

        // Then
        assertThat(personality).isNotNull();
        assertThat(personality.get("rationality")).isEqualTo(0.6);
        assertThat(personality.get("empathy")).isEqualTo(0.6);
        assertThat(personality.get("humor")).isEqualTo(0.6);
    }

    @Test
    @DisplayName("验证合法的性格参数应返回true")
    void validatePersonality_validPersonality_shouldReturnTrue() {
        // Given
        Map<String, Double> validPersonality = Map.of(
                "rationality", 0.7,
                "empathy", 0.8,
                "humor", 0.6
        );

        // When
        boolean isValid = personalityInitService.validatePersonality(validPersonality);

        // Then
        assertThat(isValid).isTrue();
    }

    @Test
    @DisplayName("验证null性格参数应返回false")
    void validatePersonality_nullPersonality_shouldReturnFalse() {
        // When
        boolean isValid = personalityInitService.validatePersonality(null);

        // Then
        assertThat(isValid).isFalse();
    }

    @Test
    @DisplayName("验证缺少字段的性格参数应返回false")
    void validatePersonality_missingField_shouldReturnFalse() {
        // Given
        Map<String, Double> incompletePersonality = Map.of(
                "rationality", 0.7,
                "empathy", 0.8
                // 缺少humor
        );

        // When
        boolean isValid = personalityInitService.validatePersonality(incompletePersonality);

        // Then
        assertThat(isValid).isFalse();
    }

    @ParameterizedTest
    @CsvSource({
        "-0.1, 0.5, 0.5",   // 理性值小于0
        "0.5, 1.1, 0.5",    // 共情值大于1
        "0.5, 0.5, 1.5",    // 幽默值大于1
        "1.1, 1.1, 1.1"     // 全部大于1
    })
    @DisplayName("验证超出范围的性格参数应返回false")
    void validatePersonality_outOfRange_shouldReturnFalse(double rationality, double empathy, double humor) {
        // Given
        Map<String, Double> invalidPersonality = Map.of(
                "rationality", rationality,
                "empathy", empathy,
                "humor", humor
        );

        // When
        boolean isValid = personalityInitService.validatePersonality(invalidPersonality);

        // Then
        assertThat(isValid).isFalse();
    }

    @Test
    @DisplayName("Clamp性格参数应将值限制在0-1范围内")
    void clampPersonality_outOfRange_shouldClampToRange() {
        // Given
        Map<String, Double> outOfRangePersonality = Map.of(
                "rationality", -0.5,
                "empathy", 1.5,
                "humor", 0.5
        );

        // When
        Map<String, Double> clamped = personalityInitService.clampPersonality(outOfRangePersonality);

        // Then
        assertThat(clamped.get("rationality")).isEqualTo(0.0);  // Clamp到0
        assertThat(clamped.get("empathy")).isEqualTo(1.0);     // Clamp到1
        assertThat(clamped.get("humor")).isEqualTo(0.5);       // 保持不变
    }

    @Test
    @DisplayName("Clamp null性格参数应返回默认值")
    void clampPersonality_null_shouldReturnDefaults() {
        // When
        Map<String, Double> clamped = personalityInitService.clampPersonality(null);

        // Then
        assertThat(clamped.get("rationality")).isEqualTo(0.5);
        assertThat(clamped.get("empathy")).isEqualTo(0.5);
        assertThat(clamped.get("humor")).isEqualTo(0.5);
    }

    @Test
    @DisplayName("直接根据五行初始化性格应正常工作")
    void initPersonality_byElement_shouldWork() {
        // When
        Map<String, Double> personality = personalityInitService.initPersonality("火");

        // Then
        assertThat(personality).isNotNull();
        assertThat(personality.get("humor")).isEqualTo(0.9);  // 火五行高幽默
    }
}
