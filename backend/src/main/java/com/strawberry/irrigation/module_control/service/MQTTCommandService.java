package com.strawberry.irrigation.module_control.service;

import com.strawberry.irrigation.module_control.entity.IrrigationCommand;
import java.time.OffsetDateTime;
import java.util.Map;

/**
 * MQTT命令服务接口
 * 统一：与实现保持一致的签名与命名，返回消息ID
 */
public interface MQTTCommandService {

    // 发送命令
    String sendIrrigationCommand(IrrigationCommand command);
    String sendEmergencyStopCommand(IrrigationCommand command);
    String sendAIDecisionToESP32(String deviceUid, Map<String, Object> aiDecision);
    String sendConfigUpdate(String deviceUid, Map<String, Object> config);

    // 设备消息处理与订阅
    void handleDeviceResponse(String deviceUid, String messageId, Map<String, Object> response);
    void handleDeviceHeartbeat(String deviceUid, Map<String, Object> heartbeat);
    void subscribeToDevice(String deviceUid);
    void unsubscribeFromDevice(String deviceUid);

    // 设备状态与统计
    boolean isDeviceConnected(String deviceUid);
    OffsetDateTime getDeviceLastSeen(String deviceUid);
    void broadcastMessage(String topic, Map<String, Object> message);
    MQTTStats getMQTTStats();

    /**
     * MQTT统计信息类（与实现一致）
     */
    class MQTTStats {
        private Long messagesSent;
        private Long messagesReceived;
        private Long connectionErrors;
        private Integer connectedDevices;
        private Integer activeSubscriptions;
        private Integer onlineDevices;

        public MQTTStats() {}

        public Long getMessagesSent() { return messagesSent; }
        public void setMessagesSent(Long messagesSent) { this.messagesSent = messagesSent; }

        public Long getMessagesReceived() { return messagesReceived; }
        public void setMessagesReceived(Long messagesReceived) { this.messagesReceived = messagesReceived; }

        public Long getConnectionErrors() { return connectionErrors; }
        public void setConnectionErrors(Long connectionErrors) { this.connectionErrors = connectionErrors; }

        public Integer getConnectedDevices() { return connectedDevices; }
        public void setConnectedDevices(Integer connectedDevices) { this.connectedDevices = connectedDevices; }

        public Integer getActiveSubscriptions() { return activeSubscriptions; }
        public void setActiveSubscriptions(Integer activeSubscriptions) { this.activeSubscriptions = activeSubscriptions; }

        public Integer getOnlineDevices() { return onlineDevices; }
        public void setOnlineDevices(Integer onlineDevices) { this.onlineDevices = onlineDevices; }
    }

    /**
     * MQTT主题常量（统一命名）
     */
    interface Topics {
        String COMMAND_TOPIC = "irrigation/command";
        String DEVICE_COMMAND_TOPIC = "irrigation/device/command";
        String DEVICE_RESPONSE_TOPIC = "irrigation/device/response";
        String DEVICE_STATUS_TOPIC = "irrigation/device/status";
        String HEARTBEAT_TOPIC = "irrigation/device/heartbeat";
        String AI_DECISION_TOPIC = "irrigation/ai/decision";
        String EMERGENCY_TOPIC = "irrigation/emergency";
        String CONFIG_TOPIC = "irrigation/config";
        String BROADCAST_TOPIC = "irrigation/broadcast";
    }

    /**
     * 消息类型常量（统一命名）
     */
    interface MessageTypes {
        String IRRIGATION_COMMAND = "IRRIGATION_COMMAND";
        String EMERGENCY_STOP = "EMERGENCY_STOP";
        String AI_DECISION = "AI_DECISION";
        String CONFIG_UPDATE = "CONFIG_UPDATE";
        String STATUS_UPDATE = "STATUS_UPDATE";
        String HEARTBEAT = "HEARTBEAT";
        String BROADCAST = "BROADCAST";
    }
}