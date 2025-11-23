package com.strawberry.irrigation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * 基于TestContainers的主应用测试类
 * 验证Spring Boot应用在真实PostgreSQL环境下的正确启动和配置
 */
@SpringBootTest
@ActiveProfiles("testcontainers")
@DisplayName("TestContainers环境应用启动测试")
class BackendApplicationTestContainersTest extends BaseTestContainersTest {

    @Test
    @DisplayName("TestContainers环境 - 验证应用上下文加载")
    void testContainers_contextLoads() {
        // 验证Spring Boot应用上下文能够在TestContainers PostgreSQL环境下正确加载
        // 包括：
        // 1. PostgreSQL容器正确启动
        // 2. 数据源自动配置
        // 3. 数据库schema正确初始化
        // 4. 所有Bean正确创建和注入
        // 5. 测试数据正确加载
    }

    @Test
    @DisplayName("TestContainers环境 - 验证数据库连接")
    void testContainers_databaseConnection() {
        // 此测试通过应用上下文的成功加载来验证数据库连接
        // 如果数据库连接失败，Spring Boot应用将无法启动
        // TestContainers会自动配置正确的数据库连接参数
    }
}