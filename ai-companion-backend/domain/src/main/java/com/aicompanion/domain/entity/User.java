package com.aicompanion.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户实体类
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_user")
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID（自增）
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 微信OpenID（唯一标识）
     * ✅ Web登录用户此字段可为空
     */
    @TableField("wechat_openid")
    @Size(max = 128, message = "微信OpenID长度不能超过128")
    private String wechatOpenid;

    /**
     * 微信UnionID（开放平台唯一标识）
     */
    @TableField("unionid")
    @Size(max = 128, message = "UnionID长度不能超过128")
    private String unionid;

    /**
     * 用户名（Web端登录用）
     * ✅ 安全特性：加密存储，唯一索引
     */
    @TableField("username")
    @Size(max = 64, message = "用户名长度不能超过64")
    private String username;

    /**
     * 密码（BCrypt加密，Web端登录用）
     */
    @TableField("password")
    @Size(max = 255, message = "密码长度不能超过255")
    private String password;

    /**
     * 用户昵称
     */
    @TableField("nickname")
    @Size(max = 64, message = "昵称长度不能超过64")
    private String nickname;

    /**
     * 用户头像URL
     */
    @TableField("avatar_url")
    @Size(max = 512, message = "头像URL长度不能超过512")
    private String avatarUrl;

    /**
     * 性别：0-未知 1-男 2-女
     */
    @TableField("gender")
    @Min(value = 0, message = "性别值不合法")
    @Max(value = 2, message = "性别值不合法")
    private Integer gender;

    /**
     * 用户生日（用于八字匹配）
     */
    @TableField("birth_date")
    private LocalDate birthDate;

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
    @Builder.Default
    private Integer status = 1;

    /**
     * 判断用户是否正常
     */
    public boolean isActive() {
        return status != null && status == 1;
    }

    /**
     * 获取性别描述
     */
    public String getGenderDescription() {
        if (gender == null) {
            return "未知";
        }
        return switch (gender) {
            case 1 -> "男";
            case 2 -> "女";
            default -> "未知";
        };
    }
}
