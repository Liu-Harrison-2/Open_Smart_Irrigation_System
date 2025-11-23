package com.strawberry.irrigation.module_device.dto;

import com.strawberry.irrigation.module_device.entity.DeviceCommand;
import lombok.Data;

import java.time.OffsetDateTime;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 设备命令响应DTO
 * 说明：作为API返回载体，从DeviceCommand实体映射命令详情。
 */
@Data
public class DeviceCommandResponse {
    /**
     * 主键ID
     */
    private Long id;

    /**
     * 关联设备ID
     */
    private Long deviceId;

    /**
     * 命令类型，例如：OPEN_VALVE/CLOSE_VALVE/START_PUMP/STOP_PUMP/SET_MODE
     */
    private String commandType;

    /**
     * 命令载荷（JSON字符串），携带参数信息
     */
    private String commandPayload;

    /**
     * 命令状态（PENDING/SENT/ACKNOWLEDGED/FAILED/TIMEOUT）
     */
    private String status;

    /**
     * 命令发起人用户ID
     */
    private Long requestedBy;

    /**
     * 命令创建时间（系统记录）
     */
    private OffsetDateTime requestedAt;

    /**
     * 命令发送时间（系统或网关记录）
     */
    private OffsetDateTime sentAt;

    /**
     * 设备确认时间（设备收到并反馈）
     */
    private OffsetDateTime ackedAt;

    /**
     * 结果信息或错误描述（可选）
     */
    private String resultMessage;

    // 新增：序列化工具（将对象载荷序列化为JSON字符串）
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * 通过设备命令实体对象构造响应DTO
     * 
     * @param c 设备命令实体对象，包含完整的命令信息
     */
    public DeviceCommandResponse(DeviceCommand c) {
        this.id = c.getId();
        this.deviceId = c.getDeviceId();
        this.commandType = c.getCommandType();
        // 将 Object 类型的载荷安全转换为 String（JSON字符串）
        Object payload = c.getCommandPayload();
        if (payload == null) {
            this.commandPayload = null;
        } else if (payload instanceof String) {
            this.commandPayload = (String) payload;
        } else {
            try {
                this.commandPayload = MAPPER.writeValueAsString(payload);
            } catch (Exception e) {
                this.commandPayload = String.valueOf(payload);
            }
        }
        this.status = c.getStatus();
        this.requestedBy = c.getRequestedBy();
        this.requestedAt = c.getRequestedAt();
        this.sentAt = c.getSentAt();
        this.ackedAt = c.getAckedAt();
        this.resultMessage = c.getResultMessage();
    }
}