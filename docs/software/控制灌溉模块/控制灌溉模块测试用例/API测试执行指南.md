# 控制灌溉模块 API 测试执行指南

本指南面向手动使用 Postman 进行接口测试的场景，聚焦控制灌溉模块的核心 API。服务端仅需运行后端应用，无需前端参与。

## 前置条件
- 已构建并启动后端应用，默认地址为 `http://localhost:8080`。
- 数据库与 MyBatis-Plus 正常工作；若需演示，可使用 H2 或测试容器。
- 建议导入随附的 Postman 集合：`控制灌溉API测试集合.postman_collection.json`。

## 环境变量
- `{{baseUrl}}`：后端地址，默认 `http://localhost:8080`。
- `{{deviceUid}}`：示例设备 UID，例如 `VALVE_001`。
- `{{userId}}`：测试用户 ID，例如 `1`。
- `{{commandId}}`：测试命令 ID，调用创建命令后填入返回值。

## 测试流程建议
1. 创建手动灌溉命令：`POST /api/irrigation/commands/manual`。
2. 创建 AI 灌溉命令（可选传入 `sensorData`）：`POST /api/irrigation/commands/ai`。
3. 创建紧急停止命令：`POST /api/irrigation/commands/emergency-stop`。
4. 更新命令状态：`PUT /api/irrigation/commands/{commandId}/status`。
5. 取消命令：`POST /api/irrigation/commands/{commandId}/cancel`。
6. 重试命令：`POST /api/irrigation/commands/{commandId}/retry`。
7. 查询设备命令历史：`GET /api/irrigation/devices/{deviceUid}/commands?limit=50`。
8. 查询设备命令统计：`GET /api/irrigation/devices/{deviceUid}/statistics?startTime=...&endTime=...`。
9. 获取 AI 灌溉建议：`POST /api/irrigation/ai/recommendation`。
10. 更新 AI 决策反馈：`PUT /api/irrigation/ai/decisions/{logId}/feedback`。
11. 查询 AI 模型性能：`GET /api/irrigation/ai/models/{modelVersion}/performance`。

## 注意事项
- `sensorData` 字段遵循控制模块 DTO：`soilMoisture`、`temperature`、`humidity` 等可选字段。
- 若返回 `code=0` 且消息提示“开发中”，表示该接口尚未完全实现或仅提供占位响应，请以已实现接口为主进行验证。
- 可结合 `控制灌溉API测试.http` 进行 VS Code/IntelliJ 的 HTTP 文件测试。

## 参考
- 控制器：`IrrigationControlController`（端点前缀 `/api/irrigation`）。
- 服务层：`IrrigationCommandServiceImpl`、`AIDecisionServiceImpl`、`IrrigationStrategyServiceImpl`。