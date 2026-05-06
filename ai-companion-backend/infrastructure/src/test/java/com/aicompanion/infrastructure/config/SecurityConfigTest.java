package com.aicompanion.infrastructure.config;

import com.aicompanion.infrastructure.util.JwtUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Spring Security配置测试
 *
 * 验证JWT Header-only认证配置：
 * 1. 公开接口可正常访问
 * 2. 未认证请求返回401
 * 3. 携带Bearer Token的请求可通过认证
 *
 * @author AI Companion Team
 */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @Test
    @DisplayName("健康检查接口应该公开访问")
    void healthCheckShouldBePubliclyAccessible() throws Exception {
        mockMvc.perform(get("/api/v1/actuator/health"))
                .andDo(print())
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Swagger文档接口应该公开访问")
    void swaggerShouldBePubliclyAccessible() throws Exception {
        mockMvc.perform(get("/api/v1/v3/api-docs"))
                .andDo(print())
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("未认证的API请求应该返回401")
    void unauthenticatedApiRequestShouldReturn401() throws Exception {
        mockMvc.perform(get("/api/v1/user/profile"))
                .andDo(print())
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("携带Bearer Token的请求应该通过认证")
    void authenticatedRequestWithBearerTokenShouldSucceed() throws Exception {
        String token = jwtUtil.generateToken(1L, "USER");

        mockMvc.perform(get("/api/v1/user/profile")
                        .header("Authorization", "Bearer " + token))
                .andDo(print())
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("无效Token应该返回401")
    void invalidTokenShouldReturn401() throws Exception {
        mockMvc.perform(get("/api/v1/user/profile")
                        .header("Authorization", "Bearer invalid-token"))
                .andDo(print())
                .andExpect(status().isUnauthorized());
    }
}
