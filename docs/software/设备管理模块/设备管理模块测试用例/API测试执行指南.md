# 设备管理模块API测试执行指南

## 模块概述
设备管理模块负责设备的生命周期与状态维护，涵盖：
- 创建设备、查询设备（按ID/UID/列表/分页）、更新设备、删除设备
- 记录设备心跳并更新状态
- 查询设备历史命令（只读，命令创建已迁移至灌溉控制模块）

## 快速开始

### 1. 启动应用
```bash
cd "d:\My_Code_Project\Smart Irrigation System\backend"
mvn spring-boot:run
```

### 2. 验证应用启动成功
访问: http://localhost:8080/api/system/health
期望返回: `{"code":0,"message":"操作成功","data":{"status":"UP"}}`

## 测试工具选择

### 方案一：Postman（推荐）
1. 导入测试集合：`docs/software/设备管理模块测试用例/设备管理API测试集合.postman_collection.json`
2. 运行集合或单个请求；必要时使用 Newman 命令行执行
3. 环境变量：
   - `baseUrl`: http://localhost:8080

### 方案二：VS Code REST Client
1. 安装 "REST Client" 插件
2. 打开并执行：`docs/software/设备管理模块测试用例/设备管理API测试.http`

### 方案三：curl（命令行）
```bash
# 创建设备示例
curl -X POST http://localhost:8080/api/devices \
  -H "Content-Type: application/json" \
  -d '{
    "deviceUid": "VALVE_001",
    "name": "1号阀门",
    "type": "VALVE",
    "zoneName": "A区",
    "location": "温室A-1",
    "installPoint": "主管道",
    "networkType": "WIFI",
    "powerType": "AC"
  }'

# 根据ID查询
curl -X GET http://localhost:8080/api/devices/1

# 更新设备
curl -X PUT http://localhost:8080/api/devices/1 \
  -H "Content-Type: application/json" \
  -d '{"name":"更新后的设备","status":"ONLINE"}'

# 记录心跳
curl -X POST http://localhost:8080/api/devices/heartbeats \
  -H "Content-Type: application/json" \
  -d '{"deviceUid":"VALVE_001","status":"ONLINE","rssi":-45,"voltage":12.5}'
```

## 测试执行建议顺序

### 阶段一：基础功能验证（必须）
1. 创建设备 → 返回设备信息
2. 按ID/UID查询 → 数据一致
3. 更新设备 → 字段正确更新
4. 删除设备 → 后续查询报错
5. 心跳上报 → 状态更新为 ONLINE/OFFLINE 等
6. 命令查询（只读）→ 返回列表
7. 设备列表/分页 → 数据结构正确

### 阶段二：参数验证测试（重要）
1. 创建设备参数错误
   - `deviceUid`/`name`/`type` 为空 → 400
   - `type` 非法取值 → 400（服务层校验）
2. 查询不存在设备 → 400
3. 更新设备
   - `status` 非法取值 → 400（服务层校验）
4. 心跳上报
   - 设备不存在 → 400
   - `status` 非法取值 → 400（服务层校验）
5. 分页参数
   - `page=0` 或 `size=0` → 400（控制器参数约束）
   - `size>100` → 400（服务层业务约束）

### 阶段三：业务场景测试（推荐）
- 完整生命周期：创建→查询→更新→删除（含错误场景）
- 多设备并发创建与分页查询
- 心跳高频上报下的状态切换与一致性
- 历史命令只读查询与设备关联验证

## 测试检查清单

### 功能性测试
- [ ] 创建设备/查询/更新/删除接口返回符合期望
- [ ] 心跳上报后设备状态正确更新
- [ ] 命令查询接口返回只读列表
- [ ] 分页返回结构正确，边界条件处理得当

### 数据完整性测试
- [ ] 创建数据持久化正确
- [ ] 更新操作不污染无关字段
- [ ] 删除后查询返回错误信息

### 安全与健壮性
- [ ] 输入校验可阻止非法取值
- [ ] 错误信息清晰准确，HTTP状态码合理

### 性能与兼容性
- [ ] 响应时间可接受（一般 <500ms）
- [ ] 特殊字符/Unicode处理正常

## 常见问题与排查
- 400 Bad Request：检查请求体字段是否为空或取值非法
- 404 Not Found：确认URL路径和设备ID/UID正确
- 500 Server Error：查看后端日志定位业务异常
- 创建设备状态码：默认返回 `201 Created`，如有全局处理变更，请以实际为准

## 测试报告模板
```
测试日期: 2025-XX-XX
测试人员: [姓名]
测试环境: localhost:8080
测试工具: Postman/VS Code REST Client

执行结果:
✅ 基础功能测试: 通过 (X/X)
✅ 参数验证测试: 通过 (X/X)
✅ 心跳与命令查询: 通过 (X/X)
✅ 异常处理测试: 通过 (X/X)

发现问题:
1. [问题描述] - [严重程度] - [状态]

性能数据:
- 平均响应时间: XXXms
- 创建设备: XXXms
- 查询设备: XXXms
- 更新设备: XXXms
- 删除设备: XXXms
- 心跳上报: XXXms

建议:
1. [改进建议]
2. [优化建议]
```

## Newman自动化示例
```bash
npm install -g newman
newman run "docs/software/设备管理模块测试用例/设备管理API测试集合.postman_collection.json"
```