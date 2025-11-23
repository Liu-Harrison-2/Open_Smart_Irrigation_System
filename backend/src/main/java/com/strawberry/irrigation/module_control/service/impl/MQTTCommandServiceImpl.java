package com.strawberry.irrigation.module_control.service.impl;

import com.strawberry.irrigation.module_control.entity.IrrigationCommand;
import com.strawberry.irrigation.module_control.service.MQTTCommandService;
import com.strawberry.irrigation.common.exception.BusinessException;
import com.strawberry.irrigation.common.enums.ErrorCode;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.integration.mqtt.core.MqttPahoClientFactory;
import org.springframework.integration.mqtt.outbound.MqttPahoMessageHandler;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * MQTT命令服务实现类
 * 负责与ESP32设备的MQTT通信，包括命令发送、响应处理和连接管理
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MQTTCommandServiceImpl implements MQTTCommandService {

    private final MqttPahoClientFactory mqttClientFactory;
    private MqttPahoMessageHandler mqttOutbound;
    private final ObjectMapper objectMapper;
    
    // MQTT统计信息
    private final AtomicLong messagesSent = new AtomicLong(0);
    private final AtomicLong messagesReceived = new AtomicLong(0);
    private final AtomicLong connectionErrors = new AtomicLong(0);
    private final Map<String, OffsetDateTime> deviceLastSeen = new ConcurrentHashMap<>();
    private final Map<String, String> deviceSubscriptions = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        try {
            // 初始化MQTT出站处理器
            mqttOutbound = new MqttPahoMessageHandler("irrigation-control-client", mqttClientFactory);
            mqttOutbound.setAsync(true);
            mqttOutbound.setDefaultTopic(MQTTCommandService.Topics.COMMAND_TOPIC);
            mqttOutbound.setDefaultQos(1);
            mqttOutbound.setDefaultRetained(false);
            
            log.info("MQTT命令服务初始化完成");
        } catch (Exception e) {
            log.error("MQTT命令服务初始化失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "MQTT服务初始化失败");
        }
    }

    @PreDestroy
    public void destroy() {
        try {
            if (mqttOutbound != null) {
                mqttOutbound.stop();
            }
            log.info("MQTT命令服务已关闭");
        } catch (Exception e) {
            log.error("关闭MQTT服务时发生错误: {}", e.getMessage(), e);
        }
    }

    @Override
    public String sendIrrigationCommand(IrrigationCommand command) {
        try {
            String topic = MQTTCommandService.Topics.DEVICE_COMMAND_TOPIC + "/" + command.getDeviceUid();
            
            Map<String, Object> payload = new HashMap<>();
            payload.put("messageId", generateMessageId());
            payload.put("commandId", command.getId());
            payload.put("commandType", command.getCommandType());
            payload.put("payload", parsePayload(command.getCommandPayload()));
            payload.put("priority", command.getPriority());
            payload.put("timeout", command.getTimeoutSeconds());
            payload.put("timestamp", OffsetDateTime.now().toString());
            payload.put("messageType", MQTTCommandService.MessageTypes.IRRIGATION_COMMAND);
            
            // 设置MQTT消息ID
            String mqttMessageId = (String) payload.get("messageId");
            command.setMqttMessageId(mqttMessageId);
            
            Message<Map<String, Object>> message = MessageBuilder
                .withPayload(payload)
                .setHeader("mqtt_topic", topic)
                .setHeader("mqtt_qos", 1)
                .setHeader("mqtt_retained", false)
                .build();
            
            mqttOutbound.handleMessage(message);
            messagesSent.incrementAndGet();
            
            log.info("灌溉命令已发送 - 设备: {}, 命令ID: {}, MQTT消息ID: {}", 
                command.getDeviceUid(), command.getId(), mqttMessageId);
            return mqttMessageId;
                
        } catch (Exception e) {
            connectionErrors.incrementAndGet();
            log.error("发送灌溉命令失败 - 设备: {}, 命令ID: {}, 错误: {}", 
                command.getDeviceUid(), command.getId(), e.getMessage(), e);
            throw new BusinessException(ErrorCode.MQTT_SEND_ERROR, "MQTT命令发送失败: " + e.getMessage());
        }
    }

    @Override
    public String sendEmergencyStopCommand(IrrigationCommand command) {
        try {
            String topic = MQTTCommandService.Topics.EMERGENCY_TOPIC + "/" + command.getDeviceUid();
            
            Map<String, Object> payload = new HashMap<>();
            payload.put("messageId", generateMessageId());
            payload.put("commandId", command.getId());
            payload.put("commandType", "EMERGENCY_STOP");
            Map<String, Object> cmdPayload = parsePayload(command.getCommandPayload());
            payload.put("reason", cmdPayload.get("reason"));
            payload.put("emergencyLevel", "HIGH");
            payload.put("timestamp", OffsetDateTime.now().toString());
            payload.put("messageType", MQTTCommandService.MessageTypes.EMERGENCY_STOP);
            
            String mqttMessageId = (String) payload.get("messageId");
            command.setMqttMessageId(mqttMessageId);
            
            Message<Map<String, Object>> message = MessageBuilder
                .withPayload(payload)
                .setHeader("mqtt_topic", topic)
                .setHeader("mqtt_qos", 2) // 紧急停止使用最高QoS
                .setHeader("mqtt_retained", false)
                .build();
            
            mqttOutbound.handleMessage(message);
            messagesSent.incrementAndGet();
            
            log.warn("紧急停止命令已发送 - 设备: {}, 命令ID: {}, 原因: {}", 
                command.getDeviceUid(), command.getId(), 
                cmdPayload.get("reason"));
            return mqttMessageId;
                
        } catch (Exception e) {
            connectionErrors.incrementAndGet();
            log.error("发送紧急停止命令失败 - 设备: {}, 错误: {}", command.getDeviceUid(), e.getMessage(), e);
            throw new BusinessException(ErrorCode.MQTT_SEND_ERROR, "紧急停止命令发送失败: " + e.getMessage());
        }
    }

    @Override
    public String sendAIDecisionToESP32(String deviceUid, Map<String, Object> aiDecision) {
        try {
            String topic = MQTTCommandService.Topics.AI_DECISION_TOPIC + "/" + deviceUid;
            
            Map<String, Object> payload = new HashMap<>();
            payload.put("messageId", generateMessageId());
            payload.put("deviceUid", deviceUid);
            payload.put("aiDecision", aiDecision);
            payload.put("timestamp", OffsetDateTime.now().toString());
            payload.put("messageType", MQTTCommandService.MessageTypes.AI_DECISION);
            
            Message<Map<String, Object>> message = MessageBuilder
                .withPayload(payload)
                .setHeader("mqtt_topic", topic)
                .setHeader("mqtt_qos", 1)
                .setHeader("mqtt_retained", false)
                .build();
            
            mqttOutbound.handleMessage(message);
            messagesSent.incrementAndGet();
            
            log.info("AI决策已发送到ESP32 - 设备: {}", deviceUid);
            return (String) payload.get("messageId");
            
        } catch (Exception e) {
            connectionErrors.incrementAndGet();
            log.error("发送AI决策到ESP32失败 - 设备: {}, 错误: {}", deviceUid, e.getMessage(), e);
            throw new BusinessException(ErrorCode.MQTT_SEND_ERROR, "AI决策发送失败: " + e.getMessage());
        }
    }

    @Override
    public String sendConfigUpdate(String deviceUid, Map<String, Object> config) {
        try {
            String topic = MQTTCommandService.Topics.CONFIG_TOPIC + "/" + deviceUid;
            
            Map<String, Object> payload = new HashMap<>();
            payload.put("messageId", generateMessageId());
            payload.put("deviceUid", deviceUid);
            payload.put("config", config);
            payload.put("timestamp", OffsetDateTime.now().toString());
            payload.put("messageType", MQTTCommandService.MessageTypes.CONFIG_UPDATE);
            
            Message<Map<String, Object>> message = MessageBuilder
                .withPayload(payload)
                .setHeader("mqtt_topic", topic)
                .setHeader("mqtt_qos", 1)
                .setHeader("mqtt_retained", true) // 配置更新保留消息
                .build();
            
            mqttOutbound.handleMessage(message);
            messagesSent.incrementAndGet();
            
            log.info("配置更新已发送 - 设备: {}", deviceUid);
            return (String) payload.get("messageId");
            
        } catch (Exception e) {
            connectionErrors.incrementAndGet();
            log.error("发送配置更新失败 - 设备: {}, 错误: {}", deviceUid, e.getMessage(), e);
            throw new BusinessException(ErrorCode.MQTT_SEND_ERROR, "配置更新发送失败: " + e.getMessage());
        }
    }

    @Override
    public void handleDeviceResponse(String deviceUid, String messageId, Map<String, Object> response) {
        try {
            messagesReceived.incrementAndGet();
            deviceLastSeen.put(deviceUid, OffsetDateTime.now());
            
            String responseType = (String) response.get("type");
            String status = (String) response.get("status");
            
            log.info("收到设备响应 - 设备: {}, 消息ID: {}, 类型: {}, 状态: {}", 
                deviceUid, messageId, responseType, status);
            
            // 根据响应类型处理
            switch (responseType) {
                case "COMMAND_ACK":
                    handleCommandAck(deviceUid, messageId, response);
                    break;
                case "STATUS_UPDATE":
                    handleStatusUpdate(deviceUid, response);
                    break;
                case "ERROR_REPORT":
                    handleErrorReport(deviceUid, response);
                    break;
                case "AI_FEEDBACK":
                    handleAIFeedback(deviceUid, response);
                    break;
                default:
                    log.warn("未知的响应类型: {} - 设备: {}", responseType, deviceUid);
            }
            
        } catch (Exception e) {
            log.error("处理设备响应失败 - 设备: {}, 错误: {}", deviceUid, e.getMessage(), e);
        }
    }

    @Override
    public void handleDeviceHeartbeat(String deviceUid, Map<String, Object> heartbeat) {
        try {
            messagesReceived.incrementAndGet();
            deviceLastSeen.put(deviceUid, OffsetDateTime.now());
            
            String deviceStatus = (String) heartbeat.get("status");
            Double batteryLevel = (Double) heartbeat.get("batteryLevel");
            String firmwareVersion = (String) heartbeat.get("firmwareVersion");
            
            log.debug("收到设备心跳 - 设备: {}, 状态: {}, 电池: {}%, 固件: {}", 
                deviceUid, deviceStatus, batteryLevel, firmwareVersion);
            
            // 检查设备状态
            if ("ERROR".equals(deviceStatus)) {
                log.warn("设备报告错误状态 - 设备: {}, 心跳数据: {}", deviceUid, heartbeat);
            }
            
            if (batteryLevel != null && batteryLevel < 20.0) {
                log.warn("设备电池电量低 - 设备: {}, 电量: {}%", deviceUid, batteryLevel);
            }
            
        } catch (Exception e) {
            log.error("处理设备心跳失败 - 设备: {}, 错误: {}", deviceUid, e.getMessage(), e);
        }
    }

    @Override
    public void subscribeToDevice(String deviceUid) {
        try {
            String statusTopic = MQTTCommandService.Topics.DEVICE_STATUS_TOPIC + "/" + deviceUid;
            String responseTopic = MQTTCommandService.Topics.DEVICE_RESPONSE_TOPIC + "/" + deviceUid;
            String heartbeatTopic = MQTTCommandService.Topics.HEARTBEAT_TOPIC + "/" + deviceUid;
            
            // 这里应该实现实际的MQTT订阅逻辑
            // 由于使用Spring Integration，订阅通常在配置中定义
            
            deviceSubscriptions.put(deviceUid, "SUBSCRIBED");
            log.info("已订阅设备主题 - 设备: {}", deviceUid);
            
        } catch (Exception e) {
            log.error("订阅设备主题失败 - 设备: {}, 错误: {}", deviceUid, e.getMessage(), e);
            throw new BusinessException(ErrorCode.MQTT_SUBSCRIBE_ERROR, "设备订阅失败: " + e.getMessage());
        }
    }

    @Override
    public void unsubscribeFromDevice(String deviceUid) {
        try {
            deviceSubscriptions.remove(deviceUid);
            log.info("已取消订阅设备主题 - 设备: {}", deviceUid);
            
        } catch (Exception e) {
            log.error("取消订阅设备主题失败 - 设备: {}, 错误: {}", deviceUid, e.getMessage(), e);
        }
    }

    @Override
    public boolean isDeviceConnected(String deviceUid) {
        OffsetDateTime lastSeen = deviceLastSeen.get(deviceUid);
        if (lastSeen == null) {
            return false;
        }
        
        // 如果设备在过去5分钟内有活动，认为是连接状态
        return lastSeen.isAfter(OffsetDateTime.now().minusMinutes(5));
    }

    @Override
    public OffsetDateTime getDeviceLastSeen(String deviceUid) {
        return deviceLastSeen.get(deviceUid);
    }

    @Override
    public void broadcastMessage(String topic, Map<String, Object> message) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("messageId", generateMessageId());
            payload.put("broadcast", true);
            payload.put("content", message);
            payload.put("timestamp", OffsetDateTime.now().toString());
            payload.put("messageType", MQTTCommandService.MessageTypes.BROADCAST);
            
            Message<Map<String, Object>> mqttMessage = MessageBuilder
                .withPayload(payload)
                .setHeader("mqtt_topic", topic)
                .setHeader("mqtt_qos", 0) // 广播消息使用QoS 0
                .setHeader("mqtt_retained", false)
                .build();
            
            mqttOutbound.handleMessage(mqttMessage);
            messagesSent.incrementAndGet();
            
            log.info("广播消息已发送 - 主题: {}", topic);
            
        } catch (Exception e) {
            connectionErrors.incrementAndGet();
            log.error("发送广播消息失败 - 主题: {}, 错误: {}", topic, e.getMessage(), e);
            throw new BusinessException(ErrorCode.MQTT_SEND_ERROR, "广播消息发送失败: " + e.getMessage());
        }
    }

    @Override
    public MQTTStats getMQTTStats() {
        MQTTStats stats = new MQTTStats();
        stats.setMessagesSent(messagesSent.get());
        stats.setMessagesReceived(messagesReceived.get());
        stats.setConnectionErrors(connectionErrors.get());
        stats.setConnectedDevices(deviceLastSeen.size());
        stats.setActiveSubscriptions(deviceSubscriptions.size());
        
        // 计算在线设备数量
        long onlineDevices = deviceLastSeen.entrySet().stream()
            .filter(entry -> entry.getValue().isAfter(OffsetDateTime.now().minusMinutes(5)))
            .count();
        stats.setOnlineDevices((int) onlineDevices);
        
        return stats;
    }

    // 私有辅助方法

    private String generateMessageId() {
        return "msg_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 8);
    }

    private Map<String, Object> parsePayload(String json) {
        try {
            if (json == null || json.isEmpty()) {
                return new HashMap<>();
            }
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "命令载荷解析失败: " + e.getMessage());
        }
    }

    private void handleCommandAck(String deviceUid, String messageId, Map<String, Object> response) {
        String status = (String) response.get("status");
        String message = (String) response.get("message");
        
        log.info("收到命令确认 - 设备: {}, 消息ID: {}, 状态: {}, 消息: {}", 
            deviceUid, messageId, status, message);
        
        // 这里应该通知IrrigationCommandService更新命令状态
        // 由于循环依赖问题，可以通过事件发布机制实现
    }

    private void handleStatusUpdate(String deviceUid, Map<String, Object> response) {
        log.info("收到状态更新 - 设备: {}, 状态: {}", deviceUid, response);
        
        // 处理设备状态更新
        String deviceStatus = (String) response.get("deviceStatus");
        if ("OFFLINE".equals(deviceStatus)) {
            log.warn("设备离线 - 设备: {}", deviceUid);
        }
    }

    private void handleErrorReport(String deviceUid, Map<String, Object> response) {
        String errorCode = (String) response.get("errorCode");
        String errorMessage = (String) response.get("errorMessage");
        
        log.error("收到设备错误报告 - 设备: {}, 错误码: {}, 错误信息: {}", 
            deviceUid, errorCode, errorMessage);
        
        // 可以在这里实现错误处理逻辑，如发送告警、自动重试等
    }

    private void handleAIFeedback(String deviceUid, Map<String, Object> response) {
        log.info("收到AI反馈 - 设备: {}, 反馈: {}", deviceUid, response);
        
        // 处理ESP32的AI反馈，可以用于模型优化
        String feedback = (String) response.get("feedback");
        Double confidence = (Double) response.get("confidence");
        
        // 这里可以将反馈发送给AIDecisionService进行处理
    }

    // 统一：使用接口中的Topics与MessageTypes，无需本地重复定义
}