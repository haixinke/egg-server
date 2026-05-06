package com.aicompanion.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * AI宠物实体类
 *
 * @author AI Companion Team
 */
@Slf4j
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "t_ai_pet", autoResultMap = true)
public class AiPet implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID（自增）
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    @TableField("user_id")
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    /**
     * AI的名字
     */
    @TableField("name")
    @NotBlank(message = "AI名字不能为空")
    @Size(max = 64, message = "AI名字长度不能超过64")
    private String name;

    /**
     * AI的出生时间（用于八字初始化）
     */
    @TableField("birth_datetime")
    @NotNull(message = "出生时间不能为空")
    private LocalDateTime birthDatetime;

    /**
     * 八字（年月日时四柱）
     */
    @TableField("eight_char")
    @Size(max = 64, message = "八字长度不能超过64")
    private String eightChar;

    /**
     * 主五行属性（金木水火土）
     */
    @TableField("main_element")
    @Size(max = 16, message = "五行属性长度不能超过16")
    private String mainElement;

    /**
     * 西方星座（ARIES/TAURUS/GEMINI等，根据出生日期自动计算）
     */
    @TableField("zodiac_sign")
    @Size(max = 32, message = "星座长度不能超过32")
    private String zodiacSign;

    /**
     * 理性值（0-1）
     */
    @TableField("rationality")
    @Builder.Default
    private Double rationality = 0.5;

    /**
     * 共情值（0-1）
     */
    @TableField("empathy")
    @Builder.Default
    private Double empathy = 0.5;

    /**
     * 幽默值（0-1）
     */
    @TableField("humor")
    @Builder.Default
    private Double humor = 0.5;

    /**
     * 成长等级
     */
    @TableField("level")
    @NotNull(message = "等级不能为空")
    private Integer level;

    /**
     * 成长经验值
     */
    @TableField("experience")
    private Integer experience;

    /**
     * 创建时间
     */
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /**
     * 状态：1-正常 0-禁用
     */
    @TableField("status")
    private Integer status;

    /**
     * 乐观锁版本号
     */
    @Version
    @TableField("version")
    private Integer version;

    /**
     * 判断AI是否正常
     */
    public boolean isActive() {
        return status != null && status == 1;
    }

    /**
     * 获取理性值（带默认值0.5）
     */
    public double getRationality() {
        return rationality != null ? rationality : 0.5;
    }

    /**
     * 获取共情值（带默认值0.5）
     */
    public double getEmpathy() {
        return empathy != null ? empathy : 0.5;
    }

    /**
     * 获取幽默值（带默认值0.5）
     */
    public double getHumor() {
        return humor != null ? humor : 0.5;
    }

    /**
     * 设置理性值（带[0,1]范围限制）
     */
    public void setRationality(double value) {
        this.rationality = Math.max(0.0, Math.min(1.0, value));
    }

    /**
     * 设置共情值（带[0,1]范围限制）
     */
    public void setEmpathy(double value) {
        this.empathy = Math.max(0.0, Math.min(1.0, value));
    }

    /**
     * 设置幽默值（带[0,1]范围限制）
     */
    public void setHumor(double value) {
        this.humor = Math.max(0.0, Math.min(1.0, value));
    }

    /**
     * 从Map设置性格参数
     */
    public void setPersonalityFromMap(Map<String, Double> map) {
        this.rationality = Math.max(0.0, Math.min(1.0, map.getOrDefault("rationality", 0.5)));
        this.empathy = Math.max(0.0, Math.min(1.0, map.getOrDefault("empathy", 0.5)));
        this.humor = Math.max(0.0, Math.min(1.0, map.getOrDefault("humor", 0.5)));
    }

    /**
     * 获取性格参数Map
     */
    public Map<String, Double> getPersonalityMap() {
        Map<String, Double> map = new HashMap<>();
        map.put("rationality", getRationality());
        map.put("empathy", getEmpathy());
        map.put("humor", getHumor());
        return map;
    }

    /**
     * 增加经验值
     */
    public void addExperience(int exp) {
        this.experience = Math.max(0, this.experience + exp);
        // 每100经验值升1级
        int newLevel = 1 + this.experience / 100;
        if (newLevel > this.level) {
            this.level = newLevel;
            log.info("AI宠物升级！当前等级: {}", this.level);
        }
    }
}
