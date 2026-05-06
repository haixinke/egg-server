package com.aicompanion.domain.dto.request;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * AI宠物更新请求DTO
 *
 * @author AI Companion Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateAiPetRequest {

    @Size(max = 64, message = "AI名字长度不能超过64个字符")
    private String name;

    private LocalDateTime birthDatetime;
}
