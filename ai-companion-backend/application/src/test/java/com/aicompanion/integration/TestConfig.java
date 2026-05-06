package com.aicompanion.integration;

import com.aicompanion.application.service.memory.extraction.HybridMemoryExtractor;
import com.aicompanion.application.service.memory.extraction.LLMAssistedExtractor;
import com.aicompanion.application.service.memory.extraction.MemoryExtractor;
import com.aicompanion.application.service.memory.extraction.RuleBasedExtractor;
import com.aicompanion.infrastructure.config.DefaultFieldFillHandler;
import com.aicompanion.domain.handler.VectorTypeHandler;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.type.TypeHandlerRegistry;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

/**
 * 集成测试配置类
 *
 * 用于集成测试的Spring Boot应用配置
 * 仅启用必要的数据源和MyBatis扫描
 *
 * @author AI Companion Team
 */
@TestConfiguration
@SpringBootApplication(
    scanBasePackages = {
        "com.aicompanion.application.service.memory",
        "com.aicompanion.application.service.embedding"
    },
    exclude = {
        org.springframework.boot.autoconfigure.security.reactive.ReactiveSecurityAutoConfiguration.class,
        org.springframework.boot.autoconfigure.security.reactive.ReactiveUserDetailsServiceAutoConfiguration.class
    }
)
@EnableTransactionManagement  // 启用事务管理
@ComponentScan(
    basePackages = {
        "com.aicompanion.application.service.memory",
        "com.aicompanion.application.service.embedding"
    },
    excludeFilters = {
        // 排除不需要的MemoryExtractor实现，避免bean冲突
        @ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = {
                HybridMemoryExtractor.class,
                LLMAssistedExtractor.class
            }
        )
    }
)
@MapperScan({
    "com.aicompanion.infrastructure.mapper",
    "com.aicompanion.infrastructure.repository.mapper"
})
public class TestConfig {

    /**
     * 测试环境使用RuleBasedExtractor作为MemoryExtractor实现
     */
    @Bean
    @Primary
    public MemoryExtractor memoryExtractor() {
        return new RuleBasedExtractor();
    }

    /**
     * 手动注册 MyBatis-Plus 字段自动填充处理器
     * 测试环境中无法通过组件扫描加载 infrastructure.config 包
     */
    @Bean
    public DefaultFieldFillHandler defaultFieldFillHandler() {
        return new DefaultFieldFillHandler();
    }

    /**
     * 手动注册 VectorTypeHandler
     * 测试环境中需要显式注册向量类型处理器
     */
    @Bean
    public org.apache.ibatis.session.SqlSessionFactory sqlSessionFactory(javax.sql.DataSource dataSource) throws Exception {
        // 使用 MyBatis-Plus 的工厂类
        com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean factoryBean =
            new com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean();
        factoryBean.setDataSource(dataSource);

        org.apache.ibatis.session.SqlSessionFactory sqlSessionFactory = factoryBean.getObject();
        if (sqlSessionFactory != null) {
            // 手动注册 VectorTypeHandler
            TypeHandlerRegistry typeHandlerRegistry = sqlSessionFactory.getConfiguration().getTypeHandlerRegistry();
            typeHandlerRegistry.register(float[].class, VectorTypeHandler.class);
        }

        return sqlSessionFactory;
    }

    /**
     * 配置事务管理器
     * 用于测试事务回滚功能
     */
    @Bean
    public PlatformTransactionManager transactionManager(javax.sql.DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    /**
     * 配置MeterRegistry用于Metrics测试
     * 使用SimpleMeterRegistry提供简单的内存实现
     */
    @Bean
    public MeterRegistry meterRegistry() {
        return new SimpleMeterRegistry();
    }
}
