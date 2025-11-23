package com.strawberry.irrigation.module_control.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.strawberry.irrigation.common.mybatis.JsonbStringTypeHandler;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * 灌溉命令实体
 * 说明：记录灌溉控制命令的完整生命周期，包括创建、发送、执行、完成等状态
 * 表名：irrigation_commands
 * 
 * @author Strawberry Team
 * @since 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "irrigation_commands", autoResultMap = true)
public class IrrigationCommand {

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 关联设备ID
     */
    @TableField("device_id")
    private Long deviceId;

    /**
     * 设备UID（冗余字段，便于查询）
     */
    @TableField("device_uid")
    private String deviceUid;

    /**
     * 命令类型
     * MANUAL_IRRIGATION: 手动灌溉
     * AUTO_IRRIGATION: 自动灌溉
     * EDGE_AI_IRRIGATION: Edge AI灌溉
     * WEATHER_AI_IRRIGATION: 天气AI灌溉
     * STOP_IRRIGATION: 停止灌溉
     * EMERGENCY_STOP: 紧急停止
     */
    @TableField("command_type")
    private String commandType;

    /**
     * 命令载荷（JSON字符串）
     * 包含灌溉参数：duration（持续时间）、intensity（强度）、reason（原因）等
     */
    @TableField(value = "command_payload", typeHandler = JsonbStringTypeHandler.class)
    private String commandPayload;

    /**
     * 命令状态
     * PENDING: 待发送
     * SENT: 已发送
     * ACKNOWLEDGED: 设备已确认
     * EXECUTING: 执行中
     * COMPLETED: 执行完成
     * FAILED: 执行失败
     * TIMEOUT: 超时
     * CANCELLED: 已取消
     */
    @TableField("status")
    private String status;

    /**
     * 命令发起人用户ID
     */
    @TableField("requested_by")
    private Long requestedBy;

    /**
     * 命令创建时间
     */
    @TableField("requested_at")
    private OffsetDateTime requestedAt;

    /**
     * 命令发送时间
     */
    @TableField("sent_at")
    private OffsetDateTime sentAt;

    /**
     * 设备确认时间
     */
    @TableField("acknowledged_at")
    private OffsetDateTime acknowledgedAt;

    /**
     * 执行完成时间
     */
    @TableField("completed_at")
    private OffsetDateTime completedAt;

    /**
     * 结果信息或错误描述
     */
    @TableField("result_message")
    private String resultMessage;

    /**
     * AI决策类型（如果是AI触发的命令）
     * MANUAL: 手动决策
     * RULE_BASED: 规则决策
     * EDGE_AI: Edge AI决策
     * WEATHER_AI: 天气AI决策
     * HYBRID: 混合决策
     */
    @TableField("ai_decision_type")
    private String aiDecisionType;

    /**
     * AI决策置信度（0.0-1.0）
     */
    @TableField("ai_confidence")
    private Double aiConfidence;

    /**
     * 重试次数
     */
    @TableField("retry_count")
    private Integer retryCount;

    /**
     * 最大重试次数
     */
    @TableField("max_retry_count")
    private Integer maxRetryCount;

    /**
     * 超时时间（秒）
     */
    @TableField("timeout_seconds")
    private Integer timeoutSeconds;

    /**
     * MQTT消息ID
     */
    @TableField("mqtt_message_id")
    private String mqttMessageId;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private OffsetDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField("updated_at")
    private OffsetDateTime updatedAt;

    /**
     * 命令优先级（1-10，数字越小优先级越高）
     */
    @TableField("priority")
    private Integer priority;

    /**
     * 是否为测试命令
     */
    @TableField("is_test")
    private Boolean isTest;

    /**
     * 备注信息
     */
    @TableField("remarks")
    private String remarks;
}