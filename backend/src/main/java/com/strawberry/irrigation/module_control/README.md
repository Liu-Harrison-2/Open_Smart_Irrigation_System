# 灌溉控制模块 (module_control)

## 概述

灌溉控制模块是智能灌溉系统的核心业务模块，负责灌溉决策、命令执行、AI集成和策略管理。该模块集成了Edge AI、天气预测AI和智能交互助手，实现自动化和智能化的灌溉控制。

## 职责范围

### 核心职责
- **灌溉决策管理**：手动灌溉、自动灌溉、AI智能决策
- **命令执行控制**：设备命令创建、发送、状态跟踪、重试机制
- **MQTT通信管理**：设备控制指令发布、状态反馈处理
- **AI功能集成**：Edge AI决策、天气预测、智能对话
- **策略管理**：灌溉计划、规则配置、阈值设置
- **数据分析**：灌溉效果分析、决策日志记录

### AI功能特色
- **🤖 Edge AI决策**：ESP32小模型实时灌溉决策
- **🌤️ 天气预测AI**：结合天气数据的预测性灌溉
- **💬 智能助手**：LLM自然语言交互和决策解释
- **📊 智能分析**：AI驱动的灌溉效果分析和优化建议

## 模块架构

```
module_control/
├── controller/
│   └── IrrigationControlController.java    # 灌溉控制统一API
├── service/
│   ├── IrrigationCommandService.java       # 命令服务接口
│   ├── AIDecisionService.java              # AI决策服务接口
│   ├── IrrigationStrategyService.java      # 策略服务接口
│   ├── MQTTCommandService.java             # MQTT命令服务接口
│   └── impl/
│       ├── IrrigationCommandServiceImpl.java # 命令服务实现
│       ├── AIDecisionServiceImpl.java      # AI决策服务实现
│       ├── IrrigationStrategyServiceImpl.java # 策略服务实现
│       └── MQTTCommandServiceImpl.java     # MQTT命令服务实现
├── dto/
│   └── request/
│       ├── CreateManualCommandRequest.java # 手动命令创建请求
│       ├── CreateAICommandRequest.java     # AI命令创建请求
│       ├── EmergencyStopRequest.java       # 紧急停止请求
│       ├── UpdateCommandStatusRequest.java # 命令状态更新请求
│       ├── CancelCommandRequest.java       # 取消命令请求
│       ├── AIRecommendationRequest.java    # AI推荐请求
│       ├── AIFeedbackRequest.java          # AI反馈请求
│       └── CreateStrategyRequest.java      # 创建策略请求
├── entity/
│   ├── IrrigationCommand.java              # 灌溉命令实体
│   ├── AIDecisionLog.java                  # AI决策日志实体
│   └── IrrigationStrategy.java             # 灌溉策略实体
└── mapper/
    ├── IrrigationCommandMapper.java        # 命令数据访问
    ├── AIDecisionLogMapper.java            # AI决策日志数据访问
    └── IrrigationStrategyMapper.java       # 策略数据访问
## API 接口设计

### 灌溉控制接口 (`/api/irrigation`)

| 方法 | 路径 | 描述 | 状态 |
|------|------|------|------|
| POST | `/commands/manual` | 创建手动灌溉命令 | ✅ 活跃 |
| POST | `/commands/ai` | 创建AI灌溉命令 | ✅ 活跃 |
| POST | `/commands/emergency-stop` | 紧急停止命令 | ✅ 活跃 |
| GET | `/commands/{commandId}` | 获取命令详情 | ✅ 活跃 |
| PUT | `/commands/{commandId}/status` | 更新命令状态 | ✅ 活跃 |
| POST | `/commands/{commandId}/cancel` | 取消命令 | ✅ 活跃 |
| POST | `/commands/{commandId}/retry` | 重试命令 | ✅ 活跃 |
| GET | `/devices/{deviceUid}/commands` | 获取设备命令历史 | ✅ 活跃 |
| GET | `/devices/{deviceUid}/statistics` | 获取命令统计信息 | ✅ 活跃 |

### AI功能接口 (`/api/irrigation/ai`)

| 方法 | 路径 | 描述 | 状态 |
|------|------|------|------|
| POST | `/recommendation` | 获取AI灌溉推荐 | ✅ 活跃 |
| POST | `/esp32` | 处理ESP32 AI请求 | ✅ 活跃 |
| PUT | `/decisions/{logId}/feedback` | 更新AI决策反馈 | ✅ 活跃 |
| GET | `/models/{modelVersion}/performance` | 获取AI模型性能 | ✅ 活跃 |

### 策略管理接口 (`/api/irrigation/strategies`)

| 方法 | 路径 | 描述 | 状态 |
|------|------|------|------|
| POST | `/` | 创建灌溉策略 | ✅ 活跃 |
| GET | `/devices/{deviceUid}/best-strategy` | 获取设备最佳策略 | ✅ 活跃 |


## AI功能详解

### 🤖 Edge AI决策引擎
- **功能**：基于传感器数据的实时灌溉决策
- **输入**：土壤湿度、温度、光照、历史数据
- **输出**：是否灌溉、灌溉时长、置信度
- **部署**：ESP32/树莓派边缘设备
- **响应时间**：< 1秒

### 🌤️ 天气预测AI
- **功能**：结合天气预报的预测性灌溉
- **数据源**：OpenWeatherMap API
- **预测范围**：24-72小时
- **优化目标**：节水15%以上

### 💬 智能交互助手
- **功能**：自然语言交互和决策解释
- **模型**：Qwen-7B / ChatGLM3-6B
- **支持语言**：中文
- **响应时间**：< 3秒

## 数据模型

### 灌溉命令状态
- **PENDING**: 待发送
- **SENT**: 已发送
- **ACKNOWLEDGED**: 设备已确认
- **EXECUTING**: 执行中
- **COMPLETED**: 执行完成
- **FAILED**: 执行失败
- **TIMEOUT**: 超时
- **CANCELLED**: 已取消

### AI决策类型
- **MANUAL**: 手动决策
- **RULE_BASED**: 规则决策
- **EDGE_AI**: Edge AI决策
- **WEATHER_AI**: 天气AI决策
- **HYBRID**: 混合决策

## 集成说明

### 与设备管理模块集成
- 依赖设备管理模块的设备信息
- 继承设备状态和心跳数据
- 复用设备认证和权限控制

### 与认证模块集成
- 所有接口需要JWT认证
- 支持用户权限控制
- 记录操作审计日志

### MQTT集成
- 发布设备控制指令
- 订阅设备状态反馈
- 支持QoS和重试机制

## 部署配置

### 配置说明

### AI配置
```yaml
ai:
  edge:
    enabled: true
    model-path: /models/irrigation_decision.tflite
  weather:
    enabled: true
    api-key: ${WEATHER_API_KEY}
    update-interval: 3600
  chat:
    enabled: true
    model: qwen-7b
    endpoint: http://localhost:11434
