package com.strawberry.irrigation;

import org.junit.jupiter.api.TestInstance;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * TestContainers集成测试基类
 * 
 * 提供统一的测试环境配置：
 * 1. 启用TestContainers支持
 * 2. 导入PostgreSQL容器配置
 * 3. 激活testcontainers配置文件
 * 4. 配置测试属性
 * 5. 启用事务回滚
 * 
 * 所有需要使用真实PostgreSQL数据库的集成测试都应该继承此类
 */
@SpringBootTest
@Testcontainers
@Import(TestContainersConfig.class)
@ActiveProfiles("testcontainers")
@TestPropertySource(properties = {
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.sql.init.mode=always",
    "logging.level.org.testcontainers=INFO",
    "logging.level.com.github.dockerjava=WARN"
})
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class BaseTestContainersTest {
    
    /**
     * 基础测试类，子类可以继承此类获得：
     * - 自动配置的PostgreSQL容器
     * - 完整的Spring Boot应用上下文
     * - 数据库事务回滚支持
     * - 统一的测试配置
     */
}