# 管理员模块API测试执行指南

## 模块概述
管理员模块提供系统治理能力，包括：
- 系统统计总览：用户与设备关键数据汇总
- 用户状态治理：将用户设为 ACTIVE/INACTIVE/BANNED
- 会话控制：撤销指定用户的刷新令牌，强制下线
- 在线设备监控：分页查询当前 ONLINE 设备

## 快速开始
- 启动应用：
```
cd "D:\My_Code_Project\Smart Irrigation System\backend"
mvn spring-boot:run
```
- 健康检查：访问 `{{baseUrl}}/api/system/health`，期望返回 `{"code":0, ...}`

## 认证与权限
- 所有 `/api/admin/**` 接口需要管理员角色
- 在请求头设置：`Authorization: Bearer {{accessToken}}`
- 建议使用系统内置管理员或在用户管理模块创建 ADMIN 用户并激活

## 测试工具
- Postman（推荐）
  - 导入集合：`docs/software/管理员模块/管理员模块测试用例/管理员API测试集合.postman_collection.json`
  - 设置环境变量：`baseUrl=http://localhost:8080`，`accessToken=<管理员登录后获取>`
  - 执行请求或 Run Collection
- VS Code REST Client
  - 打开：`docs/software/管理员模块/管理员模块测试用例/管理员API测试.http`
  - 依次点击 "Send Request" 执行
- curl
```
# 统计总览
curl -X GET "{{baseUrl}}/api/admin/stats" \
  -H "Authorization: Bearer {{accessToken}}"

# 更新用户状态
curl -X PUT "{{baseUrl}}/api/admin/users/1/status" \
  -H "Authorization: Bearer {{accessToken}}" \
  -H "Content-Type: application/json" \
  -d '{"status":"ACTIVE","remark":"恢复启用"}'

# 撤销用户令牌
curl -X POST "{{baseUrl}}/api/admin/tokens/revoke/1" \
  -H "Authorization: Bearer {{accessToken}}"

# 在线设备查询
curl -X GET "{{baseUrl}}/api/admin/devices/online?page=1&size=20" \
  -H "Authorization: Bearer {{accessToken}}"
```

## 测试场景
- 统计总览
  - 预期：返回总用户数、角色分布、状态分布、在线设备数
- 用户状态更新
  - 设为 ACTIVE：用户可登录
  - 设为 INACTIVE：用户不可登录
  - 设为 BANNED：同时撤销用户所有刷新令牌
- 撤销令牌
  - 预期：强制指定用户所有设备下线，需要重新登录
- 在线设备查询
  - 分页参数：`page>=1`，`1<=size<=100`

## 单元测试（服务层）
- 位置：`backend/src/test/java/com/strawberry/irrigation/module_admin/service/impl/AdminServiceImplTest.java`
- 运行：
```
mvn -q -Dtest=AdminServiceImplTest test
```
- 覆盖：统计、状态更新（含自动撤销）、令牌撤销、在线设备查询与参数校验