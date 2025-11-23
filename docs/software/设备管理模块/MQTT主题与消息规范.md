# MQTT主题与消息规范

本规范面向设备管理模块，定义设备与平台之间的 MQTT 主题命名、消息结构、QoS/Retain 策略与示例，确保多设备与多实例环境下的互通与一致性。

## 1. 前缀与命名约定
- 主题前缀：`{prefix}`，对应后端配置 `irrigation.device.mqttTopicPrefix`，默认值为 `irrigation`。
- 设备唯一标识：`{deviceUid}`，与后端 `Device.deviceUid` 一致（长度 4–64）。
- 命令ID：`{commandId}`，与后端 `DeviceCommand.id` 一致。
- 命名风格：小写前缀 + 资源分层（`devices`/`commands`/`heartbeats`），无空格，使用`/`分隔层级。

## 2. 主题结构
### 2.1 设备 → 平台
- 心跳上报：`{prefix}/devices/{deviceUid}/heartbeat`
- 设备遥测（可选）：`{prefix}/devices/{deviceUid}/telemetry`
- 命令确认/结果：`{prefix}/devices/{deviceUid}/commands/{commandId}/ack`

### 2.2 平台 → 设备
- 下发命令：`{prefix}/devices/{deviceUid}/commands/{commandId}`
- 设备状态广播（可选）：`{prefix}/devices/{deviceUid}/status`

### 2.3 订阅通配示例（平台侧）
- 心跳：`{prefix}/devices/+/heartbeat`
- 命令确认：`{prefix}/devices/+/commands/+/ack`

## 3. 消息载荷规范（JSON）
### 3.1 心跳（设备 → 平台）
主题：`{prefix}/devices/{deviceUid}/heartbeat`

示例：
```json
{
  "deviceUid": "GW-00123",
  "ts": "2025-10-18T12:34:56+08:00",
  "status": "ONLINE",  
  "rssi": -65,           
  "voltage": 12.4,       
  "payload": {           
    "temp": 26.5,
    "hum": 55
  }
}
```
字段说明：
- `deviceUid`：设备唯一标识（与主题一致时可省略）。
- `ts`：事件时间，ISO8601，建议使用设备本地时间或网关时间。
- `status`：设备状态，取值：`ONLINE`/`OFFLINE`/`INACTIVE`/`FAULT`（与实体 `Device/DeviceHeartbeat` 枚举一致）。
- `rssi`：信号强度（整数，单位 dBm）。
- `voltage`：电压（小数，单位伏）。
- `payload`：可选扩展对象，承载原始上报或附加信息。

### 3.2 命令下发（平台 → 设备）
主题：`{prefix}/devices/{deviceUid}/commands/{commandId}`

示例：
```json
{
  "commandId": 987654321,
  "type": "START_PUMP",
  "params": {
    "durationSec": 60
  },
  "requestedBy": 10001,
  "requestedAt": "2025-10-18T12:35:00+08:00"
}
```
字段说明：
- `commandId`：命令主键（与 `DeviceCommand.id` 一致）。
- `type`：命令类型，示例：`OPEN_VALVE`/`CLOSE_VALVE`/`START_PUMP`/`STOP_PUMP`/`SET_MODE`（与 `DeviceCommandCreateRequest.commandType` 一致）。
- `params`：命令参数对象（按具体类型定义）。
- `requestedBy`：命令发起人用户ID。
- `requestedAt`：命令创建时间（ISO8601）。

### 3.3 命令确认/结果（设备 → 平台）
主题：`{prefix}/devices/{deviceUid}/commands/{commandId}/ack`

示例：
```json
{
  "commandId": 987654321,
  "status": "ACKNOWLEDGED",  
  "sentAt": "2025-10-18T12:35:05+08:00",
  "ackedAt": "2025-10-18T12:35:08+08:00",
  "resultMessage": "Valve opened"
}
```
字段说明：
- `commandId`：命令主键。
- `status`：命令状态，取值：`PENDING`/`SENT`/`ACKNOWLEDGED`/`FAILED`/`TIMEOUT`（与实体 `DeviceCommand.status` 一致）。
- `sentAt`：命令发送时间（系统或网关记录）。
- `ackedAt`：设备确认时间（设备收到并反馈）。
- `resultMessage`：可选，错误描述或结果信息。

## 4. QoS / Retain / LWT
- 心跳：`QoS 1`，`retain=false`（建议）；状态广播可单独使用 `retain=true` 的 `status` 主题。
- 命令下发：`QoS 1`，`retain=false`；避免设备重连时重复执行旧命令。
- 命令确认：`QoS 1`，`retain=false`；由平台持久化。
- 遗嘱消息（LWT）：`{prefix}/devices/{deviceUid}/lwt`，载荷可为 `"OFFLINE"`，`retain=true`，用于快速感知设备离线。

## 5. 安全与健壮性
- 认证：建议使用 MQTT 用户名/密码或 TLS 客户端证书。
- 幂等：设备侧对同一 `commandId` 保证单次执行；平台侧可结合 Redis 做去重。
- 限流：平台对设备命令进行速率限制，避免雪崩；设备侧对心跳频率做最小间隔控制。
- 兼容：字段扩展采用向后兼容策略，新增字段保持可选。

## 6. 主题与字段对照后端模型
- 设备状态与心跳：`Device`、`DeviceHeartbeat`（字段：`status/rssi/voltage/lastHeartbeat/payload`）。
- 命令生命周期：`DeviceCommand`（字段：`commandType/commandPayload/status/requestedBy/requestedAt/sentAt/ackedAt/resultMessage`）。

## 7. 调试示例（Mosquitto）
- 下发命令：
```
mosquitto_pub -h <host> -t irrigation/devices/GW-00123/commands/987654321 -m '{"commandId":987654321,"type":"START_PUMP","params":{"durationSec":60},"requestedBy":10001,"requestedAt":"2025-10-18T12:35:00+08:00"}' -q 1
```
- 设备确认：
```
mosquitto_pub -h <host> -t irrigation/devices/GW-00123/commands/987654321/ack -m '{"commandId":987654321,"status":"ACKNOWLEDGED","sentAt":"2025-10-18T12:35:05+08:00","ackedAt":"2025-10-18T12:35:08+08:00","resultMessage":"Pump started"}' -q 1
```
- 心跳上报：
```
mosquitto_pub -h <host> -t irrigation/devices/GW-00123/heartbeat -m '{"deviceUid":"GW-00123","ts":"2025-10-18T12:34:56+08:00","status":"ONLINE","rssi":-65,"voltage":12.4,"payload":{"temp":26.5,"hum":55}}' -q 1
```