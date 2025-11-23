package com.strawberry.irrigation;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * TestContainers配置类
 * 为集成测试提供真实的PostgreSQL数据库环境
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestContainersConfig {

    /**
     * 创建PostgreSQL容器实例
     * 使用@ServiceConnection自动配置数据源连接
     */
    @Bean
    @ServiceConnection
    public PostgreSQLContainer<?> postgresContainer() {
        return new PostgreSQLContainer<>(DockerImageName.parse("postgres:15-alpine"))
                .withDatabaseName("irrigation_test")
                .withUsername("test_user")
                .withPassword("test_password")
                .withReuse(true); // 启用容器重用以提高测试性能
    }
}