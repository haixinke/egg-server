package com.aicompanion.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * AI情感陪伴产品 - 应用启动类
 *
 * @author AI Companion Team
 * @version 1.0.0
 */
@SpringBootApplication(scanBasePackages = "com.aicompanion")
@EnableAsync
public class ApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiApplication.class, args);
        System.out.println("""
            ========================================
            AI情感陪伴产品启动成功！
            Swagger文档: http://localhost:8080/api/v1/swagger-ui.html
            健康检查: http://localhost:8080/actuator/health
            ========================================
            """);
    }
}
