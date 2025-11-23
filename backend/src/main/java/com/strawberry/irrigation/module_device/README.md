# 设备管理模块 (module_device)

## 概述

设备管理模块专注于智能灌溉系统中设备的生命周期管理，提供设备的注册、查询、更新、删除以及状态维护等核心功能。

## 职责范围

### 核心职责
- **设备生命周期管理**：设备的创建、查询、更新、删除
- **设备状态维护**：设备在线/离线状态管理
- **心跳处理**：处理设备心跳上报，更新设备状态
- **设备信息管理**：维护设备基础信息（名称、类型、位置等）

### 不包含的职责
- ❌ 灌溉控制逻辑（已迁移至 `module_control`）
- ❌ MQTT命令发布（已迁移至 `module_control`）
- ❌ 灌溉策略管理（已迁移至 `module_control`）
- ❌ 设备命令管理（已迁移至 `module_control`）

## 模块结构

```
module_device/
├── controller/
│   └── DeviceController.java           # 设备管理API接口
├── service/
│   ├── DeviceService.java              # 设备服务接口
│   └── impl/
│       └── DeviceServiceImpl.java      # 设备服务实现
├── dto/
│   ├── DeviceCreateRequest.java        # 设备创建请求
│   ├── DeviceUpdateRequest.java        # 设备更新请求
│   ├── DeviceResponse.java             # 设备响应
│   ├── HeartbeatRequest.java           # 心跳请求
│   └── DeviceCommandResponse.java      # 命令响应（只读，向后兼容）
├── entity/
│   ├── Device.java                     # 设备实体
│   └── DeviceHeartbeat.java           # 设备心跳实体
└── dao/
    ├── DeviceMapper.java               # 设备数据访问
    └── DeviceHeartbeatMapper.java     # 心跳数据访问
```

## API 接口

### 设备管理接口 (`/api/devices`)

| 方法 | 路径 | 描述 | 状态 |
|------|------|------|------|
| POST | `/api/devices` | 创建设备 | ✅ 活跃 |
| GET | `/api/devices/{id}` | 根据ID查询设备 | ✅ 活跃 |
| GET | `/api/devices/uid/{deviceUid}` | 根据UID查询设备 | ✅ 活跃 |
| GET | `/api/devices` | 查询所有设备 | ✅ 活跃 |
| GET | `/api/devices/page` | 分页查询设备 | ✅ 活跃 |
| PUT | `/api/devices/{id}` | 更新设备信息 | ✅ 活跃 |
| DELETE | `/api/devices/{id}` | 删除设备 | ✅ 活跃 |
| POST | `/api/devices/heartbeats` | 记录设备心跳 | ✅ 活跃 |
| GET | `/api/devices/{deviceUid}/commands` | 查询设备命令历史 | ⚠️ 只读（向后兼容） |

> **注意**：设备命令相关功能已完全迁移至灌溉控制模块 (`/api/irrigation`)，建议使用新接口。

## 设备类型支持

- **GATEWAY**: 网关设备
- **CONTROLLER**: 控制器设备
- **VALVE**: 阀门设备
- **PUMP**: 水泵设备
- **SENSOR**: 传感器设备

## 设备状态

- **ONLINE**: 在线
- **OFFLINE**: 离线
- **INACTIVE**: 未激活
- **FAULT**: 故障

## 网络类型

- **LTE**: 4G网络
- **WIFI**: WiFi网络
- **ETH**: 以太网
- **NONE**: 无网络

## 供电类型

- **AC**: 交流电
- **DC**: 直流电
- **SOLAR**: 太阳能
- **BATTERY**: 电池

## 重构说明

### 已完成的重构
1. ✅ 移除了 `DeviceService` 中的命令创建功能
2. ✅ 移除了 `DeviceController` 中的命令创建接口
3. ✅ 删除了 `DeviceCommandController` 和 `DeviceCommandService`
4. ✅ 删除了 `DeviceCommand` 实体和相关DTO类
5. ✅ 移除了数据库中的 `device_commands` 表
6. ✅ 保留命令查询功能以确保向后兼容

### 迁移指南
如果你正在使用设备命令相关功能，请迁移至新的灌溉控制模块：

**旧接口** → **新接口**
- `POST /api/devices/commands` → `POST /api/irrigation/commands/manual`
- `POST /api/device-commands/{id}/resend` → `POST /api/irrigation/commands/{id}/retry`
- `POST /api/device-commands/{id}/cancel` → `POST /api/irrigation/commands/{id}/cancel`
- `PUT /api/device-commands/{id}/status` → `PUT /api/irrigation/commands/{id}/status`

## 依赖关系

```
module_device
    ↓ 依赖
module_auth (认证授权)
    ↓ 依赖
common (通用组件)
```

## 使用示例

### 创建设备
```json
POST /api/devices
{
    "deviceUid": "VALVE_001",
    "name": "1号阀门",
    "type": "VALVE",
    "zoneName": "A区",
    "location": "温室A-1",
    "installPoint": "主管道",
    "networkType": "WIFI",
    "powerType": "AC"
}
```

### 设备心跳上报
```json
POST /api/devices/heartbeats
{
    "deviceUid": "VALVE_001",
    "status": "ONLINE",
    "rssi": -45,
    "voltage": 12.5,
    "payload": {
        "temperature": 25.6,
        "humidity": 60.2
    }
}
```

## 注意事项

1. **向后兼容**：保留了命令查询接口，确保现有系统正常运行
2. **功能迁移**：新的命令创建功能请使用灌溉控制模块
3. **权限控制**：所有接口都需要用户认证
4. **事务管理**：写操作使用事务保证数据一致性