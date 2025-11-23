# TestContainers 集成测试指南

## 概述

本项目现在支持使用 TestContainers 进行集成测试，提供真实的 PostgreSQL 数据库环境，确保测试结果与生产环境一致。

## 测试环境配置

### 1. H2 内存数据库测试（快速测试）
- **配置文件**: `application.yml`
- **用途**: 单元测试、快速上下文加载测试
- **特点**: 启动快速，但不支持 PostgreSQL 特有功能

### 2. TestContainers PostgreSQL 测试（完整测试）
- **配置文件**: `application-testcontainers.yml`
- **用途**: 集成测试、数据库功能测试
- **特点**: 真实 PostgreSQL 环境，支持触发器、TIMESTAMPTZ 等特性

## 如何编写 TestContainers 测试

### 1. 继承基础测试类
```java
public class YourIntegrationTest extends BaseTestContainersTest {
    // 自动获得 PostgreSQL 容器配置
}
```

### 2. 使用配置注解
```java
@SpringBootTest
@ActiveProfiles("testcontainers")
@DisplayName("您的测试描述")
class YourTestContainersTest extends BaseTestContainersTest {
    // 测试代码
}
```

## 测试数据

### 预置测试数据
测试环境会自动加载 `test-data.sql` 中的基础数据：
- 管理员用户: `admin` / `password`
- 测试农户: `farmer1`, `farmer2`
- 测试设备: `DEV001`, `DEV002`, `DEV003`, `DEV004`
- 测试灌溉策略

### 数据库 Schema
- 自动执行 `schema.sql` 创建表结构
- 包含完整的 PostgreSQL 触发器和函数
- 支持 TIMESTAMPTZ 字段和自动时间戳更新

## 运行测试

### 前提条件
1. 安装 Docker Desktop 并确保运行
2. 确保 Docker 可以拉取 `postgres:15-alpine` 镜像

### 运行特定测试
```bash
# 运行所有 TestContainers 测试
mvn test -Dtest="*TestContainers*"

# 运行用户管理 TestContainers 测试
mvn test -Dtest="UserManagementTestContainersTest"

# 运行设备管理 TestContainers 测试
mvn test -Dtest="DeviceManagementTestContainersTest"
```

### 运行传统 H2 测试
```bash
# 运行快速单元测试
mvn test -Dtest="*Test" -Dtest="!*TestContainers*"
```

## 测试特性验证

### PostgreSQL 触发器测试
- 验证 `updated_at` 字段自动更新
- 验证 `created_at` 字段正确设置
- 验证时间戳的时区信息

### TIMESTAMPTZ 字段测试
- 验证时区信息正确保存和读取
- 验证 OffsetDateTime 类型映射
- 验证时间戳精度

### 数据完整性测试
- 验证外键约束
- 验证唯一性约束
- 验证数据类型约束

## 性能优化

### 容器重用
- 启用了容器重用 (`withReuse(true)`)
- 同一测试会话中容器会被重复使用
- 减少容器启动时间

### 并行测试
- 支持并行运行多个测试类
- 每个测试类使用独立的数据库实例
- 避免测试间的数据污染

## 故障排除

### Docker 相关问题
1. 确保 Docker Desktop 正在运行
2. 检查 Docker 镜像拉取权限
3. 验证端口 5432 未被占用

### 测试失败问题
1. 检查测试数据是否正确加载
2. 验证数据库 schema 是否正确创建
3. 查看 TestContainers 日志输出

### 性能问题
1. 首次运行会下载 PostgreSQL 镜像
2. 后续运行会重用容器提高速度
3. 可以通过 `logging.level.org.testcontainers=DEBUG` 查看详细日志

## 最佳实践

1. **测试隔离**: 每个测试方法使用 `@Transactional` 确保数据回滚
2. **时间验证**: 使用时间范围验证而非精确匹配
3. **资源清理**: 依赖 Spring 的事务回滚自动清理测试数据
4. **错误处理**: 验证业务异常和数据库约束异常
5. **文档更新**: 及时更新测试用例和预期结果