```

### MQTT配置
```yaml
mqtt:
  broker: tcp://localhost:1883
  client-id: irrigation-control
  topics:
    command: irrigation/devices/{deviceUid}/commands
    status: irrigation/devices/{deviceUid}/status
```

## 架构重构说明

### 已完成的重构
- ✅ **控制器整合**：将多个控制器合并为 `IrrigationControlController.java`
- ✅ **DTO提取**：将嵌入式DTO类提取为独立文件，提高代码可维护性
- ✅ **服务实现**：完成 `IrrigationStrategyServiceImpl.java` 的实现
- ✅ **模块分离**：从 `module_device` 迁移命令管理功能到 `module_control`
- ✅ **文档更新**：更新README文档反映最新架构

### 代码结构优化
- **DTO分离**：所有请求/响应DTO现在位于独立的包中
- **服务层完整**：所有服务接口都有对应的实现类
- **清晰的职责分工**：每个类都有明确的单一职责

## 使用示例

### 创建手动灌溉命令
```json
POST /api/irrigation/commands/manual
{
    "deviceUid": "VALVE_001",
    "duration": 300,
    "reason": "土壤湿度过低"
}
```

### 创建AI灌溉命令
```json
POST /api/irrigation/commands/ai
{
    "deviceUid": "VALVE_001",
    "sensorData": {
        "soilHumidity": 25.5,
        "temperature": 28.3,
        "lightIntensity": 45000
    }
}
```

### 获取AI推荐
```json
POST /api/irrigation/ai/recommendation
{
    "deviceUid": "VALVE_001",
    "sensorData": {
        "soilHumidity": 25.5,
        "temperature": 28.3,
        "lightIntensity": 45000
    }
}
```

### 创建灌溉策略
```json
POST /api/irrigation/strategies
{
    "name": "夏季节水策略",
    "deviceUid": "VALVE_001",
    "conditions": {
        "minHumidity": 30,
        "maxTemperature": 35
    },
    "actions": {
        "duration": 180,
        "frequency": "twice_daily"
    }
}
```

## 重要说明

- **向后兼容**：保留了与 `module_device` 的兼容性接口
- **事务管理**：所有数据库操作都支持事务回滚
- **错误处理**：完善的异常处理和错误响应机制
- **权限控制**：集成Spring Security进行接口权限管理

---

**注意**：本模块是智能灌溉系统的核心控制模块，负责所有灌溉相关的决策和执行逻辑。